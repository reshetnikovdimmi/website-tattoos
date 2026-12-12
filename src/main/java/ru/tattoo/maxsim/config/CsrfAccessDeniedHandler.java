package ru.tattoo.maxsim.config;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.CsrfException;

import java.io.IOException;

/**
 * Converts an expired login-form CSRF token into a normal login retry instead of a bare 403 page.
 */
public class CsrfAccessDeniedHandler implements AccessDeniedHandler {

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException, ServletException {
        boolean csrfFailure = accessDeniedException instanceof CsrfException;
        boolean loginPost = request.getRequestURI() != null
                && request.getRequestURI().endsWith("/login");

        if (csrfFailure && loginPost) {
            response.sendRedirect(request.getContextPath() + "/login?expired");
            return;
        }

        response.sendError(HttpServletResponse.SC_FORBIDDEN);
    }
}
