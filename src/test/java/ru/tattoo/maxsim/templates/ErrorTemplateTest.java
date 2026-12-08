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

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ErrorTemplateTest {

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
    void custom404PageHasBrandAndStandaloneStyles() {
        MockServletContext servletContext = new MockServletContext();
        JakartaServletWebApplication application =
                JakartaServletWebApplication.buildApplication(servletContext);
        IWebExchange exchange = application.buildExchange(
                new MockHttpServletRequest(servletContext),
                new MockHttpServletResponse());

        Map<String, Object> variables = new HashMap<>();
        variables.put("errorMessage", "Страница не найдена");
        variables.put("errorCode", "RESOURCE_NOT_FOUND");

        String html = engine.process("error-404",
                new WebContext(exchange, Locale.ROOT, variables));

        assertThat(html).contains(
                "error-page--404",
                "pages/error.css",
                "R1",
                "Страница не найдена",
                "На главную",
                "RESOURCE_NOT_FOUND");
    }

    @Test
    void rendersMessageFieldsAndCode() {
        MockServletContext servletContext = new MockServletContext();
        JakartaServletWebApplication application =
                JakartaServletWebApplication.buildApplication(servletContext);
        IWebExchange exchange = application.buildExchange(
                new MockHttpServletRequest(servletContext),
                new MockHttpServletResponse());

        Map<String, Object> variables = new HashMap<>();
        variables.put("errorTitle", "Проверьте данные");
        variables.put("errorMessage", "Имя обязательно");
        variables.put("errorCode", "VALIDATION_FAILED");
        variables.put("fieldErrors", Map.of("name", "Имя обязательно"));

        String html = engine.process("test/error-wrapper",
                new WebContext(exchange, Locale.ROOT, variables));

        assertThat(html).contains("data-error-message", "data-error-field",
                "Имя обязательно", "VALIDATION_FAILED", "Проверьте данные");
    }
}
