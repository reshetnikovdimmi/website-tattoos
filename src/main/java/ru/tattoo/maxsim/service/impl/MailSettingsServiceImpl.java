package ru.tattoo.maxsim.service.impl;

import jakarta.mail.*;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import ru.tattoo.maxsim.service.CryptoService;
import ru.tattoo.maxsim.exceptions.mail.MailSettingsSaveException;
import ru.tattoo.maxsim.exceptions.mail.MailValidationException;
import ru.tattoo.maxsim.model.DTO.SmtpTestResult;
import ru.tattoo.maxsim.model.MailSettings;
import ru.tattoo.maxsim.repository.MailSettingsRepository;
import ru.tattoo.maxsim.service.interf.MailSettingsService;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

@Slf4j
@Service
@RequiredArgsConstructor
public class MailSettingsServiceImpl implements MailSettingsService {

    private final MailSettingsRepository mailSettingsRepository;
    private final CryptoService cryptoService;

    @Value("${app.mail.defaults.host}")
    private String defaultHost;
    @Value("${app.mail.defaults.port}")
    private Integer defaultPort;
    @Value("${app.mail.defaults.from-email}")
    private String defaultFromEmail;
    @Value("${app.mail.defaults.from-name}")
    private String defaultFromName;
    @Value("${app.mail.defaults.recipient-email}")
    private String defaultRecipientEmail;
    @Value("${app.mail.defaults.encryption}")
    private String defaultEncryption;
    @Value("${app.mail.defaults.auth}")
    private Boolean defaultAuth;
    @Value("${app.mail.defaults.debug}")
    private Boolean defaultDebug;
    @Value("${app.mail.defaults.subject-template}")
    private String defaultSubjectTemplate;
    @Value("${app.mail.defaults.auto-reply}")
    private Boolean defaultAutoReply;

    @Override
    public synchronized MailSettings getSettings() {
        return copyWithoutPassword(mailSettingsRepository.findFirstByOrderByIdAsc().orElseGet(MailSettings::new));
    }

    @Override
    public synchronized MailSettings getSettingsForSending() {
        MailSettings stored = mailSettingsRepository.findFirstByOrderByIdAsc().orElseGet(MailSettings::new);
        MailSettings result = copyWithoutPassword(stored);
        result.setPassword(decryptPassword(stored.getPassword()));
        return result;
    }

    @Override
    @Transactional
    public MailSettings saveSettings(MailSettings settings) {
        log.debug("Сохранение настроек почты");

        MailSettings existing = mailSettingsRepository.findFirstByOrderByIdAsc()
                .orElseGet(MailSettings::new);

        if (Boolean.TRUE.equals(settings.getAuth())
                && !StringUtils.hasText(settings.getPassword())
                && !StringUtils.hasText(existing.getPassword())) {
            throw new MailValidationException("При включённой аутентификации пароль обязателен");
        }

        try {
            existing.setHost(settings.getHost());
            existing.setPort(settings.getPort());
            existing.setUsername(settings.getUsername());
            if (StringUtils.hasText(settings.getPassword())) {
                existing.setPassword(cryptoService.encrypt(settings.getPassword()));
            } else if (StringUtils.hasText(existing.getPassword())) {
                // Переводим legacy-пароль в шифротекст и перешифровываем старый формат.
                existing.setPassword(cryptoService.encrypt(decryptPassword(existing.getPassword())));
            }
            existing.setFromEmail(settings.getFromEmail());
            existing.setFromName(settings.getFromName());
            existing.setRecipientEmail(settings.getRecipientEmail());
            existing.setEncryption(settings.getEncryption());
            existing.setAuth(settings.getAuth());
            existing.setDebug(settings.getDebug());
            existing.setSubjectTemplate(settings.getSubjectTemplate());
            existing.setAutoReply(settings.getAutoReply());

            MailSettings saved = mailSettingsRepository.save(existing);
            log.info("Настройки почты сохранены (id={})", saved.getId());
            return saved;

        } catch (Exception e) {
            log.error("Ошибка при сохранении настроек почты: {}", e.getMessage());
            throw new MailSettingsSaveException("Не удалось сохранить настройки почты", e);
        }
    }

