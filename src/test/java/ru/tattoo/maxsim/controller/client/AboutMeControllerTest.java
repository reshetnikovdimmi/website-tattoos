package ru.tattoo.maxsim.controller.client;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.ui.ExtendedModelMap;
import ru.tattoo.maxsim.model.ReviewsUser;
import ru.tattoo.maxsim.service.interf.ImagesQueryService;
import ru.tattoo.maxsim.service.interf.ReviewService;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AboutMeControllerTest {

    private final AboutMeController controller = new AboutMeController();
    private final ReviewService reviewService = mock(ReviewService.class);

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(controller, "reviewService", reviewService);
        ReflectionTestUtils.setField(controller, "imagesService", mock(ImagesQueryService.class));
    }

    @Test
    void exposesOnlyRatedReviewsForTheTestimonialsSlider() {
        ReviewsUser rated = new ReviewsUser();
        rated.setComment("С оценкой");
        rated.setRating(4);
        ReviewsUser unrated = new ReviewsUser();
        unrated.setComment("Без оценки");

        when(reviewService.findLimit()).thenReturn(List.of(rated, unrated));

        ExtendedModelMap model = new ExtendedModelMap();
        String view = controller.about(model);

        assertThat(view).isEqualTo("about-me");
        assertThat((List<ReviewsUser>) model.get("ratedReviews")).containsExactly(rated);
        assertThat(model.get("hasRatedReviews")).isEqualTo(true);
    }

    @Test
    void exposesFallbackStateWhenNoRatedReviewsExist() {
        when(reviewService.findLimit()).thenReturn(List.of(new ReviewsUser()));

        ExtendedModelMap model = new ExtendedModelMap();
        controller.about(model);

        assertThat((List<ReviewsUser>) model.get("ratedReviews")).isEmpty();
        assertThat(model.get("hasRatedReviews")).isEqualTo(false);
    }
}
