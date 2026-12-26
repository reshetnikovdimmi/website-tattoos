package ru.tattoo.maxsim.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.tattoo.maxsim.model.Booking;
import ru.tattoo.maxsim.model.BookingStatus;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    boolean existsByStartAtLessThanAndEndAtGreaterThanAndStatusIn(
            LocalDateTime end, LocalDateTime start, Collection<BookingStatus> statuses);

    List<Booking> findByUserIdOrderByStartAtDesc(Long userId);

    List<Booking> findAllByOrderByStartAtDesc();

    List<Booking> findByStartAtLessThanAndEndAtGreaterThanOrderByStartAtAsc(LocalDateTime end, LocalDateTime start);

    boolean existsByServiceItemId(Long serviceItemId);

    List<Booking> findByStatusOrderByStartAtDesc(BookingStatus status);
}
