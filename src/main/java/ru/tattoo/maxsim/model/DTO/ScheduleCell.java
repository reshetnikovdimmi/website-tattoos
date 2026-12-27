package ru.tattoo.maxsim.model.DTO;

import ru.tattoo.maxsim.model.BookingStatus;

import java.time.LocalDate;
import java.time.LocalTime;

public record ScheduleCell(LocalDate date, LocalTime start, LocalTime end, String status,
                           Long bookingId, String bookingStatus, String clientLogin,
                           String clientName, String serviceTitle, String clientPhone,
                           String clientEmail, String comment, String adminComment,
                           Integer serviceDuration, int rowSpan) {

    public ScheduleCell(LocalDate date, LocalTime start, LocalTime end, String status) {
        this(date, start, end, status, null, null, null, null, null, null, null, null, null, null, 1);
    }

    public String getBookingStatusLabel() {
        return bookingStatus == null ? null : BookingStatus.valueOf(bookingStatus).getLabel();
    }
}
