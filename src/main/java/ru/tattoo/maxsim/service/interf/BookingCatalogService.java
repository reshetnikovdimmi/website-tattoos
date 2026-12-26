package ru.tattoo.maxsim.service.interf;

import ru.tattoo.maxsim.model.BookingServiceItem;

import java.util.List;

public interface BookingCatalogService {
    List<BookingServiceItem> activeServices();

    List<BookingServiceItem> allServices();

    BookingServiceItem save(BookingServiceItem item);

    void deactivate(long id);

    void setActive(long id, boolean active);

    void delete(long id);
}
