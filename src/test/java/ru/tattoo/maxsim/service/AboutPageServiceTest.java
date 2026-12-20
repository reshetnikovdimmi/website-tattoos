package ru.tattoo.maxsim.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import ru.tattoo.maxsim.model.AboutPage;
import ru.tattoo.maxsim.repository.AboutPageRepository;
import ru.tattoo.maxsim.service.impl.AboutPageServiceImpl;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AboutPageServiceTest {

    private final AboutPageRepository repository = mock(AboutPageRepository.class);
    private final AboutPageServiceImpl service = new AboutPageServiceImpl();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "aboutPageRepository", repository);
    }

    @Test
    void returnsExistingPageWithoutWritingToDatabase() {
        AboutPage page = new AboutPage();
        page.setId(1L);
        when(repository.findFirstByOrderByIdAsc()).thenReturn(Optional.of(page));

        assertThat(service.getPage()).contains(page);
        verify(repository, never()).save(page);
    }

    @Test
    void returnsEmptyWithoutCreatingDefaultPage() {
        when(repository.findFirstByOrderByIdAsc()).thenReturn(Optional.empty());

        assertThat(service.getPage()).isEmpty();
        verify(repository, never()).save(org.mockito.ArgumentMatchers.any());
    }
}
