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
import ru.tattoo.maxsim.model.SettingWebsite;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SettingsMediaTemplateTest {

    private TemplateEngine engine;

    @BeforeEach
    void setUp() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode("HTML");
        resolver.setCharacterEncoding("UTF-8");
        SpringTemplateEngine templateEngine = new SpringTemplateEngine();
        templateEngine.setTemplateResolver(resolver);
        this.engine = templateEngine;
    }

    @Test
    void rendersLogoCardWithDefaultAvatar() {
        String html = process("test/settings-logo-wrapper", "logo");
        assertThat(html).contains("media-editor-card", "/img/avatar.jpg",
                "data-fragment-name=\"logo\"", ".settings-logo-fragment");
    }

    @Test
    void rendersBreadcrumbCardWithDefaultAvatar() {
        String html = process("test/settings-breadcrumb-wrapper", "breadcrumb");
        assertThat(html).contains("media-editor-card", "/img/avatar.jpg",
                "data-fragment-name=\"breadcrumb-settings\"", ".settings-breadcrumb-fragment");
    }

    private String process(String template, String section) {
        SettingWebsite setting = new SettingWebsite();
        setting.setId(1L);
        setting.setSection(section);
        setting.setImageName(null);

        MockServletContext servletContext = new MockServletContext();
        JakartaServletWebApplication application =
                JakartaServletWebApplication.buildApplication(servletContext);
        IWebExchange exchange = application.buildExchange(
                new MockHttpServletRequest(servletContext),
                new MockHttpServletResponse());

        Map<String, Object> variables = new HashMap<>();
        variables.put("setting", List.of(setting));
        return engine.process(template, new WebContext(exchange, Locale.ROOT, variables));
    }
}
