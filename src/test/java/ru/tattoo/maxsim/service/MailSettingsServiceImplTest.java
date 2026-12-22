package ru.tattoo.maxsim.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.tattoo.maxsim.model.MailSettings;
import ru.tattoo.maxsim.repository.MailSettingsRepository;
import ru.tattoo.maxsim.service.impl.MailSettingsServiceImpl;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MailSettingsServiceImplTest {

    @Mock
    private MailSettingsRepository repository;
    @Mock
    private CryptoService cryptoService;

    private MailSettingsServiceImpl service() {
        return new MailSettingsServiceImpl(repository, cryptoService);
    }

    @Test
    void safeSettingsNeverExposeStoredPassword() {
        MailSettings stored = settings("encrypted-password");
        when(repository.findFirstByOrderByIdAsc()).thenReturn(java.util.Optional.of(stored));
        when(cryptoService.decrypt("encrypted-password")).thenReturn("app-password");

        MailSettings safe = service().getSettings();
        MailSettings sending = service().getSettingsForSending();

        assertThat(safe.getPassword()).isEmpty();
        assertThat(sending.getPassword()).isEqualTo("app-password");
    }

    @Test
    void saveEncryptsNewPasswordOnly() {
        MailSettings stored = settings("old-encrypted");
        MailSettings form = settings("");
        form.setPassword("new-password");

        when(repository.findFirstByOrderByIdAsc()).thenReturn(Optional.of(stored));
        when(cryptoService.encrypt("new-password")).thenReturn("new-encrypted");
        when(repository.save(stored)).thenReturn(stored);

        service().saveSettings(form);

        assertThat(stored.getPassword()).isEqualTo("new-encrypted");
    }

    private MailSettings settings(String password) {
        MailSettings settings = new MailSettings();
        settings.setHost("smtp.example.com");
        settings.setPort(465);
        settings.setUsername("user@example.com");
        settings.setPassword(password);
        settings.setFromEmail("noreply@example.com");
        settings.setFromName("Studio");
        settings.setRecipientEmail("admin@example.com");
        settings.setEncryption("SSL");
        settings.setAuth(true);
        settings.setDebug(false);
        settings.setSubjectTemplate("Заявка");
        settings.setAutoReply(false);
        return settings;
    }
}
