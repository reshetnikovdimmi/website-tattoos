package ru.tattoo.maxsim.service.impl;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.tattoo.maxsim.exceptions.ValidationException;
import ru.tattoo.maxsim.model.BookingServiceItem;
import ru.tattoo.maxsim.model.BookingStatus;
import ru.tattoo.maxsim.model.DTO.BookingSlot;
import ru.tattoo.maxsim.model.WorkSchedule;
import ru.tattoo.maxsim.repository.BookingRepository;
import ru.tattoo.maxsim.repository.BookingServiceItemRepository;
import ru.tattoo.maxsim.repository.WorkScheduleRepository;
import ru.tattoo.maxsim.service.interf.BookingScheduleService;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class BookingScheduleServiceImpl implements BookingScheduleService {

    private final WorkScheduleRepository scheduleRepository;
    private final BookingServiceItemRepository serviceItemRepository;
    private final BookingRepository bookingRepository;
    private final Clock clock;
    private final int slotStepMinutes;
    private final int minLeadMinutes;
    private final int daysAhead;

    public BookingScheduleServiceImpl(WorkScheduleRepository scheduleRepository,
                                      BookingServiceItemRepository serviceItemRepository,
                                      BookingRepository bookingRepository,
                                      Clock clock,
                                      @Value("${app.booking.slot-step-minutes:30}") int slotStepMinutes,
                                      @Value("${app.booking.min-lead-minutes:120}") int minLeadMinutes,
                                      @Value("${app.booking.days-ahead:60}") int daysAhead) {
        this.scheduleRepository = scheduleRepository;
        this.serviceItemRepository = serviceItemRepository;
        this.bookingRepository = bookingRepository;
        this.clock = clock;
        this.slotStepMinutes = slotStepMinutes;
        this.minLeadMinutes = minLeadMinutes;
        this.daysAhead = daysAhead;
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingSlot> availableSlots(LocalDate date, long serviceItemId) {
        if (date == null) {
            throw new ValidationException("Дата записи не указана");
        }
        LocalDate today = LocalDate.now(clock);
        if (date.isBefore(today) || date.isAfter(today.plusDays(daysAhead))) {
            throw new ValidationException("Дата вне доступного диапазона записи");
        }
        BookingServiceItem item = serviceItemRepository.findById(serviceItemId).orElse(null);
        if (item == null || !item.isActive() || item.getDurationMinutes() <= 0) {
            return List.of();
        }
        WorkSchedule schedule = scheduleRepository.findByDayOfWeek(date.getDayOfWeek().getValue()).orElse(null);
        if (schedule == null || !schedule.isActive()
                || schedule.getStartTime() == null || schedule.getEndTime() == null
                || !schedule.getStartTime().isBefore(schedule.getEndTime())) {
            return List.of();
        }

        LocalDateTime earliestStart = LocalDateTime.now(clock).plusMinutes(minLeadMinutes);
        LocalTime lastStart = schedule.getEndTime().minusMinutes(item.getDurationMinutes());
        List<BookingSlot> slots = new ArrayList<>();
        for (LocalTime start = schedule.getStartTime();
             !start.isAfter(lastStart);
             start = start.plusMinutes(slotStepMinutes)) {
            LocalDateTime slotStart = LocalDateTime.of(date, start);
            LocalDateTime slotEnd = slotStart.plusMinutes(item.getDurationMinutes());
            if (slotStart.isBefore(earliestStart)) {
                continue;
            }
            boolean busy = bookingRepository.existsByStartAtLessThanAndEndAtGreaterThanAndStatusIn(
                    slotEnd, slotStart, List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED));
            if (!busy) {
                slots.add(new BookingSlot(slotStart, slotEnd));
            }
        }
        return slots;
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkSchedule> allSchedules() {
        return scheduleRepository.findAllByOrderByDayOfWeekAsc();
    }

    @Override
    @Transactional
    public WorkSchedule saveSchedule(int dayOfWeek, LocalTime startTime, LocalTime endTime, boolean active) {
        if (dayOfWeek < 1 || dayOfWeek > 7) {
            throw new ValidationException("День недели должен быть от 1 до 7");
        }
        if (startTime == null || endTime == null || !startTime.isBefore(endTime)) {
            throw new ValidationException("Время начала должно быть раньше времени окончания");
        }
        WorkSchedule schedule = scheduleRepository.findByDayOfWeek(dayOfWeek).orElseGet(WorkSchedule::new);
        schedule.setDayOfWeek(dayOfWeek);
        schedule.setStartTime(startTime);
        schedule.setEndTime(endTime);
        schedule.setActive(active);
        return scheduleRepository.save(schedule);
    }
}
