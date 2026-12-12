package ru.tattoo.maxsim.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.savedrequest.RequestCache;
import org.springframework.security.web.savedrequest.SavedRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CustomAuthenticationSuccessHandlerTest {

    private final RequestCache requestCache = mock(RequestCache.class);
    private final CustomAuthenticationSuccessHandler handler = new CustomAuthenticationSuccessHandler(requestCache);
    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/login");
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    @BeforeEach
    void setUp() {
        request.setScheme("http");
        request.setServerName("localhost");
        request.setServerPort(8081);
        request.setContextPath("");
    }

    @Test
    void userGoesHome() {
        assertThat(handler.determineTargetUrl(auth("USER"), request, response)).isEqualTo("/");
    }

    @Test
    void adminGoesToAdmin() {
        assertThat(handler.determineTargetUrl(auth("ADMIN"), request, response)).isEqualTo("/admin");
    }

    @Test
    void adminWinsWhenBothRolesArePresent() {
        Authentication authentication = new TestingAuthenticationToken("admin", null,
                List.of(new SimpleGrantedAuthority("USER"), new SimpleGrantedAuthority("ADMIN")));

        assertThat(handler.determineTargetUrl(authentication, request, response)).isEqualTo("/admin");
    }

    @Test
    void sameOriginSavedRequestIsUsedAndRemoved() {
        SavedRequest saved = mock(SavedRequest.class);
        when(saved.getRedirectUrl()).thenReturn("http://localhost:8081/lk");
        when(requestCache.getRequest(request, response)).thenReturn(saved);

        assertThat(handler.determineTargetUrl(auth("USER"), request, response)).isEqualTo("http://localhost:8081/lk");
        verify(requestCache).removeRequest(request, response);
    }

    @Test
    void userReturnsToThePageThatOpenedLogin() {
        request.getSession().setAttribute(AuthenticationRedirectAttributes.LOGIN_RETURN_URL, "/contact");

        assertThat(handler.determineTargetUrl(auth("USER"), request, response)).isEqualTo("/contact");
        assertThat(request.getSession().getAttribute(AuthenticationRedirectAttributes.LOGIN_RETURN_URL)).isNull();
    }

    @Test
    void externalLoginCallerPageIsRejected() {
        request.getSession().setAttribute(AuthenticationRedirectAttributes.LOGIN_RETURN_URL,
                "https://evil.example/phish");

        assertThat(handler.determineTargetUrl(auth("USER"), request, response)).isEqualTo("/");
        assertThat(request.getSession().getAttribute(AuthenticationRedirectAttributes.LOGIN_RETURN_URL)).isNull();
    }

    @Test
    void savedRequestStillWinsOverTheLoginCallerPage() {
        SavedRequest saved = mock(SavedRequest.class);
        when(saved.getRedirectUrl()).thenReturn("http://localhost:8081/lk");
        when(requestCache.getRequest(request, response)).thenReturn(saved);
        request.getSession().setAttribute(AuthenticationRedirectAttributes.LOGIN_RETURN_URL, "/contact");

        assertThat(handler.determineTargetUrl(auth("USER"), request, response))
                .isEqualTo("http://localhost:8081/lk");
    }

    @Test
    void externalSavedRequestIsRejected() {
        SavedRequest saved = mock(SavedRequest.class);
        when(saved.getRedirectUrl()).thenReturn("https://evil.example/steal");
        when(requestCache.getRequest(request, response)).thenReturn(saved);

        assertThat(handler.determineTargetUrl(auth("USER"), request, response)).isEqualTo("/");
        verify(requestCache, never()).removeRequest(request, response);
    }

    @Test
    void protocolRelativeSavedRequestIsRejected() {
        SavedRequest saved = mock(SavedRequest.class);
        when(saved.getRedirectUrl()).thenReturn("//evil.example/steal");
        when(requestCache.getRequest(request, response)).thenReturn(saved);

        assertThat(handler.determineTargetUrl(auth("ADMIN"), request, response)).isEqualTo("/admin");
    }

    private Authentication auth(String... roles) {
        return new TestingAuthenticationToken("user", null,
                java.util.Arrays.stream(roles).map(SimpleGrantedAuthority::new).toList());
    }
}
