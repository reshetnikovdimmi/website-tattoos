package ru.tattoo.maxsim.controller.client;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.validation.BeanPropertyBindingResult;
import ru.tattoo.maxsim.model.DTO.UserDTO;
import ru.tattoo.maxsim.model.Images;
import ru.tattoo.maxsim.model.ReviewsUser;
import ru.tattoo.maxsim.service.ImageVariantService;
import ru.tattoo.maxsim.service.LkModelService;
import ru.tattoo.maxsim.service.interf.ImagesCommandService;
import ru.tattoo.maxsim.service.interf.ImagesQueryService;
import ru.tattoo.maxsim.service.interf.ReviewService;
import ru.tattoo.maxsim.service.interf.UserService;
import ru.tattoo.maxsim.storage.ImageStorage;

import java.security.Principal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LkReviewUploadTest {

    private final ImageStorage imageStorage = mock(ImageStorage.class);
    private final ReviewService reviewService = mock(ReviewService.class);
    private final ImagesCommandService imagesCommandService = mock(ImagesCommandService.class);
    private final ImagesQueryService imagesQueryService = mock(ImagesQueryService.class);
    private final UserService userService = mock(UserService.class);
    private final Principal principal = () -> "alice";
    private final LkModelService modelService = new LkModelService(userService, imagesQueryService);
    private final LkTattooController tattooController = new LkTattooController(modelService, imagesCommandService);
    private final LkReviewController reviewController =
            new LkReviewController(modelService, reviewService, imagesQueryService, imageStorage,
                    mock(ImageVariantService.class));

    @BeforeEach
    void setUp() {
        when(userService.findByLogin("alice")).thenReturn(new UserDTO());
    }

    @Test
    void tattooPhotoLargerThanTenMegabytesIsRejected() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "big.jpg", "image/jpeg",
                new byte[10 * 1024 * 1024 + 1]);
        ExtendedModelMap model = new ExtendedModelMap();

        String view = tattooController.uploadUserTattoo(file, new Images(), "first-fragment", model, principal);

        assertThat(view).isEqualTo("fragments/modals/message :: message-body");
        assertThat(model.get("error")).asString().contains("10MB");
        verify(imagesCommandService, never()).saveImg(any(), any());
    }

    @Test
    void reviewPhotoIsStoredWithoutCreatingGalleryImage() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "photo.jpg", "image/jpeg", new byte[]{1, 2, 3});
        ReviewsUser review = new ReviewsUser();
        review.setComment("Отзыв с фото");
        when(imageStorage.generateUniqueFileName("photo.jpg")).thenReturn("stored-photo.jpg");
        when(imageStorage.saveImage(any(), eq("stored-photo.jpg"))).thenReturn("stored-photo.jpg");

        ExtendedModelMap model = new ExtendedModelMap();
        String view = reviewController.saveUserReview(file, review,
                new BeanPropertyBindingResult(review, "reviewsEntity"),
                "review-fragment", model, principal);

        assertThat(view).isEqualTo("fragment-lk::review-fragment");
        assertThat(model.get("reviewsEntity")).isInstanceOf(ReviewsUser.class);
        assertThat(((ReviewsUser) model.get("reviewsEntity")).getComment()).isNull();
        assertThat(review.getImageName()).isEqualTo("stored-photo.jpg");
        verify(imageStorage).saveImage(file, "stored-photo.jpg");
        verify(reviewService).create(review);
        verify(imagesCommandService, never()).saveImg(any(), any());
    }

    @Test
    void uploadedReviewPhotoIsRemovedWhenReviewSaveFails() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "photo.jpg", "image/jpeg", new byte[]{1});
        ReviewsUser review = new ReviewsUser();
        review.setComment("Ошибка");
        when(imageStorage.generateUniqueFileName("photo.jpg")).thenReturn("stored-photo.jpg");
        when(imageStorage.saveImage(any(), eq("stored-photo.jpg"))).thenReturn("stored-photo.jpg");
        org.mockito.Mockito.doThrow(new IllegalStateException("db down"))
                .when(reviewService).create(review);

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> reviewController.saveUserReview(file, review,
                        new BeanPropertyBindingResult(review, "reviewsEntity"),
                        "review-fragment", new ExtendedModelMap(), principal))
                .isInstanceOf(IllegalStateException.class);

        verify(imageStorage).deleteImage("stored-photo.jpg");
    }

    @Test
    void reviewPhotoLargerThanFiveMegabytesIsRejected() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "big.jpg", "image/jpeg",
                new byte[5 * 1024 * 1024 + 1]);
        ReviewsUser review = new ReviewsUser();
        review.setComment("Большой файл");

        ExtendedModelMap model = new ExtendedModelMap();
        model.addAttribute("reviewsEntity", review);
        String view = reviewController.saveUserReview(file, review,
                new BeanPropertyBindingResult(review, "reviewsEntity"),
                "review-fragment", model, principal);

        assertThat(view).isEqualTo("fragment-lk::review-fragment");
        assertThat(model.get("reviewsEntity")).isSameAs(review);
        verify(reviewService, never()).create(any());
        verify(imageStorage, never()).saveImage(any(), any());
    }
}
