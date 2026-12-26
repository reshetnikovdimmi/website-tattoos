package ru.tattoo.maxsim.service.interf;

import ru.tattoo.maxsim.model.DTO.BookingSlot;
import ru.tattoo.maxsim.model.DTO.ScheduleRow;
import ru.tattoo.maxsim.model.WorkSchedule;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface BookingScheduleService {
    List<BookingSlot> availableSlots(LocalDate date, long serviceItemId);

    List<WorkSchedule> allSchedules();

    WorkSchedule saveSchedule(int dayOfWeek, LocalTime startTime, LocalTime endTime, boolean active);

    List<ScheduleRow> weekTimetable(LocalDate weekStart);
}