    @Override
    @Transactional
    public MailSettings resetToDefault() {
        log.info("Сброс настроек почты к значениям по умолчанию");
        try {
            mailSettingsRepository.deleteAll();
            MailSettings def = new MailSettings();
            def.setHost(defaultHost);
            def.setPort(defaultPort);
            def.setUsername("");
            def.setPassword("");
            def.setFromEmail(defaultFromEmail);
            def.setFromName(defaultFromName);
            def.setRecipientEmail(defaultRecipientEmail);
            def.setEncryption(defaultEncryption);
            def.setAuth(defaultAuth);
            def.setDebug(defaultDebug);
            def.setSubjectTemplate(defaultSubjectTemplate);
            def.setAutoReply(defaultAutoReply);
            return mailSettingsRepository.save(def);
        } catch (Exception e) {
            throw new MailSettingsSaveException("Не удалось сбросить настройки", e);
        }
    }

    @Override
    public SmtpTestResult sendTestEmail(MailSettings settings, String testEmail) throws UnsupportedEncodingException {
        return executeSmtpTest(settings, true, testEmail);
    }

    @Override
    public SmtpTestResult testConnection(MailSettings settings) throws UnsupportedEncodingException {
        return executeSmtpTest(settings, false, null);
    }

    // ==================== PRIVATE ====================

    /**
     * Единый метод тестирования SMTP.
     * Логи собираются только если settings.isDebug() = true.
     */
    private SmtpTestResult executeSmtpTest(MailSettings settings, boolean sendEmail, String testEmail) throws UnsupportedEncodingException {
        boolean debugEnabled = Boolean.TRUE.equals(settings.getDebug());

        ByteArrayOutputStream logStream = debugEnabled ? new ByteArrayOutputStream() : null;
        PrintStream debugOut = debugEnabled ? new PrintStream(logStream, true, StandardCharsets.UTF_8) : null;

        boolean success;
        String errorMessage = null;

        try {
            Session session = debugEnabled
                    ? createDebugSession(settings, debugOut)
                    : createSession(settings);

            if (sendEmail && testEmail != null) {
                MimeMessage message = createTestMessage(session, settings, testEmail);
                log.info("Sending test email to {} via {}:{}", testEmail, settings.getHost(), settings.getPort());
                Transport.send(message);
                log.info("Test email SENT successfully");
            } else {
                Transport transport = session.getTransport("smtp");
                log.info("Testing connection to {}:{}", settings.getHost(), settings.getPort());
                transport.connect(settings.getHost(), settings.getPort(),
                        settings.getUsername(), settings.getPassword());
                transport.close();
                log.info("Connection test PASSED");
            }

            success = true;

        } catch (AuthenticationFailedException e) {
            success = false;
            errorMessage = "Ошибка авторизации. Проверьте логин и пароль. Для Яндекса — пароль приложения.";
            log.error("Auth failed: {}", e.getMessage());

        } catch (MessagingException e) {
            success = false;
            errorMessage = diagnoseError(e);
            log.error("SMTP error: {}", e.getMessage());
        }

        String debugLog = debugEnabled && logStream != null
                ? logStream.toString(StandardCharsets.UTF_8)
                : "";

        return new SmtpTestResult(success, debugLog, errorMessage);
    }

