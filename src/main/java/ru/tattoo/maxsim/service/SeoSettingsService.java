package ru.tattoo.maxsim.service;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.tattoo.maxsim.model.SeoSettings;
import ru.tattoo.maxsim.model.SettingWebsite;
import ru.tattoo.maxsim.repository.SettingWebsiteRepository;

/**
 * Sitemap/robots settings are stored as two rows of the existing setting_website
 * table: section=sitemap (title=enabled, description=paths) and section=robots
 * (description=robots.txt). No separate Seo table is needed.
 */
@Service
public class SeoSettingsService {

    public static final String DEFAULT_PATHS = "/\n/gallery\n/sketches\n/about-me\n/blog\n/reviews\n/contact";

    private final SettingWebsiteRepository repository;

    public SeoSettingsService(SettingWebsiteRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public SeoSettings getOrCreate() {
        SettingWebsite sitemap = sitemapRow();
        SettingWebsite robots = robotsRow();
        return new SeoSettings(
                !"false".equalsIgnoreCase(sitemap.getTitle()),
                sitemap.getDescription() == null || sitemap.getDescription().isBlank()
                        ? DEFAULT_PATHS : sitemap.getDescription(),
                robots.getDescription());
    }

    @Transactional
    @CacheEvict(cacheNames = "siteChrome", allEntries = true)
    public SeoSettings updateSitemap(boolean enabled, String paths) {
        SettingWebsite sitemap = sitemapRow();
        sitemap.setTitle(String.valueOf(enabled));
        sitemap.setDescription(paths == null || paths.isBlank() ? DEFAULT_PATHS : paths.trim());
        repository.save(sitemap);
        return getOrCreate();
    }

    @Transactional
    @CacheEvict(cacheNames = "siteChrome", allEntries = true)
    public SeoSettings updateRobots(String robotsTxt) {
        SettingWebsite robots = robotsRow();
        robots.setDescription(robotsTxt == null || robotsTxt.isBlank() ? defaultRobots() : robotsTxt.trim());
        repository.save(robots);
        return getOrCreate();
    }

    private SettingWebsite sitemapRow() {
        return repository.findFirstBySection("sitemap").orElseGet(() -> {
            SettingWebsite row = new SettingWebsite();
            row.setSection("sitemap");
            row.setTitle("true");
            row.setDescription(DEFAULT_PATHS);
            return repository.save(row);
        });
    }

    private SettingWebsite robotsRow() {
        return repository.findFirstBySection("robots").orElseGet(() -> {
            SettingWebsite row = new SettingWebsite();
            row.setSection("robots");
            row.setDescription(defaultRobots());
            return repository.save(row);
        });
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
