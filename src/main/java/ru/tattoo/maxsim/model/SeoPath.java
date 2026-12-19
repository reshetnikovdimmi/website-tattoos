package ru.tattoo.maxsim.model;

/**
 * A public or private route exposed in the SEO admin UI.
 * public pages are candidates for sitemap.xml; all paths can be blocked in robots.txt.
 */
public record SeoPath(
        String path,
        String label,
        String priority,
        String changefreq,
        boolean sitemapCandidate,
        boolean recommendedDisallowRobots
) {
}
