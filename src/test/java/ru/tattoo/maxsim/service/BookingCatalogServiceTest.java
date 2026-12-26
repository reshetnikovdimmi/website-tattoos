package ru.tattoo.maxsim.service;

import org.junit.jupiter.api.Test;
import ru.tattoo.maxsim.exceptions.ValidationException;
import ru.tattoo.maxsim.model.BookingServiceItem;
import ru.tattoo.maxsim.repository.BookingRepository;
import ru.tattoo.maxsim.repository.BookingServiceItemRepository;
import ru.tattoo.maxsim.service.impl.BookingCatalogServiceImpl;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookingCatalogServiceTest {

    private final BookingServiceItemRepository repository = mock(BookingServiceItemRepository.class);
    private final BookingCatalogServiceImpl service = new BookingCatalogServiceImpl(repository, mock(BookingRepository.class));

    @Test
    void deactivateKeepsItemInDatabase() {
        BookingServiceItem item = new BookingServiceItem(7L, "Сеанс", "", 60, null, true, 0);
        when(repository.findById(7L)).thenReturn(Optional.of(item));
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));

        service.deactivate(7L);

        assertThat(item.isActive()).isFalse();
        verify(repository).save(item);
    }

    @Test
    void rejectsInvalidServiceItem() {
        BookingServiceItem item = new BookingServiceItem(null, " ", "", 0, null, true, 0);
        assertThatThrownBy(() -> service.save(item)).isInstanceOf(ValidationException.class);
    }
}
