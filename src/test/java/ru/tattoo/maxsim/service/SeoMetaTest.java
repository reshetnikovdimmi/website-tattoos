package ru.tattoo.maxsim.service;

import org.junit.jupiter.api.Test;
import ru.tattoo.maxsim.model.ContactInfo;
import ru.tattoo.maxsim.model.DTO.SiteChrome;
import ru.tattoo.maxsim.model.SettingWebsite;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SeoMetaTest {

    @Test
    void publicPagesHaveCanonicalOpenGraphAndJsonLd() {
        SettingWebsite home = new SettingWebsite();
        home.setSection("home-title");
        home.setTitle("R1-TATTOO");
        home.setDescription("Тату-студия в Омске");
        ContactInfo contact = new ContactInfo();
        contact.setTell("+79990000000");
        SiteChrome chrome = new SiteChrome(contact, List.of(home));

        SeoMeta seo = SeoMeta.from("/gallery", chrome, "https://r1-tattoo.ru/");

        assertThat(seo.title()).contains("Галерея");
        assertThat(seo.description()).contains("Работы студии");
        assertThat(seo.canonical()).isEqualTo("https://r1-tattoo.ru/gallery");
        assertThat(seo.robots()).isEqualTo("index,follow");
        assertThat(seo.ogImage()).startsWith("https://r1-tattoo.ru/");
        assertThat(seo.jsonLd()).contains("LocalBusiness", "R1-TATTOO", "+79990000000");
    }

    @Test
    void privatePagesAreNoindexWithoutCanonicalOrJsonLd() {
        SettingWebsite home = new SettingWebsite();
        home.setSection("home-title");
        SeoMeta seo = SeoMeta.from("/lk", new SiteChrome(null, List.of(home)), "https://r1-tattoo.ru");

        assertThat(seo.noindex()).isTrue();
        assertThat(seo.robots()).isEqualTo("noindex,nofollow");
        assertThat(seo.canonical()).isNull();
        assertThat(seo.jsonLd()).isNull();
    }

    @Test
    void eachPublicRouteHasItsOwnTitle() {
        SiteChrome chrome = new SiteChrome(null, List.of());
        assertThat(SeoMeta.from("/", chrome, "https://r1-tattoo.ru").title())
                .isNotEqualTo(SeoMeta.from("/blog", chrome, "https://r1-tattoo.ru").title());
        assertThat(SeoMeta.from("/reviews", chrome, "https://r1-tattoo.ru").description())
                .isNotEqualTo(SeoMeta.from("/contact", chrome, "https://r1-tattoo.ru").description());
    }
}
