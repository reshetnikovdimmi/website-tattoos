package ru.tattoo.maxsim.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.DefaultRedirectStrategy;
import org.springframework.security.web.RedirectStrategy;
import org.springframework.security.web.WebAttributes;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.savedrequest.RequestCache;
import org.springframework.security.web.savedrequest.SavedRequest;
import ru.tattoo.maxsim.model.UserRole;
import ru.tattoo.maxsim.service.RateLimitService;

import java.io.IOException;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.stream.Collectors;

public class CustomAuthenticationSuccessHandler implements AuthenticationSuccessHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger(CustomAuthenticationSuccessHandler.class);

    private final RedirectStrategy redirectStrategy = new DefaultRedirectStrategy();
    private final RequestCache requestCache;
    private final RateLimitService rateLimitService;

    public CustomAuthenticationSuccessHandler(RequestCache requestCache, RateLimitService rateLimitService) {
        this.requestCache = requestCache;
        this.rateLimitService = rateLimitService;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        try {
            handle(request, response, authentication);
        } finally {
            clearAuthenticationAttributes(request);
        }
    }

    protected void handle(HttpServletRequest request, HttpServletResponse response,
                          Authentication authentication) throws IOException {
        String targetUrl = determineTargetUrl(authentication, request, response);

        if (response.isCommitted()) {
            LOGGER.warn("Response has already been committed. Unable to redirect to {}", targetUrl);
            return;
        }

        rateLimitService.reset(LoginRateLimitFilter.key(request.getRemoteAddr(), authentication.getName()));
        LOGGER.info("Authentication success: user={}, target={}", authentication.getName(), targetUrl);
        redirectStrategy.sendRedirect(request, response, targetUrl);
    }

    protected String determineTargetUrl(Authentication authentication, HttpServletRequest request,
                                        HttpServletResponse response) {
        Set<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
        boolean admin = roles.contains(UserRole.ADMIN.name());

        SavedRequest savedRequest = requestCache.getRequest(request, response);
        if (savedRequest != null) {
            String redirectUrl = savedRequest.getRedirectUrl();
            if (isSafeRedirect(redirectUrl, request)
                    && !isLoginPage(redirectUrl)
                    && (admin || !isAdminPath(redirectUrl, request))) {
                requestCache.removeRequest(request, response);
                return redirectUrl;
            }
            requestCache.removeRequest(request, response);
            LOGGER.warn("Rejected saved redirect URL: {}", redirectUrl);
        }

        if (admin) {
            return "/admin";
        }
        if (roles.contains(UserRole.USER.name())) {
            return "/lk";
        }
        return "/lk";
    }

    private boolean isAdminPath(String target, HttpServletRequest request) {
        try {
            String path = URI.create(target).getPath();
            String adminPath = request.getContextPath() + "/admin";
            return path != null && (path.equals(adminPath) || path.startsWith(adminPath + "/"));
        } catch (IllegalArgumentException ex) {
            return true;
        }
    }

    private boolean isLoginPage(String target) {
        if (target == null) {
            return false;
        }
        try {
            String path = URI.create(target).getPath();
            return path != null && (path.equals("/login")
                    || path.endsWith("/login")
                    || path.endsWith("/login/"));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    /**
     * Only allow redirects back to this application. The saved request is normally generated
     * by Spring, but validating it protects against Host-header manipulation and stale values.
     */
    protected boolean isSafeRedirect(String target, HttpServletRequest request) {
        if (target == null || target.isBlank() || target.startsWith("//")
                || target.contains("\\") || hasControlCharacter(target)) {
            return false;
        }

        try {
            URI uri = URI.create(target);
            if (uri.isAbsolute()) {
                if (!request.getScheme().equalsIgnoreCase(uri.getScheme())) {
                    return false;
                }
                if (!request.getServerName().equalsIgnoreCase(uri.getHost())) {
                    return false;
                }
                int targetPort = uri.getPort() == -1 ? defaultPort(uri.getScheme()) : uri.getPort();
                if (targetPort != request.getServerPort()) {
                    return false;
                }
            } else if (!target.startsWith("/")) {
                return false;
            }

            String path = uri.getPath();
            if (path == null || path.startsWith("//") || path.contains("\\")) {
                return false;
            }

            String decodedPath = URLDecoder.decode(path, StandardCharsets.UTF_8);
            if (decodedPath.startsWith("//") || decodedPath.contains("\\")) {
                return false;
            }

            String contextPath = request.getContextPath();
            if (contextPath.isEmpty()) {
                return path.startsWith("/");
            }
            return path.equals(contextPath) || path.startsWith(contextPath + "/");
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private boolean hasControlCharacter(String value) {
        return value.chars().anyMatch(Character::isISOControl);
    }

    private int defaultPort(String scheme) {
        return "https".equalsIgnoreCase(scheme) ? 443 : 80;
    }

    protected void clearAuthenticationAttributes(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.removeAttribute(WebAttributes.AUTHENTICATION_EXCEPTION);
        }
    }
}
