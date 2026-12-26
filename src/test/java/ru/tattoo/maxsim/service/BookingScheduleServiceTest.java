package ru.tattoo.maxsim.service;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import ru.tattoo.maxsim.exceptions.ValidationException;
import ru.tattoo.maxsim.model.BookingServiceItem;
import ru.tattoo.maxsim.model.BookingStatus;
import ru.tattoo.maxsim.model.WorkSchedule;
import ru.tattoo.maxsim.repository.BookingRepository;
import ru.tattoo.maxsim.repository.BookingServiceItemRepository;
import ru.tattoo.maxsim.repository.WorkScheduleRepository;
import ru.tattoo.maxsim.model.DTO.BookingSlot;
import ru.tattoo.maxsim.service.impl.BookingScheduleServiceImpl;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookingScheduleServiceTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Omsk");
    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 28);

    private final WorkScheduleRepository schedules = mock(WorkScheduleRepository.class);
    private final BookingServiceItemRepository services = mock(BookingServiceItemRepository.class);
    private final BookingRepository bookings = mock(BookingRepository.class);
    private final BookingServiceItem item = new BookingServiceItem(1L, "Сеанс", "", 60, null, true, 0);

    private BookingScheduleServiceImpl serviceAt(LocalDateTime now) {
        Clock clock = Clock.fixed(now.atZone(ZONE).toInstant(), ZONE);
        return new BookingScheduleServiceImpl(schedules, services, bookings, clock, 30, 120, 60);
    }

    private void givenWorkday() {
        when(services.findById(1L)).thenReturn(Optional.of(item));
        when(schedules.findByDayOfWeek(1))
                .thenReturn(Optional.of(new WorkSchedule(1L, 1, LocalTime.of(10, 0), LocalTime.of(20, 0), true)));
        when(bookings.existsByStartAtLessThanAndEndAtGreaterThanAndStatusIn(any(), any(), anyCollection()))
                .thenReturn(false);
    }

    @Test
    void generatesThirtyMinuteSlotsInsideWorkingDay() {
        givenWorkday();
        List<BookingSlot> slots = serviceAt(LocalDateTime.of(2026, 12, 24, 8, 0)).availableSlots(MONDAY, 1L);

        assertThat(slots).hasSize(19);
        assertThat(slots.get(0).start()).isEqualTo(LocalDateTime.of(2026, 12, 28, 10, 0));
        assertThat(slots.get(0).end()).isEqualTo(LocalDateTime.of(2026, 12, 28, 11, 0));
        assertThat(slots.get(18).start()).isEqualTo(LocalDateTime.of(2026, 12, 28, 19, 0));
    }

    @Test
    void skipsSlotsStartingWithinTwoHoursLeadTime() {
        givenWorkday();
        List<BookingSlot> slots = serviceAt(LocalDateTime.of(2026, 12, 28, 10, 0)).availableSlots(MONDAY, 1L);

        assertThat(slots).isNotEmpty();
        assertThat(slots.get(0).start()).isEqualTo(LocalDateTime.of(2026, 12, 28, 12, 0));
    }

    @Test
    void skipsOverlappingActiveBookings() {
        givenWorkday();
        when(bookings.existsByStartAtLessThanAndEndAtGreaterThanAndStatusIn(any(), any(), anyCollection()))
                .thenReturn(true);

        assertThat(serviceAt(LocalDateTime.of(2026, 12, 24, 8, 0)).availableSlots(MONDAY, 1L)).isEmpty();
    }

    @Test
    void ignoresCancelledAndCompletedBookings() {
        givenWorkday();
        serviceAt(LocalDateTime.of(2026, 12, 24, 8, 0)).availableSlots(MONDAY, 1L);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Collection<BookingStatus>> statuses = ArgumentCaptor.forClass(Collection.class);
        verify(bookings, atLeastOnce()).existsByStartAtLessThanAndEndAtGreaterThanAndStatusIn(any(), any(), statuses.capture());
        assertThat(statuses.getAllValues()).isNotEmpty()
                .allSatisfy(value -> assertThat(value)
                        .containsExactlyInAnyOrder(BookingStatus.PENDING, BookingStatus.CONFIRMED)
                        .doesNotContain(BookingStatus.CANCELLED, BookingStatus.COMPLETED));
    }

    @Test
    void returnsEmptyForInactiveDayOrUnknownService() {
        when(services.findById(1L)).thenReturn(Optional.of(item));
        when(schedules.findByDayOfWeek(1))
                .thenReturn(Optional.of(new WorkSchedule(1L, 1, LocalTime.of(10, 0), LocalTime.of(20, 0), false)));
        assertThat(serviceAt(LocalDateTime.of(2026, 12, 24, 8, 0)).availableSlots(MONDAY, 1L)).isEmpty();

        when(services.findById(2L)).thenReturn(Optional.empty());
        assertThat(serviceAt(LocalDateTime.of(2026, 12, 24, 8, 0)).availableSlots(MONDAY, 2L)).isEmpty();
    }

    @Test
    void rejectsDateOutsideHorizon() {
        givenWorkday();
        assertThatThrownBy(() -> serviceAt(LocalDateTime.of(2026, 12, 24, 8, 0))
                .availableSlots(LocalDate.of(2026, 12, 23), 1L)).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> serviceAt(LocalDateTime.of(2026, 12, 24, 8, 0))
                .availableSlots(LocalDate.of(2027, 3, 1), 1L)).isInstanceOf(ValidationException.class);
    }

    @Test
    void savesScheduleWithValidatedRange() {
        BookingScheduleServiceImpl service = serviceAt(LocalDateTime.of(2026, 12, 24, 8, 0));
        when(schedules.findByDayOfWeek(1)).thenReturn(Optional.empty());
        when(schedules.save(any())).thenAnswer(i -> i.getArgument(0));

        WorkSchedule saved = service.saveSchedule(1, LocalTime.of(10, 0), LocalTime.of(20, 0), true);
        assertThat(saved.getDayOfWeek()).isEqualTo(1);
        assertThat(saved.getStartTime()).isEqualTo(LocalTime.of(10, 0));

        assertThatThrownBy(() -> service.saveSchedule(8, LocalTime.of(10, 0), LocalTime.of(20, 0), true))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> service.saveSchedule(1, LocalTime.of(20, 0), LocalTime.of(10, 0), true))
                .isInstanceOf(ValidationException.class);
    }
}
