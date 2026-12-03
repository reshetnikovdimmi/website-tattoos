package ru.tattoo.maxsim.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import ru.tattoo.maxsim.model.EmailDetails;
import ru.tattoo.maxsim.model.MailSettings;
import ru.tattoo.maxsim.service.interf.EmailService;
import ru.tattoo.maxsim.service.interf.MailSettingsService;

import java.util.Properties;

@Slf4j
@Service
public class EmailServiceImpl implements EmailService {

    private final MailSettingsService mailSettingsService;

    public EmailServiceImpl(MailSettingsService mailSettingsService) {
        this.mailSettingsService = mailSettingsService;
    }

    @Override
    public boolean sendSimpleMail(EmailDetails details) {
        try {
            MailSettings settings = mailSettingsService.getSettingsForSending();

            if (settings == null || !isValid(settings)) {
                log.error("Mail settings not found or invalid in database");
                return false;
            }

            JavaMailSenderImpl mailSender = createMailSender(settings);
            SimpleMailMessage mailMessage = createMailMessage(details, settings);
            mailSender.send(mailMessage);

            if (Boolean.TRUE.equals(settings.getAutoReply())
                    && StringUtils.hasText(details.getRecipient())) {
                sendAutoReply(mailSender, details, settings);
            }

            log.info("Email sent successfully from {} to {}",
                    settings.getFromEmail(), settings.getRecipientEmail());
            return true;

        } catch (Exception e) {
            log.error("Error sending email: {}", e.getMessage(), e);
            return false;
        }
    }

    private boolean isValid(MailSettings s) {
        return s.getHost() != null && !s.getHost().isBlank()
                && s.getUsername() != null && !s.getUsername().isBlank()
                && s.getPassword() != null && !s.getPassword().isBlank();
    }

    private JavaMailSenderImpl createMailSender(MailSettings settings) {
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(settings.getHost());
        sender.setPort(settings.getPort());
        sender.setUsername(settings.getUsername());
        sender.setPassword(settings.getPassword());

        Properties props = sender.getJavaMailProperties();
        props.put("mail.transport.protocol", "smtp");
        props.put("mail.smtp.auth", String.valueOf(settings.getAuth()));

        if ("SSL".equalsIgnoreCase(settings.getEncryption())) {
            props.put("mail.smtp.ssl.enable", "true");
            props.put("mail.smtp.starttls.enable", "false");
        } else if ("TLS".equalsIgnoreCase(settings.getEncryption())) {
            props.put("mail.smtp.starttls.enable", "true");
            props.put("mail.smtp.ssl.enable", "false");
        }

        props.put("mail.debug", String.valueOf(settings.getDebug()));

        // Таймауты — чтобы не зависнуть при сбое SMTP
        props.put("mail.smtp.connectiontimeout", "5000");
        props.put("mail.smtp.timeout", "10000");
        props.put("mail.smtp.writetimeout", "5000");

        return sender;
    }

    private SimpleMailMessage createMailMessage(EmailDetails details, MailSettings settings) {
        SimpleMailMessage msg = new SimpleMailMessage();

        // C5 FIX: Всегда использовать recipient из настроек, игнорировать поле из формы
        // для предотвращения открытого почтового релея
        msg.setFrom(settings.getFromEmail());
        msg.setTo(settings.getRecipientEmail());
        msg.setSubject(formatSubject(details, settings));
        msg.setText(formatMessageBody(details));

        return msg;
    }

    private String formatSubject(EmailDetails details, MailSettings settings) {
        String template = StringUtils.hasText(settings.getSubjectTemplate())
                ? settings.getSubjectTemplate()
                : "Новое сообщение с сайта";

        return template
                .replace("{name}", safe(details.getName()))
                .replace("{phone}", safe(details.getSubject()))
                .replace("{subject}", safe(details.getSubject()));
    }

    private void sendAutoReply(JavaMailSenderImpl mailSender,
                               EmailDetails details,
                               MailSettings settings) {
        try {
            SimpleMailMessage reply = new SimpleMailMessage();
            reply.setFrom(settings.getFromEmail());
            reply.setTo(details.getRecipient());
            reply.setSubject("Спасибо за обращение — " + settings.getFromName());
            reply.setText(
                    "Здравствуйте, " + safe(details.getName()) + "!\n\n" +
                            "Мы получили ваше сообщение и скоро свяжемся с вами.\n\n" +
                            "С уважением,\n" + settings.getFromName());
            mailSender.send(reply);
            log.info("Auto-reply sent to {}", details.getRecipient());
        } catch (Exception e) {
            log.warn("Auto-reply to {} failed: {}", details.getRecipient(), e.getMessage());
        }
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String formatMessageBody(EmailDetails details) {
        return String.format(
                "Новое сообщение с сайта:\n\n" +
                        "Имя: %s\n" +
                        "Контакт (телефон/email): %s\n" +
                        "Сообщение:\n%s\n\n" +
                        "---\n" +
                        "Отправлено автоматически с сайта",
                details.getName(),
                details.getSubject(),
                details.getMsgBody()
        );
    }
}
