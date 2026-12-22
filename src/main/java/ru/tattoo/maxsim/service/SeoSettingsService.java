package ru.tattoo.maxsim.service;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.tattoo.maxsim.model.SeoSettings;
import ru.tattoo.maxsim.model.SettingWebsite;
import ru.tattoo.maxsim.repository.SettingWebsiteRepository;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Sitemap/robots settings are stored as two rows of the existing setting_website
 * table: section=sitemap (title=enabled, description=selected paths) and section=robots
 * (description=disallowed paths or legacy full robots.txt parsed for compatibility).
 */
@Service
public class SeoSettingsService {

    private final SettingWebsiteRepository repository;

    public SeoSettingsService(SettingWebsiteRepository repository) {
        this.repository = repository;
    }

    /**
     * Read-only projection of the sitemap/robots settings. Initial rows are created by
     * Liquibase; if a row is missing, safe empty values are returned and no write happens on GET.
     */
    public SeoSettings getSettings() {
        SettingWebsite sitemap = repository.findFirstBySection("sitemap").orElse(null);
        SettingWebsite robots = repository.findFirstBySection("robots").orElse(null);
        List<String> paths = sitemap == null || sitemap.getDescription() == null
                ? List.of() : parsePaths(sitemap.getDescription());
        List<String> disallowed = robots == null ? List.of() : parseRobots(robots.getDescription());
        return new SeoSettings(sitemap != null && !"false".equalsIgnoreCase(sitemap.getTitle()), paths, disallowed);
    }

    @Transactional
    @CacheEvict(cacheNames = "siteChrome", allEntries = true)
    public SeoSettings updateSitemap(boolean enabled, List<String> paths) {
        SettingWebsite sitemap = sitemapRow();
        sitemap.setTitle(String.valueOf(enabled));
        sitemap.setDescription(join(normalizePaths(paths)));
        repository.save(sitemap);
        return getSettings();
    }

    @Transactional
    @CacheEvict(cacheNames = "siteChrome", allEntries = true)
    public SeoSettings updateRobots(List<String> disallowedPaths) {
        SettingWebsite robots = robotsRow();
        robots.setDescription(join(normalizePaths(disallowedPaths)));
        repository.save(robots);
        return getSettings();
    }

    public static String buildRobots(List<String> disallowedPaths, String baseUrl) {
        StringBuilder body = new StringBuilder("User-agent: *\nAllow: /\n");
        for (String path : normalizePaths(disallowedPaths)) {
            body.append("Disallow: ").append(path).append('\n');
        }
        body.append("Sitemap: ").append(baseUrl == null ? "https://r1-tattoo.ru" : baseUrl)
                .append("/sitemap.xml\n");
        return body.toString();
    }

    private SettingWebsite sitemapRow() {
        return repository.findFirstBySection("sitemap").orElseGet(() -> {
            SettingWebsite row = new SettingWebsite();
            row.setSection("sitemap");
            row.setTitle("true");
            row.setDescription("");
            return repository.save(row);
        });
    }

    private SettingWebsite robotsRow() {
        return repository.findFirstBySection("robots").orElseGet(() -> {
            SettingWebsite row = new SettingWebsite();
            row.setSection("robots");
            row.setDescription("");
            return repository.save(row);
        });
    }

    private static List<String> parseRobots(String text) {
        if (text == null) {
            return List.of();
        }
        if (text.isBlank()) {
            return List.of();
        }
        List<String> result = new ArrayList<>();
        for (String line : text.split("\\R")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("Disallow:")) {
                result.add(normalizePath(trimmed.substring("Disallow:".length()).trim()));
            } else if (!trimmed.contains(":") && trimmed.startsWith("/")) {
                result.add(normalizePath(trimmed));
            }
        }
        return result;
    }

    private static List<String> parsePaths(String text) {
        if (text == null) {
            return List.of();
        }
        return normalizePaths(Arrays.asList(text.split("\\R")));
    }

    private static List<String> normalizePaths(List<String> paths) {
        if (paths == null) {
            return List.of();
        }
        List<String> result = new ArrayList<>();
        for (String raw : paths) {
            if (raw == null) {
                continue;
            }
            for (String part : raw.split("[,\\r\\n]+")) {
                String trimmed = part.trim();
                if (!trimmed.isEmpty()) {
                    result.add(normalizePath(trimmed));
                }
            }
        }
        return result.stream().distinct().toList();
    }

    private static String normalizePath(String path) {
        String value = path.startsWith("/") ? path : "/" + path;
        if (value.length() > 1 && !"/api/".equals(value)) {
            value = value.replaceAll("/+$", "");
        }
        return value;
    }

    private static String join(List<String> values) {
        return String.join("\n", values);
    }
}
