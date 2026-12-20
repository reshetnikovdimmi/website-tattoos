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
import ru.tattoo.maxsim.model.AboutPage;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AboutMeAdminTemplateTest {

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
    void rendersEmptyFormHintWhenNoAboutPageRecordExists() {
        MockServletContext servletContext = new MockServletContext();
        JakartaServletWebApplication application = JakartaServletWebApplication.buildApplication(servletContext);
        IWebExchange exchange = application.buildExchange(new MockHttpServletRequest(servletContext),
                new MockHttpServletResponse());
        String html = engine.process("test/about-me-admin-wrapper",
                new WebContext(exchange, Locale.ROOT, new HashMap<>()));

        assertThat(html).contains("Страница ещё не заполнена", "name=\"heading\"", "name=\"file\"");
    }

    @Test
    void rendersEditableAboutPageFieldsAndImageUpload() {
        AboutPage page = new AboutPage();
        page.setId(7L);
        page.setHeading("Заголовок страницы");
        page.setIntro("Вступление");
        page.setAboutTitle("О МНЕ");
        page.setAboutContent("Текст обо мне");
        page.setQualityTitle("МОЕ КАЧЕСТВО");
        page.setQualityContent("Текст качества");
        page.setQualityItems("Пункт 1\nПункт 2");
        page.setImageName("about.jpg");

        Map<String, Object> variables = new HashMap<>();
        variables.put("aboutPage", page);

        MockServletContext servletContext = new MockServletContext();
        JakartaServletWebApplication application = JakartaServletWebApplication.buildApplication(servletContext);
        IWebExchange exchange = application.buildExchange(new MockHttpServletRequest(servletContext),
                new MockHttpServletResponse());
        String html = engine.process("test/about-me-admin-wrapper",
                new WebContext(exchange, Locale.ROOT, variables));

        assertThat(html).contains(
                "about-me-page-container",
                "nav-pills", "about-me-main", "about-me-about", "about-me-quality",
                "admin-form-grid", "admin-upload-col", "admin-form-col", "admin-upload-area",
                "action=\"/admin/about-me/image-import\"",
                "name=\"heading\"", "value=\"Заголовок страницы\"",
                "name=\"intro\"", "name=\"aboutTitle\"",
                "name=\"aboutContent\"", "name=\"qualityTitle\"",
                "name=\"qualityContent\"", "name=\"qualityItems\"",
                "name=\"file\"", "type=\"file\"",
                "/images/about.jpg", "Пункт 1\nПункт 2");
    }
}
