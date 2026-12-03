package ru.tattoo.maxsim.service.interf;

import ru.tattoo.maxsim.model.DTO.SmtpTestResult;
import ru.tattoo.maxsim.model.MailSettings;

import java.io.UnsupportedEncodingException;

public interface MailSettingsService {

    /**
     * Получить настройки почты
     */
    MailSettings getSettings();

    /**
     * Настройки с расшифрованным паролем — только для SMTP-операций.
     */
    MailSettings getSettingsForSending();

    /**
     * Сохранить настройки почты
     */
    MailSettings saveSettings(MailSettings settings);

    /**
     * Сбросить настройки по умолчанию
     */
    MailSettings resetToDefault();

    /**
     * Отправить тестовое письмо
     */
    SmtpTestResult sendTestEmail(MailSettings settings, String testEmail) throws UnsupportedEncodingException;

    /**
     * Проверить подключение к SMTP
     */
    SmtpTestResult testConnection(MailSettings settings) throws UnsupportedEncodingException;
}