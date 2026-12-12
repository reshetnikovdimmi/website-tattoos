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

    private ReviewServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ReviewServiceImpl();
        ReflectionTestUtils.setField(service, "reviewsUserRepository", reviewsUserRepository);
        ReflectionTestUtils.setField(service, "userRepository", userRepository);
        ReflectionTestUtils.setField(service, "imageStorage", imageStorage);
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
    void createRejectsAnUnauthenticatedRequest() {
        ReviewsUser review = new ReviewsUser();

        assertThatThrownBy(() -> service.create(review))
                .isInstanceOf(IllegalStateException.class);
    }
}
