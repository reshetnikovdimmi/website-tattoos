package ru.tattoo.maxsim.exceptions;

import org.springframework.http.HttpStatus;

import java.io.IOException;

public class FileDeletionException extends ApplicationException {
    public FileDeletionException(String message) {
        super(HttpStatus.INTERNAL_SERVER_ERROR, "FILE_DELETE_FAILED", message);
    }

    public FileDeletionException(String message, IOException cause) {
        super(HttpStatus.INTERNAL_SERVER_ERROR, "FILE_DELETE_FAILED", message, cause);
    }
}
