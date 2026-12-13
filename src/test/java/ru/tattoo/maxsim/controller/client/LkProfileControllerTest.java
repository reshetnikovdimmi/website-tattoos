package ru.tattoo.maxsim.controller.client;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.validation.BeanPropertyBindingResult;
import ru.tattoo.maxsim.model.DTO.UserDTO;
import ru.tattoo.maxsim.model.ReviewsUser;
import ru.tattoo.maxsim.service.LkModelService;
import ru.tattoo.maxsim.service.interf.ImagesQueryService;
import ru.tattoo.maxsim.service.interf.UserService;

import java.security.Principal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LkProfileControllerTest {

    private final UserService userService = mock(UserService.class);
    private final ImagesQueryService imagesService = mock(ImagesQueryService.class);
    private final LkModelService modelService = new LkModelService(userService, imagesService);
    private final LkPageController pageController = new LkPageController(modelService);
    private final LkProfileController profileController = new LkProfileController(modelService, userService);
    private final Principal principal = () -> "alice";

    @BeforeEach
    void setUp() {
        when(userService.findByLogin("alice")).thenReturn(new UserDTO());
    }

    @Test
    void userInfoProvidesTheReviewFormBackingObject() {
        ExtendedModelMap model = new ExtendedModelMap();

        String view = pageController.loadUserInfoFragment(model, principal);

        assertThat(view).isEqualTo("fragment-lk::review-fragment");
        assertThat(model.get("reviewsEntity")).isInstanceOf(ReviewsUser.class);
    }

    @Test
    void validationErrorReturnsProfileEditingFragment() {
        UserDTO dto = new UserDTO();
        BeanPropertyBindingResult errors = new BeanPropertyBindingResult(dto, "UserDTO");
        errors.rejectValue("login", "NotBlank", "Логин не может быть пустым");

        String view = profileController.updateProfile(dto, errors, new ExtendedModelMap(), principal,
                "profile-card", null, null);

        assertThat(view).isEqualTo("fragment-lk::profile-editing");
    }
}
