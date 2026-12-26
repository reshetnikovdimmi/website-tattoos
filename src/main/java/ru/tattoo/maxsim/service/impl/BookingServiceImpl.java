package ru.tattoo.maxsim.service.impl;

import jakarta.persistence.EntityNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import ru.tattoo.maxsim.exceptions.BookingConflictException;
import ru.tattoo.maxsim.exceptions.ValidationException;
import ru.tattoo.maxsim.model.Booking;
import ru.tattoo.maxsim.model.BookingForm;
import ru.tattoo.maxsim.model.BookingServiceItem;
import ru.tattoo.maxsim.model.BookingStatus;
import ru.tattoo.maxsim.model.User;
import ru.tattoo.maxsim.model.WorkSchedule;
import ru.tattoo.maxsim.repository.BookingRepository;
import ru.tattoo.maxsim.repository.BookingServiceItemRepository;
import ru.tattoo.maxsim.repository.UserRepository;
import ru.tattoo.maxsim.repository.WorkScheduleRepository;
import ru.tattoo.maxsim.service.BookingNotificationService;
import ru.tattoo.maxsim.service.interf.BookingScheduleService;
import ru.tattoo.maxsim.service.interf.BookingService;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;

@Slf4j
@Service
public class BookingServiceImpl implements BookingService {

    private final BookingRepository bookingRepository;
    private final BookingServiceItemRepository serviceItemRepository;
    private final WorkScheduleRepository scheduleRepository;
    private final BookingScheduleService scheduleService;
    private final UserRepository userRepository;
    private final BookingNotificationService notificationService;
    private final Clock clock;
    private final ZoneId zone;

    public BookingServiceImpl(BookingRepository bookingRepository,
                              BookingServiceItemRepository serviceItemRepository,
                              WorkScheduleRepository scheduleRepository,
                              BookingScheduleService scheduleService,
                              UserRepository userRepository,
                              BookingNotificationService notificationService,
                              Clock clock,
                              @Value("${app.booking.zone:Asia/Omsk}") String zone) {
        this.bookingRepository = bookingRepository;
        this.serviceItemRepository = serviceItemRepository;
        this.scheduleRepository = scheduleRepository;
        this.scheduleService = scheduleService;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.clock = clock;
        this.zone = ZoneId.of(zone);
    }

    @Override
    @Transactional
    public Booking create(BookingForm form, String loginOrNull) {
        if (form == null || form.getServiceItemId() == null || form.getDate() == null || form.getStartTime() == null) {
            throw new ValidationException("Заполните услугу, дату и время");
        }
        BookingServiceItem item = serviceItemRepository.findById(form.getServiceItemId())
                .orElseThrow(() -> new ValidationException("Услуга не найдена"));
        if (!item.isActive()) {
            throw new ValidationException("Услуга недоступна для записи");
        }
        WorkSchedule schedule = scheduleRepository.findForUpdate(form.getDate().getDayOfWeek().getValue())
                .orElseThrow(() -> new ValidationException("В этот день запись недоступна"));
        if (!schedule.isActive()) {
            throw new ValidationException("В этот день запись недоступна");
        }
        LocalDateTime start = LocalDateTime.of(form.getDate(), form.getStartTime());
        LocalDateTime end = start.plusMinutes(item.getDurationMinutes());
        boolean inSlots = scheduleService.availableSlots(form.getDate(), item.getId()).stream()
                .anyMatch(slot -> slot.start().equals(start) && slot.end().equals(end));
        if (!inSlots) {
            throw new BookingConflictException("Выбранное время уже занято или недоступно");
        }
        if (bookingRepository.existsByStartAtLessThanAndEndAtGreaterThanAndStatusIn(
                end, start, List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED))) {
            throw new BookingConflictException("Выбранное время уже занято");
        }

