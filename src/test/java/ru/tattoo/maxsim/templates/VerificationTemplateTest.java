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
import ru.tattoo.maxsim.model.SiteVerification;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class VerificationTemplateTest {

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
    void verificationFragmentRendersHelpModalTriggerAndDeleteControls() {
        SiteVerification verification = SiteVerification.builder()
                .id(1L)
                .engine(SiteVerification.SearchEngine.YANDEX)
                .method(SiteVerification.VerificationMethod.META_TAG)
                .value("test-meta")
                .active(true)
                .build();

        String html = render("test/verification-admin-wrapper",
                Map.of("verifications", List.of(verification)));

        assertThat(html).contains(
                "verification-section",
                "data-target=\"#verificationHelpModal\"",
                "Как получить код верификации",
                "data-deletion-url=\"/admin/verification/delete\"",
                "data-action=\"toggleVerification\"",
                "data-arg=\"1\"",
                "data-admin-select",
                "admin-select__option",
                "data-value=\"YANDEX\"",
                "admin-select__native");
        assertThat(html).doesNotContain("instruction-card");
    }

    @Test
    void verificationHelpModalRendersSteps() {
        String html = render("test/verification-modal-wrapper", Map.of());
        assertThat(html).contains(
                "verificationHelpModal",
                "verification-instruction__steps",
                "мета-тег",
                "webmaster.yandex.ru",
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
