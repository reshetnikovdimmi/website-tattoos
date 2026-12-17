package ru.tattoo.maxsim.controller;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SeoControllerTest {

    @Test
    void robotsDisallowsPrivateAreasAndPointsToSitemap() {
        String body = new SeoController("https://r1-tattoo.ru/").robots();

        assertThat(body).contains("Disallow: /admin", "Disallow: /lk",
                "Disallow: /login", "Sitemap: https://r1-tattoo.ru/sitemap.xml");
    }
}
