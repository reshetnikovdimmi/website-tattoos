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
    void returnsEmptySettingsWithoutWritingWhenRowsAreMissing() {
        when(repository.findFirstBySection("sitemap")).thenReturn(Optional.empty());
        when(repository.findFirstBySection("robots")).thenReturn(Optional.empty());

        SeoSettings settings = service.getSettings();

        assertThat(settings.isSitemapEnabled()).isFalse();
        assertThat(settings.getSitemapPaths()).isEmpty();
        assertThat(settings.getRobotsDisallowed()).isEmpty();
        org.mockito.Mockito.verify(repository, org.mockito.Mockito.never())
                .save(any(SettingWebsite.class));
    }

    @Test
    void updatesSitemapAndRobotsCheckboxes() {
        SettingWebsite sitemap = new SettingWebsite();
        sitemap.setSection("sitemap");
        sitemap.setTitle("true");
        SettingWebsite robots = new SettingWebsite();
        robots.setSection("robots");
        when(repository.findFirstBySection("sitemap")).thenReturn(Optional.of(sitemap));
        when(repository.findFirstBySection("robots")).thenReturn(Optional.of(robots));
        when(repository.save(any(SettingWebsite.class))).thenAnswer(i -> i.getArgument(0));

        service.updateSitemap(false, List.of("/", "/blog"));
        service.updateRobots(List.of("/admin", "/lk"));

        assertThat(sitemap.getTitle()).isEqualTo("false");
        assertThat(sitemap.getDescription()).isEqualTo("/\n/blog");
        assertThat(robots.getDescription()).isEqualTo("/admin\n/lk");
    }

    @Test
    void legacyRobotsTextIsParsedIntoDisallowPaths() {
        SettingWebsite sitemap = new SettingWebsite();
        sitemap.setSection("sitemap");
        sitemap.setTitle("true");
        sitemap.setDescription("/\n/gallery");
        SettingWebsite robots = new SettingWebsite();
        robots.setSection("robots");
        robots.setDescription("User-agent: *\nAllow: /\nDisallow: /admin\nDisallow: /lk\nSitemap: x");
        when(repository.findFirstBySection("sitemap")).thenReturn(Optional.of(sitemap));
        when(repository.findFirstBySection("robots")).thenReturn(Optional.of(robots));

        SeoSettings settings = service.getSettings();

        assertThat(settings.getSitemapPaths()).containsExactly("/", "/gallery");
        assertThat(settings.getRobotsDisallowed()).containsExactly("/admin", "/lk");
    }

    @Test
    void buildsRobotsFromSelectedPaths() {
        String robots = SeoSettingsService.buildRobots(List.of("/admin", "/lk"), "https://r1-tattoo.ru");

        assertThat(robots).isEqualTo("""
                User-agent: *
                Allow: /
                Disallow: /admin
                Disallow: /lk
                Sitemap: https://r1-tattoo.ru/sitemap.xml
                """);
    }
}
