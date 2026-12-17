package ru.tattoo.maxsim.controller.admin;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import ru.tattoo.maxsim.service.SeoSettingsService;

@Controller
@RequestMapping("/admin/seo")
public class SeoAdminController {

    private final SeoSettingsService seoSettingsService;

    public SeoAdminController(SeoSettingsService seoSettingsService) {
        this.seoSettingsService = seoSettingsService;
    }

    @PostMapping("/sitemap")
    public String updateSitemap(@RequestParam(value = "sitemapEnabled", defaultValue = "false") boolean enabled,
                                @RequestParam(value = "sitemapPaths", required = false) String paths,
                                Model model) {
        seoSettingsService.updateSitemap(enabled, paths);
        model.addAttribute("seoSettings", seoSettingsService.getOrCreate());
        return "fragment-admin/settings::sitemap-settings";
    }

    @PostMapping("/robots")
    public String updateRobots(@RequestParam(value = "robotsTxt", required = false) String robotsTxt,
                               Model model) {
        seoSettingsService.updateRobots(robotsTxt);
        model.addAttribute("seoSettings", seoSettingsService.getOrCreate());
        return "fragment-admin/settings::robots-settings";
    }
}
