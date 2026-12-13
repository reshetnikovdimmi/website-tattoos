package ru.tattoo.maxsim.controller.client;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.ui.ExtendedModelMap;
import ru.tattoo.maxsim.exceptions.RateLimitException;
import ru.tattoo.maxsim.model.ReviewsUser;
import ru.tattoo.maxsim.service.RateLimitService;
import ru.tattoo.maxsim.service.interf.ImagesQueryService;
import ru.tattoo.maxsim.service.interf.ReviewService;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ReviewsRateLimitTest {

    private final ReviewsController controller = new ReviewsController();

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void blocksRepeatedReviewCreationForTheSameUser() {
        ReviewService reviewService = mock(ReviewService.class);
        RateLimitService rateLimitService = mock(RateLimitService.class);
        ReflectionTestUtils.setField(controller, "reviewService", reviewService);
        ReflectionTestUtils.setField(controller, "imagesService", mock(ImagesQueryService.class));
        ReflectionTestUtils.setField(controller, "rateLimitService", rateLimitService);
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("alice", null, "USER"));
        when(rateLimitService.tryAcquire(anyString(), anyInt(), any())).thenReturn(false);

        assertThatThrownBy(() -> controller.createEntity(
                new ReviewsUser(), "reviews", new ExtendedModelMap()))
                .isInstanceOf(RateLimitException.class);
    }
}
