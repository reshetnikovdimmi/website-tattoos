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
import ru.tattoo.maxsim.model.DTO.PageResult;
import ru.tattoo.maxsim.model.Images;
import ru.tattoo.maxsim.util.PageSize;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ReviewPickerTemplateTest {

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
    void pickerRendersGalleryItemsAndPagination() {
        Images image = new Images();
        image.setImageName("work-1.jpg");
        PageResult<Images> gallery = new PageResult<>(
                List.of(image), 0, PageSize.IMG_9.getPageSize(), 2, 10, PageSize.getPageSizes());

        Map<String, Object> variables = new HashMap<>();
        variables.put("gallery", gallery);
        String html = render(variables);

        assertThat(html).contains(
                "review-picker__grid",
                "data-review-image=\"work-1.jpg\"",
                "review-picker__pagination",
                "data-review-page=\"1\"",
                "Показывать:");
    }

    @Test
    void pickerDoesNotFailWithoutGalleryData() {
        String html = render(new HashMap<>());

        assertThat(html).doesNotContain("review-picker__grid");
    }

    private String render(Map<String, Object> variables) {
        MockServletContext servletContext = new MockServletContext();
        JakartaServletWebApplication application =
                JakartaServletWebApplication.buildApplication(servletContext);
        IWebExchange exchange = application.buildExchange(
                new MockHttpServletRequest(servletContext),
                new MockHttpServletResponse());
        return engine.process("test/review-picker-wrapper",
                new WebContext(exchange, Locale.ROOT, variables));
    }
}
