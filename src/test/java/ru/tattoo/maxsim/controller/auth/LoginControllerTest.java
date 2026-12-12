package ru.tattoo.maxsim.controller.auth;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.ui.ExtendedModelMap;
import ru.tattoo.maxsim.config.AuthenticationRedirectAttributes;

import static org.assertj.core.api.Assertions.assertThat;

class LoginControllerTest {

    private final LoginController controller = new LoginController();

    @Test
    void remembersThePageThatOpenedLogin() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/login");
        request.addHeader("Referer", "http://localhost:8081/contact");

        String view = controller.login(new ExtendedModelMap(), request);

        assertThat(view).isEqualTo("login");
        assertThat(request.getSession().getAttribute(AuthenticationRedirectAttributes.LOGIN_RETURN_URL))
                .isEqualTo("http://localhost:8081/contact");
    }
}
