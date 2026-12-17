package ru.tattoo.maxsim.controller.admin;

import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;
import ru.tattoo.maxsim.model.SeoSettings;
import ru.tattoo.maxsim.service.SeoSettingsService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SeoAdminControllerTest {

    private final SeoSettingsService service = mock(SeoSettingsService.class);
    private final SeoAdminController controller = new SeoAdminController(service);
    private final SeoSettings settings = new SeoSettings();

    @Test
    void updatesSitemapAndReturnsFragment() {
        when(service.getOrCreate()).thenReturn(settings);

        ExtendedModelMap model = new ExtendedModelMap();
        String view = controller.updateSitemap(false, "/\n/blog", model);

        verify(service).updateSitemap(false, "/\n/blog");
        assertThat(view).isEqualTo("fragment-admin/settings::sitemap-settings");
        assertThat(model.get("seoSettings")).isSameAs(settings);
    }

    @Test
    void updatesRobotsAndReturnsFragment() {
        when(service.getOrCreate()).thenReturn(settings);

        ExtendedModelMap model = new ExtendedModelMap();
        String view = controller.updateRobots("User-agent: *\nDisallow: /lk", model);

        verify(service).updateRobots("User-agent: *\nDisallow: /lk");
        assertThat(view).isEqualTo("fragment-admin/settings::robots-settings");
        assertThat(model.get("seoSettings")).isSameAs(settings);
    }
}
