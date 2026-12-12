package ru.tattoo.maxsim.config;

/**
 * Session keys used to return an authenticated user to the page that opened the login form.
 */
public final class AuthenticationRedirectAttributes {

    public static final String LOGIN_RETURN_URL = "LOGIN_RETURN_URL";

    private AuthenticationRedirectAttributes() {
    }
}
