package ru.tattoo.maxsim.model;

/**
 * Indexing settings projected from the generic SettingWebsite rows
 * (sections "sitemap" and "robots").
 */
public record SeoSettings(
        boolean sitemapEnabled,
        String sitemapPaths,
        String robotsTxt
) {
    public boolean isSitemapEnabled() {
        return sitemapEnabled;
    }

    public String getSitemapPaths() {
        return sitemapPaths;
    }

    public String getRobotsTxt() {
        return robotsTxt;
    }
}
