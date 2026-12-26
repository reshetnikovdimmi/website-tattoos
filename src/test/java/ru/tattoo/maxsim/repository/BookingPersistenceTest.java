package ru.tattoo.maxsim.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import ru.tattoo.maxsim.model.Booking;
import ru.tattoo.maxsim.model.BookingServiceItem;
import ru.tattoo.maxsim.model.BookingStatus;
import ru.tattoo.maxsim.model.User;
import ru.tattoo.maxsim.model.WorkSchedule;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class BookingPersistenceTest {

    @Autowired
    private BookingServiceItemRepository services;

    @Autowired
    private WorkScheduleRepository schedules;

    @Autowired
    private BookingRepository bookings;

    @Autowired
    private UserRepository users;

    @Test
    void savesBookingAndDetectsOverlap() {
        BookingServiceItem item = services.saveAndFlush(
                new BookingServiceItem(null, "Сеанс", "Описание", 180, 5000, true, 0));
        WorkSchedule schedule = schedules.saveAndFlush(
                new WorkSchedule(null, 1, LocalTime.of(10, 0), LocalTime.of(20, 0), true));
        User user = users.save(new User(null, "booking-user", "secret", "USER", "book@test.ru",
                null, null, null, null, null));
        Booking booking = bookings.saveAndFlush(new Booking(null, item, user, "Иван", "+79000000000",
                "book@test.ru", LocalDateTime.of(2026, 12, 28, 10, 0),
                LocalDateTime.of(2026, 12, 28, 13, 0), BookingStatus.PENDING, null, null, null, null));

        assertThat(bookings.existsByStartAtLessThanAndEndAtGreaterThanAndStatusIn(
                LocalDateTime.of(2026, 12, 28, 12, 0), LocalDateTime.of(2026, 12, 28, 9, 0),
                List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED))).isTrue();
        assertThat(schedules.findByDayOfWeek(1)).isPresent();
        assertThat(schedule.getId()).isNotNull();
        assertThat(booking.getId()).isNotNull();
    }
}
