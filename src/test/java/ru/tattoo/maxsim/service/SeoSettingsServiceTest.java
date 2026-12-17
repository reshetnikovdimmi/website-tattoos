package ru.tattoo.maxsim.service;

import org.junit.jupiter.api.Test;
import ru.tattoo.maxsim.model.SeoSettings;
import ru.tattoo.maxsim.repository.SeoSettingsRepository;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SeoSettingsServiceTest {

    private final SeoSettingsRepository repository = mock(SeoSettingsRepository.class);
    private final SeoSettingsService service = new SeoSettingsService(repository);

    @Test
    void createsDefaultSitemapAndRobotsWhenMissing() {
        when(repository.findAll()).thenReturn(List.of());
        when(repository.save(any(SeoSettings.class))).thenAnswer(i -> i.getArgument(0));

        SeoSettings settings = service.getOrCreate();

        assertThat(settings.isSitemapEnabled()).isTrue();
        assertThat(settings.getSitemapPaths()).contains("/gallery", "/contact");
        assertThat(settings.getRobotsTxt()).contains("User-agent: *", "Sitemap:");
    }

    @Test
    void updatesSitemapAndRobots() {
        SeoSettings settings = new SeoSettings();
        when(repository.findAll()).thenReturn(List.of(settings));
        when(repository.save(any(SeoSettings.class))).thenAnswer(i -> i.getArgument(0));

        service.updateSitemap(false, "/\n/blog");
        service.updateRobots("User-agent: *\nDisallow: /admin");

        assertThat(settings.isSitemapEnabled()).isFalse();
        assertThat(settings.getSitemapPaths()).isEqualTo("/\n/blog");
        assertThat(settings.getRobotsTxt()).contains("Disallow: /admin");
    }
}
