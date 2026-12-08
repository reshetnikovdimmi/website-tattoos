package ru.tattoo.maxsim.controller.client;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.ui.ExtendedModelMap;
import ru.tattoo.maxsim.model.ReviewsUser;
import ru.tattoo.maxsim.model.DTO.UserDTO;
import ru.tattoo.maxsim.model.Images;
import ru.tattoo.maxsim.model.ReviewsUser;
import ru.tattoo.maxsim.service.interf.ImagesCommandService;
import ru.tattoo.maxsim.service.interf.ImagesQueryService;
import ru.tattoo.maxsim.service.interf.ReviewService;
import ru.tattoo.maxsim.service.interf.UserService;

import java.security.Principal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LkDeleteControllerTest {

    private final LkController controller = new LkController();
    private final ImagesQueryService imagesQueryService = mock(ImagesQueryService.class);
    private final ImagesCommandService imagesCommandService = mock(ImagesCommandService.class);
    private final ReviewService reviewService = mock(ReviewService.class);
    private final UserService userService = mock(UserService.class);
    private final Principal principal = () -> "alice";

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(controller, "imagesService", imagesQueryService);
        ReflectionTestUtils.setField(controller, "imagesCommandService", imagesCommandService);
        ReflectionTestUtils.setField(controller, "reviewService", reviewService);
        ReflectionTestUtils.setField(controller, "userService", userService);
        when(userService.findByLogin("alice")).thenReturn(new UserDTO());
    }

    @Test
    void ownerCanDeleteOwnTattoo() throws Exception {
        Images tattoo = new Images();
        tattoo.setId(7L);
        tattoo.setUserName("alice");
        when(imagesCommandService.findById(7L)).thenReturn(tattoo);

        String view = controller.deleteUserTattoo(7L, new ExtendedModelMap(), principal);

        verify(imagesCommandService).deleteById(7L);
        assertThat(view).isEqualTo("fragment-lk::first-fragment");
    }

    @Test
    void otherUserCannotDeleteTattoo() throws Exception {
        Images tattoo = new Images();
        tattoo.setId(7L);
        tattoo.setUserName("bob");
        when(imagesCommandService.findById(7L)).thenReturn(tattoo);

        assertThatThrownBy(() -> controller.deleteUserTattoo(7L, new ExtendedModelMap(), principal))
                .isInstanceOf(AccessDeniedException.class);

        verify(imagesCommandService, never()).deleteById(7L);
    }

    @Test
    void ownerCanDeleteOwnReview() throws Exception {
        ReviewsUser review = new ReviewsUser();
        review.setId(9L);
        review.setUserName("alice");
        when(reviewService.findById(9L)).thenReturn(review);

        ExtendedModelMap model = new ExtendedModelMap();
        String view = controller.deleteUserReview(9L, model, principal);

        verify(reviewService).deleteById(9L);
        assertThat(view).isEqualTo("fragment-lk::review-fragment");
        assertThat(model.get("reviewsEntity")).isInstanceOf(ReviewsUser.class);
    }

    @Test
    void otherUserCannotDeleteReview() throws Exception {
        ReviewsUser review = new ReviewsUser();
        review.setId(9L);
        review.setUserName("bob");
        when(reviewService.findById(9L)).thenReturn(review);

        assertThatThrownBy(() -> controller.deleteUserReview(9L, new ExtendedModelMap(), principal))
                .isInstanceOf(AccessDeniedException.class);

        verify(reviewService, never()).deleteById(9L);
    }
}
