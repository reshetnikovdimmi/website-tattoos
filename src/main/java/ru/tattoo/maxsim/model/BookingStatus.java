package ru.tattoo.maxsim.model;

import lombok.Getter;

@Getter
public enum BookingStatus {
    PENDING("Новая"),
    CONFIRMED("Подтверждена"),
    CANCELLED("Отменена"),
    COMPLETED("Выполнена");

    private final String label;

    BookingStatus(String label) {
        this.label = label;
    }
}
