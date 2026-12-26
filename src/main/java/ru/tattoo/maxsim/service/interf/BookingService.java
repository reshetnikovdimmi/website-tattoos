package ru.tattoo.maxsim.service.interf;

import ru.tattoo.maxsim.model.Booking;
import ru.tattoo.maxsim.model.BookingForm;
import ru.tattoo.maxsim.model.BookingStatus;

import java.util.List;

public interface BookingService {
    Booking create(BookingForm form, String loginOrNull);

    List<Booking> findByUser(String login);

    void cancelByUser(long bookingId, String login);

    List<Booking> findForAdmin(BookingStatus statusOrNull);

    Booking updateStatus(long bookingId, BookingStatus status, String adminComment);

    void delete(long bookingId);

    Booking updateDuration(long bookingId, int durationMinutes);
}
