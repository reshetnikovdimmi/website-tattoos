package ru.tattoo.maxsim.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * HTML and API responses must never be cached by a browser or CDN because they
 * contain session-specific and frequently changing data. Versioned static assets
 * stay cacheable and are handled by the resource handlers.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CacheHeadersFilter extends OncePerRequestFilter {

    private static final String[] STATIC_PREFIXES = {
            "/static/", "/css/", "/js/", "/img/", "/images/", "/fonts/"
    };

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if (!isStatic(request.getRequestURI())) {
            response.setHeader("Cache-Control", "no-store");
            response.setHeader("Pragma", "no-cache");
            response.setDateHeader("Expires", 0);
        }
        filterChain.doFilter(request, response);
    }

    private boolean isStatic(String uri) {
        if (uri == null) {
            return false;
        }
        for (String prefix : STATIC_PREFIXES) {
            if (uri.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }
}
