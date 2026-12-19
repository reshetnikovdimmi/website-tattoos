package ru.tattoo.maxsim.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import ru.tattoo.maxsim.model.SeoPath;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class SeoPathRegistryTest {

    @Autowired
    private SeoPathRegistry registry;

    @Test
    void discoversPublicPagesAndAddsRecommendedRobotsRules() {
        List<String> paths = registry.publicPages().stream().map(SeoPath::path).toList();

        assertThat(paths).contains("/", "/gallery", "/sketches", "/about-me", "/blog", "/reviews", "/contact");
        assertThat(paths).doesNotContain("/admin", "/lk", "/login", "/registration", "/error");

        assertThat(registry.robotsPaths())
                .anyMatch(page -> "/admin".equals(page.path()) && page.recommendedDisallowRobots())
                .anyMatch(page -> "/gallery".equals(page.path()) && !page.recommendedDisallowRobots());
    }
}
