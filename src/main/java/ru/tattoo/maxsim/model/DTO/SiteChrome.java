package ru.tattoo.maxsim.model.DTO;

import ru.tattoo.maxsim.model.ContactInfo;
import ru.tattoo.maxsim.model.SettingWebsite;

import java.util.List;

/**
 * Данные, общие для «оболочки» страниц: контакты в футере и настройки сайта.
 */
public record SiteChrome(ContactInfo contactInfo, List<SettingWebsite> settings) {
}
