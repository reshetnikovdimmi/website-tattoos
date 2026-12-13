package ru.tattoo.maxsim.service.impl;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import ru.tattoo.maxsim.model.ReviewsUser;
import ru.tattoo.maxsim.model.User;
import ru.tattoo.maxsim.repository.ReviewsUserRepository;
import ru.tattoo.maxsim.repository.UserRepository;
import ru.tattoo.maxsim.service.interf.ImagesQueryService;
import ru.tattoo.maxsim.storage.ImageStorage;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewServiceImplTest {

    @Mock
    private ReviewsUserRepository reviewsUserRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ImageStorage imageStorage;

    @Mock
    private ImagesQueryService imagesQueryService;

    private ReviewServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ReviewServiceImpl();
        ReflectionTestUtils.setField(service, "reviewsUserRepository", reviewsUserRepository);
        ReflectionTestUtils.setField(service, "userRepository", userRepository);
        ReflectionTestUtils.setField(service, "imageStorage", imageStorage);
        ReflectionTestUtils.setField(service, "imagesQueryService", imagesQueryService);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createSetsTheCurrentUserAndDate() {
        User user = new User();
        user.setId(3L);
        user.setLogin("alice");
        when(userRepository.findByLogin("alice")).thenReturn(Optional.of(user));
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("alice", null, "USER"));

        ReviewsUser review = new ReviewsUser();
        service.create(review);

        assertThat(review.getUser()).isSameAs(user);
        assertThat(review.getUserName()).isEqualTo("alice");
        assertThat(review.getDate()).isNotNull();
        verify(reviewsUserRepository).save(review);
    }

    @Test
    void deleteByIdRemovesUploadedReviewPhoto() throws Exception {
        ReviewsUser review = new ReviewsUser();
        review.setId(9L);
        review.setImageName("review-photo.jpg");
        when(reviewsUserRepository.findById(9L)).thenReturn(Optional.of(review));
        when(imagesQueryService.existsByImageName("review-photo.jpg")).thenReturn(false);

        service.deleteById(9L);

        verify(reviewsUserRepository).deleteById(9L);
        verify(imageStorage).deleteImage("review-photo.jpg");
    }

    @Test
    void deleteByIdKeepsGalleryImage() throws Exception {
        ReviewsUser review = new ReviewsUser();
        review.setId(10L);
        review.setImageName("gallery.jpg");
        when(reviewsUserRepository.findById(10L)).thenReturn(Optional.of(review));
        when(imagesQueryService.existsByImageName("gallery.jpg")).thenReturn(true);

        service.deleteById(10L);

        verify(reviewsUserRepository).deleteById(10L);
        org.mockito.Mockito.verify(imageStorage, org.mockito.Mockito.never()).deleteImage("gallery.jpg");
    }

    @Test
    void createRejectsAnUnauthenticatedRequest() {
        ReviewsUser review = new ReviewsUser();

        assertThatThrownBy(() -> service.create(review))
                .isInstanceOf(IllegalStateException.class);
    }
}
