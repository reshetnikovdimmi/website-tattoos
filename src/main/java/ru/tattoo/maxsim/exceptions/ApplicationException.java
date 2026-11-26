package ru.tattoo.maxsim.exceptions;

import org.springframework.http.HttpStatus;

import java.util.Map;

/**
 * Базовое исключение приложения: HTTP-статус, машинный код и безопасное сообщение.
 */
public abstract class ApplicationException extends RuntimeException {

    private final HttpStatus status;
    private final String code;
    private final Map<String, String> details;

    protected ApplicationException(HttpStatus status, String code, String message) {
        this(status, code, message, Map.of(), null);
    }

    protected ApplicationException(HttpStatus status, String code, String message, Throwable cause) {
        this(status, code, message, Map.of(), cause);
    }

    protected ApplicationException(HttpStatus status, String code, String message,
                                   Map<String, String> details, Throwable cause) {
        super(message, cause);
        this.status = status;
        this.code = code;
        this.details = details == null ? Map.of() : Map.copyOf(details);
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }

    public Map<String, String> getDetails() {
        return details;
    }
}