    private Session createSession(MailSettings settings) {
        Properties props = buildProperties(settings);
        return Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(settings.getUsername(), settings.getPassword());
            }
        });
    }

    private Session createDebugSession(MailSettings settings, PrintStream debugOut) {
        Session session = createSession(settings);
        session.setDebug(true);
        session.setDebugOut(debugOut);
        return session;
    }

    private Properties buildProperties(MailSettings settings) {
        Properties props = new Properties();
        props.put("mail.smtp.host", settings.getHost());
        props.put("mail.smtp.port", settings.getPort());
        props.put("mail.smtp.auth", settings.getAuth() ? "true" : "false");

        if ("SSL".equalsIgnoreCase(settings.getEncryption())) {
            props.put("mail.smtp.ssl.enable", "true");
            props.put("mail.smtp.socketFactory.port", settings.getPort());
            props.put("mail.smtp.socketFactory.class", "javax.net.ssl.SSLSocketFactory");
        } else if ("TLS".equalsIgnoreCase(settings.getEncryption())) {
            props.put("mail.smtp.starttls.enable", "true");
        }

        // Таймауты
        props.put("mail.smtp.connectiontimeout", "10000");
        props.put("mail.smtp.timeout", "10000");
        props.put("mail.smtp.writetimeout", "10000");

        return props;
    }

    private MimeMessage createTestMessage(Session session, MailSettings settings, String testEmail) throws MessagingException, UnsupportedEncodingException {
        MimeMessage message = new MimeMessage(session);
        message.setFrom(new InternetAddress(settings.getFromEmail(), settings.getFromName()));
        message.setRecipient(Message.RecipientType.TO, new InternetAddress(testEmail));
        message.setSubject("✅ Тестовое письмо от Тату-студии Maxsim");
        message.setText(
                "Здравствуйте!\n\n" +
                        "Это тестовое письмо для проверки настроек SMTP.\n\n" +
                        "Если вы получили это письмо, значит настройки работают корректно!\n\n" +
                        "С уважением,\nТату-студия Maxsim",
                StandardCharsets.UTF_8.name()
        );
        return message;
    }

    private MailSettings copyWithoutPassword(MailSettings source) {
        MailSettings copy = new MailSettings();
        copy.setId(source.getId());
        copy.setHost(source.getHost());
        copy.setPort(source.getPort());
        copy.setUsername(source.getUsername());
        copy.setPassword("");
        copy.setFromEmail(source.getFromEmail());
        copy.setFromName(source.getFromName());
        copy.setRecipientEmail(source.getRecipientEmail());
        copy.setEncryption(source.getEncryption());
        copy.setAuth(source.getAuth());
        copy.setDebug(source.getDebug());
        copy.setSubjectTemplate(source.getSubjectTemplate());
        copy.setAutoReply(source.getAutoReply());
        copy.setCreatedAt(source.getCreatedAt());
        copy.setUpdatedAt(source.getUpdatedAt());
        return copy;
    }

    private String decryptPassword(String value) {
        if (!StringUtils.hasText(value)) {
            return "";
        }
        try {
            return cryptoService.decrypt(value);
        } catch (RuntimeException e) {
            // Legacy-запись: пароль был сохранён до включения шифрования.
            log.warn("Пароль SMTP сохранён в старом формате; при следующем сохранении будет зашифрован");
            return value;
        }
    }

    private String diagnoseError(MessagingException e) {
        String msg = e.getMessage() != null ? e.getMessage().toLowerCase() : "";

        if (msg.contains("connection refused") || msg.contains("connect timed out")) {
            return "Не удалось подключиться к серверу. Проверьте хост и порт.";
        }
        if (msg.contains("unknown host")) {
            return "Неверный адрес SMTP-сервера.";
        }
        if (msg.contains("535") || msg.contains("5.7.8")) {
            return "Сервер отклонил авторизацию. Используйте пароль приложения.";
        }
        if (msg.contains("550") || msg.contains("5.7.1")) {
            return "Отправка заблокирована. Включите доступ для внешних приложений.";
        }
        if (msg.contains("tls") || msg.contains("ssl")) {
            return "Ошибка шифрования. Попробуйте сменить SSL/TLS или порт.";
        }

        return "Ошибка SMTP: " + e.getMessage();
    }
}