package ru.tattoo.maxsim.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import ru.tattoo.maxsim.model.ContactInfo;
import ru.tattoo.maxsim.model.DTO.SiteChrome;
import ru.tattoo.maxsim.model.SettingWebsite;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Per-page SEO metadata. Dynamic cabinet/admin pages are explicitly noindex.
 */
public record SeoMeta(
        String title,
        String description,
        String canonical,
        String ogTitle,
        String ogDescription,
        String ogImage,
        String robots,
        boolean noindex,
        String jsonLd,
        String baseUrl
) {

    private static final ObjectMapper JSON = new ObjectMapper();

    public static SeoMeta from(String path, SiteChrome chrome, String configuredBaseUrl) {
        String baseUrl = configuredBaseUrl == null || configuredBaseUrl.isBlank()
                ? "https://r1-tattoo.ru" : configuredBaseUrl.replaceAll("/+$", "");
        String normalizedPath = normalizePath(path);
        SettingWebsite home = setting(chrome, "home-title");
        SettingWebsite logo = setting(chrome, "logo");
        String studio = home != null && notBlank(home.getTitle()) ? home.getTitle() : "R1-TATTOO";
        SettingWebsite pageSetting = setting(chrome, sectionFor(normalizedPath));
        String pageTitle = pageSetting != null && notBlank(pageSetting.getTitle())
                ? pageSetting.getTitle() : titleFor(normalizedPath, studio);
        String description = pageSetting != null && notBlank(pageSetting.getDescription())
                ? pageSetting.getDescription() : descriptionFor(normalizedPath, home, chrome);
        boolean noindex = isPrivate(normalizedPath);
        String canonical = baseUrl + (normalizedPath.equals("/") ? "/" : normalizedPath);
        String imageName = logo != null && notBlank(logo.getImageName()) ? logo.getImageName() : null;
        String ogImage = imageName == null ? baseUrl + "/img/avatar.jpg" : baseUrl + "/images/" + imageName;

        return new SeoMeta(
                pageTitle,
                description,
                noindex ? null : canonical,
                pageTitle,
                description,
                ogImage,
                noindex ? "noindex,nofollow" : "index,follow",
                noindex,
                noindex ? null : localBusinessJson(studio, baseUrl, description, chrome),
                baseUrl
        );
    }

    private static String sectionFor(String path) {
        return switch (path) {
            case "/" -> "home-title";
            case "/gallery" -> "gallery-title";
            case "/sketches" -> "sketchers-title";
            case "/blog" -> "blog-title";
            case "/reviews" -> "reviews-title";
            case "/about-me" -> "about-title";
            case "/contact" -> "contact-title";
            default -> null;
        };
    }

    private static String titleFor(String path, String studio) {
        return switch (path) {
            case "/" -> studio + " — тату-студия в Омске";
            case "/gallery" -> "Галерея татуировок — " + studio;
            case "/sketches" -> "Эскизы татуировок — " + studio;
            case "/about-me" -> "О мастере и студии — " + studio;
            case "/blog" -> "Блог о татуировках — " + studio;
            case "/reviews" -> "Отзывы клиентов — " + studio;
            case "/contact" -> "Контакты и запись — " + studio;
            case "/lk" -> "Личный кабинет — " + studio;
            case "/login" -> "Вход — " + studio;
            case "/registration" -> "Регистрация — " + studio;
            default -> path.startsWith("/admin") ? "Админ-панель — " + studio : studio;
        };
    }

    private static String descriptionFor(String path, SettingWebsite home, SiteChrome chrome) {
        if (path.equals("/") && home != null && notBlank(home.getDescription())) {
            return home.getDescription();
        }
        return switch (path) {
            case "/" -> "Тату-студия в Омске: индивидуальные эскизы, художественная татуировка и опытный мастер.";
            case "/gallery" -> "Работы студии: реализм, олдскул, минимализм и индивидуальные тату-проекты.";
            case "/sketches" -> "Эскизы татуировок: выберите идею и обсудите индивидуальный проект с мастером.";
            case "/about-me" -> "О мастере, студии и подходе к индивидуальной татуировке в Омске.";
            case "/blog" -> "Статьи о татуировках, уходе, стилях и подготовке к сеансу.";
            case "/reviews" -> "Отзывы клиентов тату-студии: оценка работ и сервиса.";
            case "/contact" -> "Контакты тату-студии в Омске, адрес, телефон и онлайн-запись.";
            default -> "Тату-студия в Омске: индивидуальные эскизы и художественная татуировка.";
        };
    }

    private static boolean isPrivate(String path) {
        return path.startsWith("/admin")
                || path.equals("/lk") || path.startsWith("/lk/")
                || path.equals("/user-info") || path.startsWith("/user-")
                || path.equals("/profile-editing")
                || path.equals("/login") || path.equals("/registration")
                || path.startsWith("/error") || path.startsWith("/api/")
                || path.startsWith("/images/variants");
    }

    private static String localBusinessJson(String studio, String baseUrl, String description, SiteChrome chrome) {
        ContactInfo contact = chrome == null ? null : chrome.contactInfo();
        Map<String, Object> business = new LinkedHashMap<>();
        business.put("@context", "https://schema.org");
        business.put("@type", "LocalBusiness");
        business.put("name", studio);
        business.put("url", baseUrl + "/");
        business.put("description", description);
        if (contact != null) {
            if (notBlank(contact.getTell())) business.put("telephone", contact.getTell());
            if (notBlank(contact.getEmail())) business.put("email", contact.getEmail());
            if (notBlank(contact.getAddress())) {
                business.put("address", Map.of("@type", "PostalAddress", "streetAddress", contact.getAddress()));
            }
        }
        try {
            return JSON.writeValueAsString(business);
        } catch (JsonProcessingException ex) {
            return "{}";
        }
    }

    private static SettingWebsite setting(SiteChrome chrome, String section) {
        if (section == null || chrome == null || chrome.settings() == null) {
            return null;
        }
        return chrome.settings().stream()
                .filter(item -> section.equals(item.getSection()))
                .findFirst().orElse(null);
    }

    private static String normalizePath(String path) {
        if (path == null || path.isBlank()) {
            return "/";
        }
        String value = path.startsWith("/") ? path : "/" + path;
        return value.length() > 1 ? value.replaceAll("/+$", "") : "/";
    }

    private static boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }
}
