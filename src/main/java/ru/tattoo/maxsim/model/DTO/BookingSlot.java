package ru.tattoo.maxsim.model.DTO;

import java.time.LocalDateTime;

public record BookingSlot(LocalDateTime start, LocalDateTime end) {
}
