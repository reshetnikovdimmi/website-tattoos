package ru.tattoo.maxsim.templates;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockServletContext;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import org.thymeleaf.web.IWebExchange;
import org.thymeleaf.web.servlet.JakartaServletWebApplication;
import ru.tattoo.maxsim.model.SeoSettings;
import ru.tattoo.maxsim.model.SeoPath;
import ru.tattoo.maxsim.model.SettingWebsite;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SeoSettingsTemplateTest {

    private TemplateEngine engine;

    @BeforeEach
    void setUp() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode("HTML");
        resolver.setCharacterEncoding("UTF-8");
        SpringTemplateEngine engine = new SpringTemplateEngine();
        engine.setTemplateResolver(resolver);
        this.engine = engine;
    }

    @Test
    void rendersPageSeoCardsAndIndexingFragments() {
        SettingWebsite about = new SettingWebsite();
        about.setId(54L);
        about.setSection("about-title");
        about.setTitle("О мастере — R1");
        about.setDescription("Описание о мастере");
        SettingWebsite contact = new SettingWebsite();
        contact.setId(55L);
        contact.setSection("contact-title");
        contact.setTitle("Контакты — R1");
        contact.setDescription("Описание контактов");

        Map<String, Object> variables = new HashMap<>();
        variables.put("setting", List.of(about, contact));
        variables.put("seoSettings", new SeoSettings(true, List.of("/", "/gallery"), List.of("/admin")));
        variables.put("seoPages", List.of(
                new SeoPath("/", "Главная", "1.0", "daily", true, false),
                new SeoPath("/gallery", "Галерея", "0.8", "weekly", true, false),
                new SeoPath("/admin", "Админ-панель", "0.0", "never", false, true)));

        MockServletContext servletContext = new MockServletContext();
        JakartaServletWebApplication application = JakartaServletWebApplication.buildApplication(servletContext);
        IWebExchange exchange = application.buildExchange(new MockHttpServletRequest(servletContext),
                new MockHttpServletResponse());
        String html = engine.process("test/seo-settings-wrapper",
                new WebContext(exchange, Locale.ROOT, variables));

        assertThat(html).contains(
                "about-title", "contact-title", "sitemap-settings", "robots-settings",
                "О мастере — R1", "Контакты — R1",
                "/admin/seo/sitemap", "/admin/seo/robots",
                "name=\"sitemapEnabled\"", "name=\"paths\"", "name=\"disallowPaths\"",
                "value=\"/gallery\"", "Рекомендуется", "Рекомендуется закрыть",
                "Рекомендуется оставить открытым",
                "Как добавить Sitemap и robots.txt в Яндекс и Google",
                "webmaster.yandex.ru", "search.google.com/search-console",
                "Индексирование → Файлы Sitemap", "Анализ robots.txt",
                "Настройки → robots.txt",
                "https://r1-tattoo.ru/sitemap.xml",
                "seoInstructionModal", "data-dismiss=\"modal\"",
                "Что отмечать в полях Sitemap и robots.txt",
                "Список формируется автоматически");
        assertThat(html).doesNotContain("name=\"sitemapPaths\"", "name=\"robotsTxt\"",
                "modal-dialog-scrollable", "Что писать в полях Sitemap и robots.txt",
                "по одному адресу в строке");
    }

    @Test
    void settingsPageHasSeparateIndexingTab() throws Exception {
        String source = org.springframework.util.StreamUtils.copyToString(
                getClass().getResourceAsStream("/templates/fragment-admin/settings.html"),
                java.nio.charset.StandardCharsets.UTF_8);

        assertThat(source).contains("id=\"v-head-tab\"", "id=\"v-seo-indexing-tab\"",
                "id=\"v-seo-indexing\"", "Sitemap и robots.txt");
        assertThat(source.indexOf("about-title")).isLessThan(source.indexOf("class=\"empty-descriptions\""));
        assertThat(source.indexOf("about-title")).isLessThan(source.indexOf("id=\"v-seo-indexing\""));
        assertThat(source.indexOf("sitemap-settings")).isGreaterThan(source.indexOf("id=\"v-seo-indexing\""));
        assertThat(source).contains("data-toggle=\"modal\"", "data-target=\"#seoInstructionModal\"",
                "seo-indexing-help");
        assertThat(source).doesNotContain("seo-help-card");
    }
}
