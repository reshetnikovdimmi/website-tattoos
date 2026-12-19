package ru.tattoo.maxsim.controller;

import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;
import ru.tattoo.maxsim.model.SeoPath;
import ru.tattoo.maxsim.model.SeoSettings;
import ru.tattoo.maxsim.service.SeoSettingsService;
import ru.tattoo.maxsim.service.SeoPathRegistry;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SeoControllerTest {

    private final SeoSettingsService service = mock(SeoSettingsService.class);
    private final SeoPathRegistry registry = mock(SeoPathRegistry.class);

    private SeoController controller() {
        return new SeoController("https://r1-tattoo.ru/", service, registry);
    }

    @Test
    void robotsDisallowsSelectedPathsAndPointsToSitemap() {
        SeoSettings settings = new SeoSettings(true, List.of("/", "/gallery"), List.of("/admin", "/lk"));
        when(service.getOrCreate()).thenReturn(settings);

        String body = controller().robots();

        assertThat(body).contains("User-agent: *", "Allow: /",
                "Disallow: /admin", "Disallow: /lk",
                "Sitemap: https://r1-tattoo.ru/sitemap.xml");
        assertThat(body).doesNotContain("Disallow: /gallery");
    }

    @Test
    void sitemapContainsSelectedPathsWithRegistryMetadata() {
        SeoSettings settings = new SeoSettings(true, List.of("/", "/gallery"), List.of());
        when(service.getOrCreate()).thenReturn(settings);
        when(registry.publicPages()).thenReturn(List.of(
                new SeoPath("/", "Главная", "1.0", "daily", true, false),
                new SeoPath("/gallery", "Галерея", "0.8", "weekly", true, false)
        ));

        String xml = controller().sitemap();

        assertThat(xml).contains("<loc>https://r1-tattoo.ru/</loc>",
                "<loc>https://r1-tattoo.ru/gallery</loc>", "<priority>1.0</priority>",
                "<changefreq>weekly</changefreq>", "</urlset>");
        assertThat(xml).doesNotContain("<loc>https://r1-tattoo.ru/blog</loc>");
    }

    @Test
    void disabledSitemapIsEmpty() {
        when(service.getOrCreate()).thenReturn(new SeoSettings(false, List.of("/"), List.of()));

        String xml = controller().sitemap();

        assertThat(xml).contains("<urlset").doesNotContain("<url>");
    }

    @Test
    void adminUpdatesReturnIndexingFragmentsWithDiscoveredPages() {
        SeoSettings settings = new SeoSettings(true, List.of("/"), List.of("/admin"));
        when(service.getOrCreate()).thenReturn(settings);
        when(registry.allPaths()).thenReturn(List.of(
                new SeoPath("/", "Главная", "1.0", "daily", true, false),
                new SeoPath("/admin", "Админ-панель", "0.0", "never", false, true)
        ));
        SeoController controller = controller();

        ExtendedModelMap sitemapModel = new ExtendedModelMap();
        String sitemapView = controller.updateSitemap(false, List.of("/", "/blog"), sitemapModel);
        verify(service).updateSitemap(false, List.of("/", "/blog"));
        assertThat(sitemapView).isEqualTo("fragment-admin/settings::sitemap-settings");
        assertThat(sitemapModel.get("seoSettings")).isSameAs(settings);
        assertThat(sitemapModel.get("seoPages")).isNotNull();

        ExtendedModelMap robotsModel = new ExtendedModelMap();
        String robotsView = controller.updateRobots(List.of("/admin", "/lk"), robotsModel);
        verify(service).updateRobots(List.of("/admin", "/lk"));
        assertThat(robotsView).isEqualTo("fragment-admin/settings::robots-settings");
        assertThat(robotsModel.get("seoPages")).isNotNull();
    }
}
