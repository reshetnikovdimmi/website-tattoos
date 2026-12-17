package ru.tattoo.maxsim.controller;

import org.junit.jupiter.api.Test;
import ru.tattoo.maxsim.model.SeoSettings;
import org.springframework.ui.ExtendedModelMap;
import ru.tattoo.maxsim.service.SeoSettingsService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SeoControllerTest {

    @Test
    void robotsDisallowsPrivateAreasAndPointsToSitemap() {
        SeoSettingsService service = mock(SeoSettingsService.class);
        SeoSettings settings = new SeoSettings(true, SeoSettingsService.DEFAULT_PATHS, SeoSettingsService.defaultRobots());
        when(service.getOrCreate()).thenReturn(settings);

        String body = new SeoController("https://r1-tattoo.ru/", service).robots();

        assertThat(body).contains("Disallow: /admin", "Disallow: /lk",
                "Disallow: /login", "Sitemap: https://r1-tattoo.ru/sitemap.xml");
    }

    @Test
    void sitemapContainsConfiguredPaths() {
        SeoSettingsService service = mock(SeoSettingsService.class);
        SeoSettings settings = new SeoSettings(true, "/\n/gallery", null);
        when(service.getOrCreate()).thenReturn(settings);

        String xml = new SeoController("https://r1-tattoo.ru/", service).sitemap();

        assertThat(xml).contains("<loc>https://r1-tattoo.ru/</loc>",
                "<loc>https://r1-tattoo.ru/gallery</loc>", "</urlset>");
        assertThat(xml).doesNotContain("<loc>https://r1-tattoo.ru/blog</loc>");
    }

    @Test
    void disabledSitemapIsEmpty() {
        SeoSettingsService service = mock(SeoSettingsService.class);
        when(service.getOrCreate()).thenReturn(new SeoSettings(false, "/", null));

        String xml = new SeoController("https://r1-tattoo.ru", service).sitemap();

        assertThat(xml).contains("<urlset").doesNotContain("<url>");
    }

    @Test
    void adminUpdatesReturnIndexingFragments() {
        SeoSettingsService service = mock(SeoSettingsService.class);
        SeoSettings settings = new SeoSettings(true, "/", "User-agent: *");
        when(service.getOrCreate()).thenReturn(settings);
        SeoController controller = new SeoController("https://r1-tattoo.ru", service);

        ExtendedModelMap sitemapModel = new ExtendedModelMap();
        String sitemapView = controller.updateSitemap(false, "/\n/blog", sitemapModel);
        assertThat(sitemapView).isEqualTo("fragment-admin/settings::sitemap-settings");
        assertThat(sitemapModel.get("seoSettings")).isSameAs(settings);

        ExtendedModelMap robotsModel = new ExtendedModelMap();
        String robotsView = controller.updateRobots("User-agent: *\nDisallow: /lk", robotsModel);
        assertThat(robotsView).isEqualTo("fragment-admin/settings::robots-settings");
        assertThat(robotsModel.get("seoSettings")).isSameAs(settings);
    }
}
