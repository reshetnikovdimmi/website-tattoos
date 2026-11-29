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
import ru.tattoo.maxsim.model.Blog;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class BlogPicTemplateTest {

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
    void rendersAllFourBlogImagesWithDefaultAvatar() {
        List<Blog> blog = List.of(
                blog("big-image"), blog("medium-image"),
                blog("smail-1-image"), blog("smail-2-image"));

        MockServletContext servletContext = new MockServletContext();
        JakartaServletWebApplication application =
                JakartaServletWebApplication.buildApplication(servletContext);
        IWebExchange exchange = application.buildExchange(
                new MockHttpServletRequest(servletContext),
                new MockHttpServletResponse());

        Map<String, Object> variables = new HashMap<>();
        variables.put("blog", blog);
        String html = engine.process("test/blog-pic-wrapper",
                new WebContext(exchange, Locale.ROOT, variables));

        assertThat(html).contains("media-editor-card", "/img/avatar.jpg",
                "big-image-image", "medium-image-image",
                "smail-1-image-image", "smail-2-image-image");
        assertThat(html.split("class=\"media-editor-card\"", -1).length - 1).isEqualTo(4);
    }

    private Blog blog(String section) {
        Blog blog = new Blog();
        blog.setId(1L);
        blog.setSection(section);
        return blog;
    }
}
