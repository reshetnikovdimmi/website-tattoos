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
import ru.tattoo.maxsim.model.Home;
import ru.tattoo.maxsim.model.PriceSection;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PriceTemplateTest {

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
    void publicPriceSectionRendersModernCards() {
        String html = process("test/public-price-wrapper", "carousel");
        assertThat(html).contains("price-heading", "price-grid", "price-card",
                "Первый тариф", "Особенность");
    }

    @Test
    void adminPriceSectionRendersVerticalEditor() {
        String html = process("test/admin-price-wrapper", "home");
        assertThat(html).contains("price-admin", "price-admin__plans",
                "price-admin-plan", "price-admin__input",
                "Изменить", "Первый тариф");
    }

    private String process(String template, String modelName) {
        PriceSection category = new PriceSection();
        category.setId(1L);
        category.setCategoryTitle("Цены");
        category.setPrice("Прайс");
        category.setDescription("Описание");

        PriceSection plan = new PriceSection();
        plan.setId(2L);
        plan.setPlanName("Первый тариф");
        plan.setPrice("от 1000 ₽");
        plan.setDescription("Описание тарифа");
        plan.setFeature1("Особенность");

        Home home = new Home();
        home.setPrice(List.of(category, plan));

        MockServletContext servletContext = new MockServletContext();
        JakartaServletWebApplication application =
                JakartaServletWebApplication.buildApplication(servletContext);
        IWebExchange exchange = application.buildExchange(
                new MockHttpServletRequest(servletContext),
                new MockHttpServletResponse());

        Map<String, Object> variables = new HashMap<>();
        variables.put(modelName, List.of(home));
        return engine.process(template, new WebContext(exchange, Locale.ROOT, variables));
    }
}