        Booking booking = new Booking();
        booking.setServiceItem(item);
        if (loginOrNull != null) {
            booking.setUser(userRepository.findByLogin(loginOrNull).orElse(null));
        }
        booking.setClientName(form.getClientName().trim());
        booking.setClientPhone(form.getClientPhone().trim());
        booking.setClientEmail(form.getClientEmail().trim());
        booking.setStartAt(start);
        booking.setEndAt(end);
        booking.setStatus(BookingStatus.PENDING);
        booking.setComment(StringUtils.hasText(form.getComment()) ? form.getComment().trim() : null);
        Booking saved = bookingRepository.save(booking);
        try {
            notificationService.notifyNewBooking(saved);
        } catch (RuntimeException e) {
            log.warn("Не удалось уведомить о записи {}: {}", saved.getId(), e.getMessage());
        }
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Booking> findByUser(String login) {
        if (!StringUtils.hasText(login)) {
            return List.of();
        }
        return userRepository.findByLogin(login)
                .map(user -> bookingRepository.findByUserIdOrderByStartAtDesc(user.getId()))
                .orElse(List.of());
    }

    @Override
    @Transactional
    public void cancelByUser(long bookingId, String login) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new EntityNotFoundException("Запись не найдена: " + bookingId));
        if (booking.getUser() == null || login == null || !login.equals(booking.getUser().getLogin())) {
            throw new AccessDeniedException("Нельзя отменить чужую запись");
        }
        if (booking.getStatus() != BookingStatus.PENDING && booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new ValidationException("Эту запись нельзя отменить");
        }
        if (!booking.getStartAt().isAfter(LocalDateTime.now(clock))) {
            throw new ValidationException("Нельзя отменить уже начавшуюся запись");
        }
        booking.setStatus(BookingStatus.CANCELLED);
        bookingRepository.save(booking);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Booking> findForAdmin(BookingStatus statusOrNull) {
        return statusOrNull == null
                ? bookingRepository.findAllByOrderByStartAtDesc()
                : bookingRepository.findByStatusOrderByStartAtDesc(statusOrNull);
    }

    @Override
    @Transactional
    public Booking updateStatus(long bookingId, BookingStatus status, String adminComment) {
        if (status == null) {
            throw new ValidationException("Статус не указан");
        }
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new EntityNotFoundException("Запись не найдена: " + bookingId));
        if (booking.getStatus() == status) {
            return booking;
        }
        if (!isAllowedTransition(booking.getStatus(), status)) {
            throw new ValidationException("Недопустимый переход статуса: " + booking.getStatus() + " → " + status);
        }
        booking.setStatus(status);
        if (adminComment != null) {
            booking.setAdminComment(adminComment.isBlank() ? null : adminComment.trim());
        }
        return bookingRepository.save(booking);
    }

    @Override
    @Transactional
    public Booking updateDuration(long bookingId, int durationMinutes) {
        if (durationMinutes <= 0) {
            throw new ValidationException("Длительность услуги должна быть больше нуля");
        }
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new EntityNotFoundException("Запись не найдена: " + bookingId));
        BookingServiceItem item = booking.getServiceItem();
        if (item != null) {
            item.setDurationMinutes(durationMinutes);
            serviceItemRepository.save(item);
        }
        if (booking.getStartAt() != null) {
            booking.setEndAt(booking.getStartAt().plusMinutes(durationMinutes));
        }
        return bookingRepository.save(booking);
    }

    @Override
    @Transactional
    public void delete(long bookingId) {
        if (!bookingRepository.existsById(bookingId)) {
            throw new EntityNotFoundException("Запись не найдена: " + bookingId);
        }
        bookingRepository.deleteById(bookingId);
    }

    private boolean isAllowedTransition(BookingStatus from, BookingStatus to) {
        if (from == BookingStatus.PENDING) {
            return to == BookingStatus.CONFIRMED || to == BookingStatus.CANCELLED;
        }
        if (from == BookingStatus.CONFIRMED) {
            return to == BookingStatus.COMPLETED || to == BookingStatus.CANCELLED;
        }
        return false;
    }
}
