package ru.tattoo.maxsim.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.tattoo.maxsim.model.BookingServiceItem;

import java.util.List;

public interface BookingServiceItemRepository extends JpaRepository<BookingServiceItem, Long> {
    List<BookingServiceItem> findAllByActiveTrueOrderByDisplayOrderAscIdAsc();

    List<BookingServiceItem> findAllByOrderByDisplayOrderAscIdAsc();
}
