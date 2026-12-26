package ru.tattoo.maxsim.service.impl;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import ru.tattoo.maxsim.exceptions.ValidationException;
import ru.tattoo.maxsim.model.BookingServiceItem;
import ru.tattoo.maxsim.repository.BookingRepository;
import ru.tattoo.maxsim.repository.BookingServiceItemRepository;
import ru.tattoo.maxsim.service.interf.BookingCatalogService;

import java.util.List;

@Service
public class BookingCatalogServiceImpl implements BookingCatalogService {

    private final BookingServiceItemRepository repository;
    private final BookingRepository bookingRepository;

    public BookingCatalogServiceImpl(BookingServiceItemRepository repository, BookingRepository bookingRepository) {
        this.repository = repository;
        this.bookingRepository = bookingRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingServiceItem> activeServices() {
        return repository.findAllByActiveTrueOrderByDisplayOrderAscIdAsc();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingServiceItem> allServices() {
        return repository.findAllByOrderByDisplayOrderAscIdAsc();
    }

    @Override
    @Transactional
    public BookingServiceItem save(BookingServiceItem item) {
        if (item == null) {
            throw new ValidationException("Услуга не задана");
        }
        if (!StringUtils.hasText(item.getTitle())) {
            throw new ValidationException("Название услуги не может быть пустым");
        }
        if (item.getDurationMinutes() <= 0) {
            throw new ValidationException("Длительность услуги должна быть больше нуля");
        }
        return repository.save(item);
    }

    @Override
    @Transactional
    public void deactivate(long id) {
        BookingServiceItem item = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Услуга не найдена: " + id));
        item.setActive(false);
        repository.save(item);
    }

    @Override
    @Transactional
    public void setActive(long id, boolean active) {
        BookingServiceItem item = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Услуга не найдена: " + id));
        item.setActive(active);
        repository.save(item);
    }

    @Override
    @Transactional
    public void delete(long id) {
        BookingServiceItem item = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Услуга не найдена: " + id));
        if (bookingRepository.existsByServiceItemId(id)) {
            throw new ValidationException("Нельзя удалить услугу: по ней уже есть записи");
        }
        repository.delete(item);
    }
}
