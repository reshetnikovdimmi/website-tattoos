package ru.tattoo.maxsim.templates;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockServletContext;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import org.thymeleaf.web.IWebExchange;
import org.thymeleaf.web.servlet.JakartaServletWebApplication;
import ru.tattoo.maxsim.model.ReviewsUser;
import ru.tattoo.maxsim.model.User;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AboutMeTestimonialsTemplateTest {

    private SpringTemplateEngine engine;

    @BeforeEach
    void setUp() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode("HTML");
        resolver.setCharacterEncoding("UTF-8");
        engine = new SpringTemplateEngine();
        engine.setTemplateResolver(resolver);
    }

    @Test
    void rendersRatedReviewImageUserAndStars() {
        ReviewsUser review = new ReviewsUser();
        review.setId(1L);
        review.setComment("Отличная работа");
        User author = new User();
        author.setLogin("Мария");
        review.setUser(author);
        review.setImageName("review.jpg");
        review.setRating(4);

        Map<String, Object> variables = new HashMap<>();
        variables.put("ratedReviews", List.of(review));
        variables.put("hasRatedReviews", true);

        String html = render(variables);

        assertThat(html).contains("Мария", "Отличная работа", "/images/review.jpg");
        assertThat(html).contains("fa-star-o");
        assertThat(html).contains("fa-star");
        assertThat(html).doesNotContain("class=\"author-pic\"");
        assertThat(html).contains("data-testimonial-bg=\"/images/review.jpg\"");
        assertThat(html).contains("data-setbg=\"/images/review.jpg\"");
    }

    @Test
    void rendersDefaultImageWhenThereAreNoRatedReviews() {
        Map<String, Object> variables = new HashMap<>();
        variables.put("ratedReviews", List.of());
        variables.put("hasRatedReviews", false);

        String html = render(variables);

        assertThat(html).doesNotContain("class=\"author-pic\"");
        assertThat(html).contains("data-setbg=\"/img/testimonial-bg.jpg\"");
        assertThat(html).contains("оценк");
    }

    @Test
    void carouselBackgroundFollowsTheActiveSlide() throws Exception {
        String js = Files.readString(Path.of("src/main/resources/static/js/modules/ui.js"));

        assertThat(js).contains("owl-item.active");
        assertThat(js).contains("data-testimonial-bg");
        assertThat(js).contains("changed.owl.carousel");
    }

    private String render(Map<String, Object> variables) {
        MockServletContext servletContext = new MockServletContext();
        JakartaServletWebApplication application = JakartaServletWebApplication.buildApplication(servletContext);
        IWebExchange exchange = application.buildExchange(
                new MockHttpServletRequest(servletContext),
                new MockHttpServletResponse());
        return engine.process("test/about-testimonials-wrapper",
                new WebContext(exchange, Locale.ROOT, variables));
    }
}
