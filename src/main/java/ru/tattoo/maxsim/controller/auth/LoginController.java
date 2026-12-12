package ru.tattoo.maxsim.controller.auth;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import ru.tattoo.maxsim.config.AuthenticationRedirectAttributes;
import ru.tattoo.maxsim.model.User;

@Controller
public class LoginController {
    @GetMapping("/login")
    public String login(Model model, HttpServletRequest request) {
        String referer = request.getHeader("Referer");
        if (referer != null && !referer.isBlank()) {
            request.getSession().setAttribute(
                    AuthenticationRedirectAttributes.LOGIN_RETURN_URL, referer);
        }

        model.addAttribute("user", new User());
        return "login";
    }
}
