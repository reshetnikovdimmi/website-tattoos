package ru.tattoo.maxsim.service.impl;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.tattoo.maxsim.exceptions.ValidationException;
import ru.tattoo.maxsim.model.Booking;
import ru.tattoo.maxsim.model.BookingServiceItem;
import ru.tattoo.maxsim.model.BookingStatus;
import ru.tattoo.maxsim.model.DTO.BookingSlot;
import ru.tattoo.maxsim.model.DTO.ScheduleCell;
import ru.tattoo.maxsim.model.DTO.ScheduleRow;
import ru.tattoo.maxsim.model.WorkSchedule;
import ru.tattoo.maxsim.repository.BookingRepository;
import ru.tattoo.maxsim.repository.BookingServiceItemRepository;
import ru.tattoo.maxsim.repository.WorkScheduleRepository;
import ru.tattoo.maxsim.service.interf.BookingScheduleService;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.time.DayOfWeek;
import java.util.HashMap;
import java.util.Map;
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
    public List<ScheduleRow> weekTimetable(LocalDate weekStart) {
        LocalDate monday = (weekStart == null ? LocalDate.now(clock) : weekStart)
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        List<WorkSchedule> schedules = scheduleRepository.findAllByOrderByDayOfWeekAsc();
        Map<Integer, WorkSchedule> byDay = new HashMap<>();
        LocalTime minStart = null;
        LocalTime maxEnd = null;
        for (WorkSchedule schedule : schedules) {
            byDay.put(schedule.getDayOfWeek(), schedule);
            if (schedule.isActive() && schedule.getStartTime() != null && schedule.getEndTime() != null
                    && schedule.getStartTime().isBefore(schedule.getEndTime())) {
                if (minStart == null || schedule.getStartTime().isBefore(minStart)) {
                    minStart = schedule.getStartTime();
                }
                if (maxEnd == null || schedule.getEndTime().isAfter(maxEnd)) {
                    maxEnd = schedule.getEndTime();
                }
            }
        }
        if (minStart == null || maxEnd == null) {
            return List.of();
        }
        LocalDateTime weekStartAt = monday.atStartOfDay();
        LocalDateTime weekEndAt = monday.plusDays(7).atStartOfDay();
        List<Booking> booked = bookingRepository
                .findByStartAtLessThanAndEndAtGreaterThanOrderByStartAtAsc(weekEndAt, weekStartAt)
                .stream()
                .filter(b -> b.getStatus() == BookingStatus.PENDING || b.getStatus() == BookingStatus.CONFIRMED)
                .toList();
        LocalDateTime now = LocalDateTime.now(clock);
        final int timetableStepMinutes = 60;
        List<ScheduleRow> rows = new ArrayList<>();
        for (LocalTime time = minStart; time.isBefore(maxEnd); time = time.plusMinutes(timetableStepMinutes)) {
            LocalTime end = time.plusMinutes(timetableStepMinutes);
            List<ScheduleCell> cells = new ArrayList<>();
            for (int day = 1; day <= 7; day++) {
                LocalDate date = monday.plusDays(day - 1L);
                WorkSchedule schedule = byDay.get(day);
                LocalTime dayStart = schedule == null ? null : schedule.getStartTime();
                LocalTime dayEnd = schedule == null ? null : schedule.getEndTime();
                boolean working = schedule != null && schedule.isActive() && dayStart != null && dayEnd != null
                        && !time.isBefore(dayStart) && !end.isAfter(dayEnd);
                String status;
                if (!working) {
                    status = "OFF";
                } else if (LocalDateTime.of(date, time).isBefore(now)) {
                    status = "PAST";
                } else {
                    LocalDateTime cellStart = LocalDateTime.of(date, time);
                    LocalDateTime cellEnd = LocalDateTime.of(date, end);
                    Booking overlap = booked.stream()
                            .filter(b -> b.getStartAt().isBefore(cellEnd) && b.getEndAt().isAfter(cellStart))
                            .findFirst().orElse(null);
                    status = overlap != null ? "BUSY" : "FREE";
                    if (overlap != null) {
                        cells.add(new ScheduleCell(date, time, end, status,
                                overlap.getId(),
                                overlap.getStatus() == null ? null : overlap.getStatus().name(),
                                overlap.getUser() == null ? "Гость" : overlap.getUser().getLogin(),
                                overlap.getClientName(),
                                overlap.getServiceItem() == null ? null : overlap.getServiceItem().getTitle(),
                                overlap.getClientPhone(), overlap.getClientEmail(),
                                overlap.getComment(), overlap.getAdminComment(),
                                overlap.getServiceItem() == null ? null : overlap.getServiceItem().getDurationMinutes(), 1));
                        continue;
                    }
                }
                cells.add(new ScheduleCell(date, time, end, status));
            }
            rows.add(new ScheduleRow(time, cells));
        }
        return mergeRows(rows);
    }

    private List<ScheduleRow> mergeRows(List<ScheduleRow> rows) {
        List<List<ScheduleCell>> matrix = new ArrayList<>();
        for (ScheduleRow row : rows) {
            matrix.add(new ArrayList<>(row.cells()));
        }
        for (int col = 0; col < 7; col++) {
            int r = 0;
            while (r < matrix.size()) {
                ScheduleCell current = matrix.get(r).get(col);
                if (!"BUSY".equals(current.status()) || current.bookingId() == null) {
                    r++;
                    continue;
                }
                int end = r + 1;
                while (end < matrix.size()) {
                    ScheduleCell next = matrix.get(end).get(col);
                    if (!"BUSY".equals(next.status()) || !current.bookingId().equals(next.bookingId())) {
                        break;
                    }
                    end++;
                }
                int span = end - r;
                if (span > 1) {
                    matrix.get(r).set(col, withRowSpan(current, span));
                    for (int k = r + 1; k < end; k++) {
                        matrix.get(k).set(col, withRowSpan(matrix.get(k).get(col), 0));
                    }
                }
                r = end;
            }
        }
        List<ScheduleRow> merged = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            merged.add(new ScheduleRow(rows.get(i).time(), matrix.get(i)));
        }
        return merged;
    }

    private ScheduleCell withRowSpan(ScheduleCell c, int rowSpan) {
        return new ScheduleCell(c.date(), c.start(), c.end(), c.status(), c.bookingId(),
                c.bookingStatus(), c.clientLogin(), c.clientName(), c.serviceTitle(),
                c.clientPhone(), c.clientEmail(), c.comment(), c.adminComment(),
                c.serviceDuration(), rowSpan);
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
