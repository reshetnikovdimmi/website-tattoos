package ru.tattoo.maxsim.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.tattoo.maxsim.model.SeoSettings;
import ru.tattoo.maxsim.repository.SeoSettingsRepository;

import java.time.OffsetDateTime;

@Service
public class SeoSettingsService {

    public static final String DEFAULT_PATHS = "/\n/gallery\n/sketches\n/about-me\n/blog\n/reviews\n/contact";

    private final SeoSettingsRepository repository;

    public SeoSettingsService(SeoSettingsRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public SeoSettings getOrCreate() {
        return repository.findAll().stream().findFirst().orElseGet(() -> {
            SeoSettings settings = new SeoSettings();
            settings.setSitemapEnabled(true);
            settings.setSitemapPaths(DEFAULT_PATHS);
            settings.setRobotsTxt(defaultRobots());
            settings.setUpdatedAt(OffsetDateTime.now());
            return repository.save(settings);
        });
    }

    @Transactional
    public SeoSettings updateSitemap(boolean enabled, String paths) {
        SeoSettings settings = getOrCreate();
        settings.setSitemapEnabled(enabled);
        settings.setSitemapPaths(paths == null || paths.isBlank() ? DEFAULT_PATHS : paths.trim());
        settings.setUpdatedAt(OffsetDateTime.now());
        return repository.save(settings);
    }

    @Transactional
    public SeoSettings updateRobots(String robotsTxt) {
        SeoSettings settings = getOrCreate();
        settings.setRobotsTxt(robotsTxt == null || robotsTxt.isBlank() ? defaultRobots() : robotsTxt.trim());
        settings.setUpdatedAt(OffsetDateTime.now());
        return repository.save(settings);
    }

    public static String defaultRobots() {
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
                Sitemap: https://r1-tattoo.ru/sitemap.xml
                """.strip();
    }
}
