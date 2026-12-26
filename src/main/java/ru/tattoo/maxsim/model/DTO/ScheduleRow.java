package ru.tattoo.maxsim.model.DTO;

import java.time.LocalTime;
import java.util.List;

public record ScheduleRow(LocalTime time, List<ScheduleCell> cells) {
}
