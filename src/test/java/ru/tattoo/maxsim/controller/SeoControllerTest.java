package ru.tattoo.maxsim.controller;

import org.junit.jupiter.api.Test;
import ru.tattoo.maxsim.model.SeoSettings;
import ru.tattoo.maxsim.service.SeoSettingsService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SeoControllerTest {

    @Test
    void robotsDisallowsPrivateAreasAndPointsToSitemap() {
        SeoSettingsService service = mock(SeoSettingsService.class);
        SeoSettings settings = new SeoSettings();
        settings.setRobotsTxt(SeoSettingsService.defaultRobots());
        when(service.getOrCreate()).thenReturn(settings);

        String body = new SeoController("https://r1-tattoo.ru/", service).robots();

        assertThat(body).contains("Disallow: /admin", "Disallow: /lk",
                "Disallow: /login", "Sitemap: https://r1-tattoo.ru/sitemap.xml");
    }
}
