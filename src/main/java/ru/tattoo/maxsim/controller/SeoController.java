package ru.tattoo.maxsim.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SeoController {

    private final String baseUrl;

    public SeoController(@Value("${app.site.base-url:https://r1-tattoo.ru}") String baseUrl) {
        this.baseUrl = baseUrl == null || baseUrl.isBlank()
                ? "https://r1-tattoo.ru" : baseUrl.replaceAll("/+$", "");
    }

    @GetMapping(value = "/robots.txt", produces = MediaType.TEXT_PLAIN_VALUE)
    public String robots() {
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
