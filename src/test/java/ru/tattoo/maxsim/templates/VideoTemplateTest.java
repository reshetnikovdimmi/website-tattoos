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
import ru.tattoo.maxsim.model.Video;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class VideoTemplateTest {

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
    void publicVideoSectionRendersCards() {
        String html = process("test/public-video-wrapper", "carousel");
        assertThat(html).contains("video-heading", "video-carousel", "owl-carousel", "video-card",
                "data-video-url=\"https://vk.com/video_ext.php?oid=1\"",
                "Первый ролик");
    }

    @Test
    void adminVideoSectionRendersVerticalFormAndList() {
        String html = process("test/admin-video-wrapper", "home");
        assertThat(html).contains("video-admin", "video-admin-form", "video-admin-input",
                "video-admin-card", "data-target=\"#videoInstructionModal\"",
                "Как получить ссылку?");
    }

    @Test
    void instructionModalRendersTabsAndSteps() {
        String html = process("test/video-instruction-wrapper", "carousel");
        assertThat(html).contains("videoInstructionModal", "video-instruction__tabs",
                "ВКонтакте", "YouTube", "Rutube", "Скопируйте значение атрибута");
    }

    private String process(String template, String modelName) {
        Video video = new Video();
        video.setId(1L);
        video.setTitle("Первый ролик");
        video.setDescription("Описание ролика");
        video.setVideoUrl("https://vk.com/video_ext.php?oid=1");
        video.setIsActive(true);
        video.setDisplayOrder(1);

        Home home = new Home();
        home.setVideos(List.of(video));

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
