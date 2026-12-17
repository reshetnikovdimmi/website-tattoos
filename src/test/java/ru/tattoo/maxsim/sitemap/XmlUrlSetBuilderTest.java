package ru.tattoo.maxsim.sitemap;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import ru.tattoo.maxsim.model.SeoSettings;
import ru.tattoo.maxsim.service.SeoSettingsService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class XmlUrlSetBuilderTest {

    private final SeoSettingsService service = mock(SeoSettingsService.class);
    private final XmlUrlSetBuilder builder = new XmlUrlSetBuilder(service);

    @Test
    void buildsOnlyConfiguredPathsAndRespectsDisabledFlag() {
        ReflectionTestUtils.setField(builder, "baseUrl", "https://example.test/");
        SeoSettings settings = new SeoSettings();
        settings.setSitemapEnabled(true);
        settings.setSitemapPaths("/\n/gallery\n/contact");
        when(service.getOrCreate()).thenReturn(settings);

        XmlUrlSet set = builder.buildSitemap();

        assertThat(set.getUrls()).extracting(XmlUrl::getLoc)
                .containsExactly("https://example.test/", "https://example.test/gallery",
                        "https://example.test/contact");

        settings.setSitemapEnabled(false);
        assertThat(builder.buildSitemap().getUrls()).isEmpty();
    }
}
