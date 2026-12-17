package ru.tattoo.maxsim.service;

import org.junit.jupiter.api.Test;
import ru.tattoo.maxsim.model.SeoSettings;
import ru.tattoo.maxsim.model.SettingWebsite;
import ru.tattoo.maxsim.repository.SettingWebsiteRepository;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SeoSettingsServiceTest {

    private final SettingWebsiteRepository repository = mock(SettingWebsiteRepository.class);
    private final SeoSettingsService service = new SeoSettingsService(repository);

    @Test
    void createsDefaultSitemapAndRobotsWhenMissing() {
        when(repository.findFirstBySection("sitemap")).thenReturn(Optional.empty());
        when(repository.findFirstBySection("robots")).thenReturn(Optional.empty());
        when(repository.save(any(SettingWebsite.class))).thenAnswer(i -> i.getArgument(0));

        SeoSettings settings = service.getOrCreate();

        assertThat(settings.isSitemapEnabled()).isTrue();
        assertThat(settings.getSitemapPaths()).contains("/gallery", "/contact");
        assertThat(settings.getRobotsTxt()).contains("User-agent: *", "Sitemap:");
    }

    @Test
    void updatesSitemapAndRobots() {
        SettingWebsite sitemap = new SettingWebsite();
        sitemap.setSection("sitemap");
        sitemap.setTitle("true");
        SettingWebsite robots = new SettingWebsite();
        robots.setSection("robots");
        when(repository.findFirstBySection("sitemap")).thenReturn(Optional.of(sitemap));
        when(repository.findFirstBySection("robots")).thenReturn(Optional.of(robots));
        when(repository.save(any(SettingWebsite.class))).thenAnswer(i -> i.getArgument(0));

        service.updateSitemap(false, "/\n/blog");
        service.updateRobots("User-agent: *\nDisallow: /admin");

        assertThat(sitemap.getTitle()).isEqualTo("false");
        assertThat(sitemap.getDescription()).isEqualTo("/\n/blog");
        assertThat(robots.getDescription()).contains("Disallow: /admin");
    }
}
