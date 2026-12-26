package ru.tattoo.maxsim.model.DTO;

import java.time.LocalDate;
import java.time.LocalTime;

public record ScheduleCell(LocalDate date, LocalTime start, LocalTime end, String status) {
}
