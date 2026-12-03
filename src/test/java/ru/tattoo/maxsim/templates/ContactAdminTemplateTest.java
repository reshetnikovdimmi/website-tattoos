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

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ContactAdminTemplateTest {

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
    void contactFormUsesPriceAdminStylesAndContactFragment() {
        ContactInfo info = new ContactInfo();
        info.setId(7L);
        info.setName("Студия");
        info.setTell("+7 900 000-00-00");
        info.setEmail("studio@example.com");
        info.setAddress("Омск");
        info.setWorkHours("10:00-20:00");
        info.setMapIframe("<iframe src=\"https://yandex.ru/map-widget/v1/\"></iframe>");

        Map<String, Object> variables = new HashMap<>();
        variables.put("contactInfo", info);
        String html = render("test/contact-admin-wrapper", variables);

        assertThat(html).contains(
                "contact-admin",
                "price-admin",
                "price-admin__input",
                "data-fragment-name=\"contact-admin\"",
                "data-container-selector=\".contact-admin\"",
                "data-refresh-selector=\".footer-section\"",
                "data-refresh-url=\"/admin/setting/footer-fragment\"",
                "data-target=\"#contactMapHelpModal\"",
                "Код карты (iframe / HTML)");
        assertThat(html).doesNotContain("instruction-card");
    }

    @Test
    void mapInstructionModalRendersSteps() {
        String html = render("test/contact-map-modal-wrapper", Map.of());
        assertThat(html).contains(
                "contactMapHelpModal",
                "contact-map-instruction__steps",
                "Виджет с картой",
                "весь HTML-код",
                "Закрыть");
    }

    private String render(String template, Map<String, Object> variables) {
        MockServletContext servletContext = new MockServletContext();
        JakartaServletWebApplication application =
                JakartaServletWebApplication.buildApplication(servletContext);
        IWebExchange exchange = application.buildExchange(
                new MockHttpServletRequest(servletContext),
                new MockHttpServletResponse());
        return engine.process(template, new WebContext(exchange, Locale.ROOT, variables));
    }
}
