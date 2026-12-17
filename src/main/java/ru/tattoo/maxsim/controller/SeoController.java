package ru.tattoo.maxsim.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.tattoo.maxsim.model.SeoSettings;
import ru.tattoo.maxsim.service.SeoSettingsService;

@RestController
public class SeoController {

    private final String baseUrl;
    private final SeoSettingsService seoSettingsService;

    public SeoController(@Value("${app.site.base-url:https://r1-tattoo.ru}") String baseUrl,
                         SeoSettingsService seoSettingsService) {
        this.baseUrl = baseUrl == null || baseUrl.isBlank()
                ? "https://r1-tattoo.ru" : baseUrl.replaceAll("/+$", "");
        this.seoSettingsService = seoSettingsService;
    }

    @GetMapping(value = "/robots.txt", produces = MediaType.TEXT_PLAIN_VALUE)
    public String robots() {
        SeoSettings settings = seoSettingsService.getOrCreate();
        if (settings.getRobotsTxt() == null || settings.getRobotsTxt().isBlank()) {
            return defaultRobots();
        }
        return settings.getRobotsTxt();
    }

    private String defaultRobots() {
        return """
                User-agent: *
                Allow: /
                Disallow: /admin
                Disallow: /lk
                Disallow: /login
                Disallow: /registration
                Disallow: /user-info
                Disallow: /profile-editing
                Disallow: /api/
                Sitemap: %s/sitemap.xml
                """.formatted(baseUrl);
    }
}
