package ru.tattoo.maxsim.exceptions;

import org.springframework.http.HttpStatus;

import java.util.Map;

public class ValidationException extends ApplicationException {

    public ValidationException(String message) {
        super(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", message);
    }

    public ValidationException(String message, Map<String, String> errors) {
        super(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", message, errors, null);
    }

    public Map<String, String> getErrors() {
        return getDetails();
    }

    public static ValidationException emptyField(String fieldName) {
        return new ValidationException("Поле '" + fieldName + "' не может быть пустым");
    }
}
