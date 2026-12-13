package ru.tattoo.maxsim.exceptions;

import org.springframework.http.HttpStatus;

/**
 * Слишком много запросов от одного пользователя/IP за короткое время.
 */
public class RateLimitException extends ApplicationException {

    public RateLimitException(String message) {
        super(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED", message);
    }
}
