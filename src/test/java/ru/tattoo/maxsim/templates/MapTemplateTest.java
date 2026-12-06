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
import ru.tattoo.maxsim.model.ContactInfo;
import ru.tattoo.maxsim.model.EmailDetails;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class MapTemplateTest {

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
    void mapShowcaseRendersContactsMapAndForm() {
        ContactInfo contact = new ContactInfo();
        contact.setName("R1-TATTOO");
        contact.setAddress("Омск, Лермонтова 81");
        contact.setTell("+7 900 000-00-00");
        contact.setEmail("studio@example.com");
        contact.setWorkHours("Пн-Пт: 10:00-20:00,Сб: 12:00-18:00");
        contact.setLongitude(73.368229);
        contact.setLatitude(54.987563);
        contact.setMapIframe("<iframe src=\"https://yandex.ru/map-widget/v1/test\"></iframe>");

        Map<String, Object> variables = new HashMap<>();
        variables.put("contact", List.of(contact));
        variables.put("details", new EmailDetails());

        String html = render(variables);

        assertThat(html).contains(
                "map-showcase",
                "map-showcase__grid",
                "map-contact-card",
                "map-showcase__route",
                "R1-TATTOO",
                "Омск, Лермонтова 81",
                "tel:+7 900 000-00-00",
                "mailto:studio@example.com",
                "Пн-Пт: 10:00-20:00",
                "contact-form");
    }

    private String render(Map<String, Object> variables) {
        MockServletContext servletContext = new MockServletContext();
        JakartaServletWebApplication application =
                JakartaServletWebApplication.buildApplication(servletContext);
        IWebExchange exchange = application.buildExchange(
                new MockHttpServletRequest(servletContext),
                new MockHttpServletResponse());
        return engine.process("test/map-wrapper", new WebContext(exchange, Locale.ROOT, variables));
    }
}
