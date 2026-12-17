package ru.tattoo.maxsim.controller.client;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.ExtendedModelMap;
import ru.tattoo.maxsim.model.DTO.UserDTO;
import ru.tattoo.maxsim.model.Images;
import ru.tattoo.maxsim.model.ReviewsUser;
import ru.tattoo.maxsim.model.User;
import ru.tattoo.maxsim.service.ImageVariantService;
import ru.tattoo.maxsim.service.LkModelService;
import ru.tattoo.maxsim.service.interf.ImagesCommandService;
import ru.tattoo.maxsim.service.interf.ImagesQueryService;
import ru.tattoo.maxsim.service.interf.ReviewService;
import ru.tattoo.maxsim.service.interf.UserService;
import ru.tattoo.maxsim.storage.ImageStorage;

import java.security.Principal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LkDeleteControllerTest {

    private final ImagesQueryService imagesQueryService = mock(ImagesQueryService.class);
    private final ImagesCommandService imagesCommandService = mock(ImagesCommandService.class);
    private final ReviewService reviewService = mock(ReviewService.class);
    private final UserService userService = mock(UserService.class);
    private final ImageStorage imageStorage = mock(ImageStorage.class);
    private final Principal principal = () -> "alice";
    private final LkTattooController tattooController;
    private final LkReviewController reviewController;

    LkDeleteControllerTest() {
        LkModelService modelService = new LkModelService(userService, imagesQueryService);
        tattooController = new LkTattooController(modelService, imagesCommandService);
        reviewController = new LkReviewController(modelService, reviewService, imagesQueryService, imageStorage,
                mock(ImageVariantService.class));
    }

    @BeforeEach
    void setUp() {
        when(userService.findByLogin("alice")).thenReturn(new UserDTO());
    }

    @Test
    void ownerCanDeleteOwnTattoo() throws Exception {
        Images tattoo = new Images();
        tattoo.setId(7L);
        tattoo.setUser(user("alice"));
        when(imagesCommandService.findById(7L)).thenReturn(tattoo);

        String view = tattooController.deleteUserTattoo(7L, new ExtendedModelMap(), principal);

        verify(imagesCommandService).deleteById(7L);
        assertThat(view).isEqualTo("fragment-lk::first-fragment");
    }

    @Test
    void otherUserCannotDeleteTattoo() throws Exception {
        Images tattoo = new Images();
        tattoo.setId(7L);
        tattoo.setUser(user("bob"));
        when(imagesCommandService.findById(7L)).thenReturn(tattoo);

        assertThatThrownBy(() -> tattooController.deleteUserTattoo(7L, new ExtendedModelMap(), principal))
                .isInstanceOf(AccessDeniedException.class);
        verify(imagesCommandService, never()).deleteById(7L);
    }

    @Test
    void ownerCanDeleteOwnReview() throws Exception {
        ReviewsUser review = new ReviewsUser();
        review.setId(9L);
        review.setUser(user("alice"));
        when(reviewService.findById(9L)).thenReturn(review);

        ExtendedModelMap model = new ExtendedModelMap();
        String view = reviewController.deleteUserReview(9L, model, principal);

        verify(reviewService).deleteById(9L);
        assertThat(view).isEqualTo("fragment-lk::review-fragment");
        assertThat(model.get("reviewsEntity")).isInstanceOf(ReviewsUser.class);
    }

    @Test
    void ownerDeletesReviewImageWhenItIsNotAGalleryImage() throws Exception {
        ReviewsUser review = new ReviewsUser();
        review.setId(10L);
        review.setUser(user("alice"));
        review.setImageName("uploaded-review.jpg");
        when(reviewService.findById(10L)).thenReturn(review);
        when(imagesQueryService.existsByImageName("uploaded-review.jpg")).thenReturn(false);

        reviewController.deleteUserReview(10L, new ExtendedModelMap(), principal);

        verify(imageStorage).deleteImage("uploaded-review.jpg");
    }

    @Test
    void ownerDoesNotDeleteReviewImageThatBelongsToTheGallery() throws Exception {
        ReviewsUser review = new ReviewsUser();
        review.setId(11L);
        review.setUser(user("alice"));
        review.setImageName("gallery.jpg");
        when(reviewService.findById(11L)).thenReturn(review);
        when(imagesQueryService.existsByImageName("gallery.jpg")).thenReturn(true);

        reviewController.deleteUserReview(11L, new ExtendedModelMap(), principal);

        verify(imageStorage, never()).deleteImage("gallery.jpg");
    }

    @Test
    void otherUserCannotDeleteReview() throws Exception {
        ReviewsUser review = new ReviewsUser();
        review.setId(9L);
        review.setUser(user("bob"));
        when(reviewService.findById(9L)).thenReturn(review);

        assertThatThrownBy(() -> reviewController.deleteUserReview(9L, new ExtendedModelMap(), principal))
                .isInstanceOf(AccessDeniedException.class);
        verify(reviewService, never()).deleteById(9L);
    }

    private User user(String login) {
        User user = new User();
        user.setLogin(login);
        return user;
    }
}
