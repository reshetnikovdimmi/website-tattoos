package ru.tattoo.maxsim.exceptions;

import org.springframework.http.HttpStatus;

public class BookingConflictException extends ApplicationException {
    public BookingConflictException(String message) {
        super(HttpStatus.CONFLICT, "BOOKING_CONFLICT", message);
    }
}
