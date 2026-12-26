package ru.tattoo.maxsim.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.tattoo.maxsim.model.Booking;
import ru.tattoo.maxsim.model.EmailDetails;
import ru.tattoo.maxsim.service.interf.EmailService;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingNotificationService {

    private final EmailService emailService;

    public void notifyNewBooking(Booking booking) {
        try {
            EmailDetails details = new EmailDetails();
            details.setName(booking.getClientName());
            details.setSubject(booking.getClientPhone());
            details.setRecipient(booking.getClientEmail());
            details.setMsgBody("Новая заявка на запись: " + booking.getServiceItem().getTitle()
                    + ", " + booking.getStartAt() + ", клиент " + booking.getClientName()
                    + ", телефон " + booking.getClientPhone() + ", email " + booking.getClientEmail()
                    + (booking.getComment() == null ? "" : ", комментарий: " + booking.getComment()));
            if (!emailService.sendSimpleMail(details)) {
                log.warn("Не удалось отправить уведомление о новой записи {}", booking.getId());
            }
        } catch (Exception e) {
            log.warn("Ошибка уведомления о новой записи {}: {}", booking.getId(), e.getMessage());
        }
    }
}
