package ru.tattoo.maxsim.model;

import java.util.List;

/**
 * Indexing settings projected from the generic SettingWebsite rows
 * (sections "sitemap" and "robots").
 */
public record SeoSettings(
        boolean sitemapEnabled,
        List<String> sitemapPaths,
        List<String> robotsDisallowed
) {
    public boolean isSitemapEnabled() {
        return sitemapEnabled;
    }

    public List<String> getSitemapPaths() {
        return sitemapPaths;
    }

    public List<String> getRobotsDisallowed() {
        return robotsDisallowed;
    }
}
