package ru.tattoo.maxsim.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.util.HtmlUtils;
import ru.tattoo.maxsim.model.SeoSettings;
import ru.tattoo.maxsim.service.SeoSettingsService;

import java.time.LocalDate;
import java.util.Map;

@Controller
public class SeoController {

    private static final Map<String, String[]> URL_CONFIGS = Map.of(
            "/", new String[]{"1.0", "daily"},
            "/gallery", new String[]{"0.8", "weekly"},
            "/sketches", new String[]{"0.8", "monthly"},
            "/about-me", new String[]{"0.8", "monthly"},
            "/blog", new String[]{"0.8", "weekly"},
            "/reviews", new String[]{"0.8", "monthly"},
            "/contact", new String[]{"0.8", "monthly"}
    );

    private final String baseUrl;
    private final SeoSettingsService seoSettingsService;

    public SeoController(@Value("${app.site.base-url:https://r1-tattoo.ru}") String baseUrl,
                         SeoSettingsService seoSettingsService) {
        this.baseUrl = baseUrl == null || baseUrl.isBlank()
                ? "https://r1-tattoo.ru" : baseUrl.replaceAll("/+$", "");
        this.seoSettingsService = seoSettingsService;
    }

    @GetMapping(value = "/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
    @ResponseBody
    public String sitemap() {
        SeoSettings settings = seoSettingsService.getOrCreate();
        StringBuilder xml = new StringBuilder("""
                <?xml version="1.0" encoding="UTF-8"?>
                <urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">
                """);
        if (settings.isSitemapEnabled()) {
            String paths = settings.getSitemapPaths() == null || settings.getSitemapPaths().isBlank()
                    ? SeoSettingsService.DEFAULT_PATHS : settings.getSitemapPaths();
            String today = LocalDate.now().toString();
            for (String rawPath : paths.split("[\\r\\n,;]+")) {
                String path = rawPath.trim();
                if (path.isEmpty()) {
                    continue;
                }
                if (!path.startsWith("/")) {
                    path = "/" + path;
                }
                String[] config = URL_CONFIGS.getOrDefault(path, new String[]{"0.8", "monthly"});
                xml.append("  <url>\n")
                        .append("    <loc>").append(HtmlUtils.htmlEscape(baseUrl + path)).append("</loc>\n")
                        .append("    <lastmod>").append(today).append("</lastmod>\n")
                        .append("    <changefreq>").append(config[1]).append("</changefreq>\n")
                        .append("    <priority>").append(config[0]).append("</priority>\n")
                        .append("  </url>\n");
            }
        }
        xml.append("</urlset>\n");
        return xml.toString();
    }

    @GetMapping(value = "/robots.txt", produces = MediaType.TEXT_PLAIN_VALUE)
    @ResponseBody
    public String robots() {
        SeoSettings settings = seoSettingsService.getOrCreate();
        return settings.getRobotsTxt() == null || settings.getRobotsTxt().isBlank()
                ? SeoSettingsService.defaultRobots() : settings.getRobotsTxt();
    }

    @PostMapping("/admin/seo/sitemap")
    public String updateSitemap(@RequestParam(value = "sitemapEnabled", defaultValue = "false") boolean enabled,
                                @RequestParam(value = "sitemapPaths", required = false) String paths,
                                Model model) {
        seoSettingsService.updateSitemap(enabled, paths);
        model.addAttribute("seoSettings", seoSettingsService.getOrCreate());
        return "fragment-admin/settings::sitemap-settings";
    }

    @PostMapping("/admin/seo/robots")
    public String updateRobots(@RequestParam(value = "robotsTxt", required = false) String robotsTxt,
                               Model model) {
        seoSettingsService.updateRobots(robotsTxt);
        model.addAttribute("seoSettings", seoSettingsService.getOrCreate());
        return "fragment-admin/settings::robots-settings";
    }
}
