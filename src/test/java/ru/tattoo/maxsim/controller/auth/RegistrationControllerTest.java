package ru.tattoo.maxsim.controller.auth;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.validation.BeanPropertyBindingResult;
import ru.tattoo.maxsim.model.DTO.RegistrationForm;
import ru.tattoo.maxsim.service.RateLimitService;
import ru.tattoo.maxsim.service.interf.UserService;
import ru.tattoo.maxsim.validator.UserValidator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RegistrationControllerTest {

    private final UserService userService = mock(UserService.class);
    private final UserValidator userValidator = mock(UserValidator.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final RateLimitService rateLimitService = mock(RateLimitService.class);
    private final RegistrationController controller = new RegistrationController(
            userService, userValidator, passwordEncoder, rateLimitService);

    @Test
    void rejectsRegistrationAfterTooManyAttempts() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/process-registration");
        request.setRemoteAddr("127.0.0.1");
        ExtendedModelMap model = new ExtendedModelMap();
        RegistrationForm form = new RegistrationForm();
        BeanPropertyBindingResult errors = new BeanPropertyBindingResult(form, "registrationForm");
        when(rateLimitService.tryAcquire(anyString(), anyInt(), any())).thenReturn(false);

        String view = controller.processRegistration(form, model, errors, request);

        assertThat(view).isEqualTo("registration");
        assertThat(model.get("rateLimitError")).isNotNull();
        verify(userService, never()).create(any());
    }
}
