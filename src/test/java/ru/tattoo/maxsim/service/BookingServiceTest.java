package ru.tattoo.maxsim.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import ru.tattoo.maxsim.exceptions.BookingConflictException;
import ru.tattoo.maxsim.exceptions.ValidationException;
import ru.tattoo.maxsim.model.*;
import ru.tattoo.maxsim.model.DTO.BookingSlot;
import ru.tattoo.maxsim.repository.*;
import ru.tattoo.maxsim.service.impl.BookingServiceImpl;
import ru.tattoo.maxsim.service.interf.BookingScheduleService;

import java.time.*;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class BookingServiceTest {
    private static final ZoneId ZONE = ZoneId.of("Asia/Omsk");
    private static final LocalDate DATE = LocalDate.of(2026, 12, 28);
    private static final LocalDateTime START = LocalDateTime.of(2026, 12, 28, 10, 0);
    private final BookingRepository bookings = mock(BookingRepository.class);
    private final BookingServiceItemRepository items = mock(BookingServiceItemRepository.class);
    private final WorkScheduleRepository schedules = mock(WorkScheduleRepository.class);
    private final BookingScheduleService scheduleService = mock(BookingScheduleService.class);
    private final UserRepository users = mock(UserRepository.class);
    private final BookingNotificationService notifications = mock(BookingNotificationService.class);
    private final BookingServiceItem item = new BookingServiceItem(1L, "Сеанс", "", 60, null, true, 0);
    private final WorkSchedule schedule = new WorkSchedule(1L, 1, LocalTime.of(10, 0), LocalTime.of(20, 0), true);
    private BookingServiceImpl service;
    private BookingForm form;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(LocalDateTime.of(2026, 12, 24, 10, 0).atZone(ZONE).toInstant(), ZONE);
        service = new BookingServiceImpl(bookings, items, schedules, scheduleService, users, notifications, clock, "Asia/Omsk");
        form = new BookingForm();
        form.setServiceItemId(1L);
        form.setDate(DATE);
        form.setStartTime(LocalTime.of(10, 0));
        form.setClientName("Иван");
        form.setClientPhone("+79000000000");
        form.setClientEmail("book@test.ru");
        when(items.findById(1L)).thenReturn(Optional.of(item));
        when(schedules.findForUpdate(1)).thenReturn(Optional.of(schedule));
        when(scheduleService.availableSlots(DATE, 1L)).thenReturn(List.of(new BookingSlot(START, START.plusMinutes(60))));
        when(bookings.existsByStartAtLessThanAndEndAtGreaterThanAndStatusIn(any(), any(), anyCollection())).thenReturn(false);
        when(bookings.save(any())).thenAnswer(i -> {
            Booking b = i.getArgument(0);
            b.setId(10L);
            return b;
        });
    }

    @Test
    void createsPendingBookingWithUserOrGuest() {
        User user = new User(5L, "client", "pw", "USER", "c@test.ru", null, null, null, null, null);
        when(users.findByLogin("client")).thenReturn(Optional.of(user));

        Booking created = service.create(form, "client");
        assertThat(created.getStatus()).isEqualTo(BookingStatus.PENDING);
        assertThat(created.getUser()).isSameAs(user);
        assertThat(created.getStartAt()).isEqualTo(START);
        assertThat(created.getEndAt()).isEqualTo(START.plusMinutes(60));
        verify(notifications).notifyNewBooking(created);

        form.setClientName("Гость");
        Booking guest = service.create(form, null);
        assertThat(guest.getUser()).isNull();
    }

    @Test
    void rejectsOverlappingSlotWithConflict() {
        when(bookings.existsByStartAtLessThanAndEndAtGreaterThanAndStatusIn(any(), any(), anyCollection())).thenReturn(true);
        assertThatThrownBy(() -> service.create(form, null)).isInstanceOf(BookingConflictException.class);
        verify(bookings, never()).save(any());
    }

    @Test
    void userCannotCancelSomeoneElsesBooking() {
        Booking booking = booking(7L, new User(5L, "owner", "pw", "USER", "o@test.ru", null, null, null, null, null), BookingStatus.PENDING);
        when(bookings.findById(7L)).thenReturn(Optional.of(booking));
        assertThatThrownBy(() -> service.cancelByUser(7L, "other")).isInstanceOf(AccessDeniedException.class);
        verify(bookings, never()).save(any());
    }

    @Test
    void cancelledBookingReleasesSlot() {
        Booking booking = booking(7L, null, BookingStatus.CONFIRMED);
        when(bookings.findById(7L)).thenReturn(Optional.of(booking));
        when(bookings.findAllByOrderByStartAtDesc()).thenReturn(List.of(booking));

        service.updateStatus(7L, BookingStatus.CANCELLED, "Клиент передумал" + " ");
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(booking.getAdminComment()).isEqualTo("Клиент передумал");
    }

    @Test
    void cannotCompletePendingBooking() {
        Booking booking = booking(7L, null, BookingStatus.PENDING);
        when(bookings.findById(7L)).thenReturn(Optional.of(booking));
        assertThatThrownBy(() -> service.updateStatus(7L, BookingStatus.COMPLETED, null))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void completedBookingCannotBeConfirmedAgain() {
        Booking booking = booking(7L, null, BookingStatus.COMPLETED);
        when(bookings.findById(7L)).thenReturn(Optional.of(booking));
        assertThatThrownBy(() -> service.updateStatus(7L, BookingStatus.CONFIRMED, null))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void notificationFailureDoesNotRollbackBooking() {
        doThrow(new RuntimeException("SMTP")).when(notifications).notifyNewBooking(any());
        Booking created = service.create(form, null);
        assertThat(created).isNotNull();
        verify(bookings).save(any());
    }

    private Booking booking(long id, User user, BookingStatus status) {
        return new Booking(id, item, user, "Иван", "+79000000000", "book@test.ru",
                START.plusDays(1), START.plusDays(1).plusHours(1), status, null, null, null, null);
    }
}
