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
import ru.tattoo.maxsim.model.SeoPath;
import ru.tattoo.maxsim.service.SeoSettingsService;
import ru.tattoo.maxsim.service.SeoPathRegistry;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
public class SeoController {

    private final String baseUrl;
    private final SeoSettingsService seoSettingsService;
    private final SeoPathRegistry seoPathRegistry;

    public SeoController(@Value("${app.site.base-url:https://r1-tattoo.ru}") String baseUrl,
                         SeoSettingsService seoSettingsService,
                         SeoPathRegistry seoPathRegistry) {
        this.baseUrl = baseUrl == null || baseUrl.isBlank()
                ? "https://r1-tattoo.ru" : baseUrl.replaceAll("/+$", "");
        this.seoSettingsService = seoSettingsService;
        this.seoPathRegistry = seoPathRegistry;
    }

    @GetMapping(value = "/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
    @ResponseBody
    public String sitemap() {
        SeoSettings settings = seoSettingsService.getOrCreate();
        Map<String, SeoPath> metadata = new LinkedHashMap<>();
        for (SeoPath page : seoPathRegistry.publicPages()) {
            metadata.put(page.path(), page);
        }
        StringBuilder xml = new StringBuilder("""
                <?xml version="1.0" encoding="UTF-8"?>
                <urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">
                """);
        if (settings.isSitemapEnabled()) {
            String today = LocalDate.now().toString();
            for (String path : settings.getSitemapPaths()) {
                SeoPath page = metadata.get(path);
                String priority = page == null ? "0.8" : page.priority();
                String changefreq = page == null ? "monthly" : page.changefreq();
                xml.append("  <url>\n")
                        .append("    <loc>").append(HtmlUtils.htmlEscape(baseUrl + path)).append("</loc>\n")
                        .append("    <lastmod>").append(today).append("</lastmod>\n")
                        .append("    <changefreq>").append(changefreq).append("</changefreq>\n")
                        .append("    <priority>").append(priority).append("</priority>\n")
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
        return SeoSettingsService.buildRobots(settings.getRobotsDisallowed(), baseUrl);
    }

    @PostMapping("/admin/seo/sitemap")
    public String updateSitemap(@RequestParam(value = "sitemapEnabled", defaultValue = "false") boolean enabled,
                                @RequestParam(value = "paths", required = false) List<String> paths,
                                Model model) {
        seoSettingsService.updateSitemap(enabled, paths);
        return indexingFragment("sitemap-settings", model);
    }

    @PostMapping("/admin/seo/robots")
    public String updateRobots(@RequestParam(value = "disallowPaths", required = false) List<String> disallowPaths,
                               Model model) {
        seoSettingsService.updateRobots(disallowPaths);
        return indexingFragment("robots-settings", model);
    }

    private String indexingFragment(String fragment, Model model) {
        model.addAttribute("seoSettings", seoSettingsService.getOrCreate());
        model.addAttribute("seoPages", seoPathRegistry.allPaths());
        return "fragment-admin/settings::" + fragment;
    }
}
