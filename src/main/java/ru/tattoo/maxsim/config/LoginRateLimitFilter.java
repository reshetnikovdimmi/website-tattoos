package ru.tattoo.maxsim.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import ru.tattoo.maxsim.service.RateLimitService;

import java.io.IOException;
import java.time.Duration;

/**
 * Blocks repeated login POSTs before Spring Security checks the password.
 */
@Component
public class LoginRateLimitFilter extends OncePerRequestFilter {

    private static final int MAX_ATTEMPTS = 5;
    private static final Duration WINDOW = Duration.ofMinutes(10);

    private final RateLimitService rateLimitService;

    public LoginRateLimitFilter(RateLimitService rateLimitService) {
        this.rateLimitService = rateLimitService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !"POST".equalsIgnoreCase(request.getMethod())
                || request.getRequestURI() == null
                || !request.getRequestURI().endsWith("/login");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String username = request.getParameter("username");
        String key = key(request.getRemoteAddr(), username);

        if (!rateLimitService.tryAcquire(key, MAX_ATTEMPTS, WINDOW)) {
            response.sendRedirect(request.getContextPath() + "/login?blocked");
            return;
        }

        filterChain.doFilter(request, response);
    }

    static String key(String remoteAddress, String username) {
        return "login:" + (remoteAddress == null || remoteAddress.isBlank() ? "unknown" : remoteAddress)
                + "|" + (username == null ? "" : username.trim().toLowerCase());
    }
}
