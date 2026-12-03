package ru.tattoo.maxsim.controller.admin;

import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;
import ru.tattoo.maxsim.model.SiteVerification;
import ru.tattoo.maxsim.service.interf.SiteVerificationService;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SiteVerificationAdminControllerTest {

    private final SiteVerificationService service = mock(SiteVerificationService.class);
    private final SiteVerificationAdminController controller =
            new SiteVerificationAdminController(service);

    @Test
    void saveReturnsExistingSettingsFragment() {
        when(service.getAll()).thenReturn(List.of());
        ExtendedModelMap model = new ExtendedModelMap();

        String view = controller.saveVerification(
                SiteVerification.SearchEngine.YANDEX,
                SiteVerification.VerificationMethod.META_TAG,
                "test",
                null,
                model);

        assertThat(view).isEqualTo("fragment-admin/settings :: verificationFragment");
        verify(service).save(org.mockito.ArgumentMatchers.any(SiteVerification.class));
    }

    @Test
    void deleteReturnsExistingSettingsFragment() {
        when(service.getAll()).thenReturn(List.of());
        ExtendedModelMap model = new ExtendedModelMap();

        String view = controller.deleteVerification(5L, model);

        assertThat(view).isEqualTo("fragment-admin/settings :: verificationFragment");
        verify(service).delete(5L);
    }

    @Test
    void toggleReturnsExistingSettingsFragment() {
        SiteVerification verification = SiteVerification.builder()
                .id(3L)
                .active(false)
                .build();
        when(service.findById(3L)).thenReturn(java.util.Optional.of(verification));
        when(service.getAll()).thenReturn(List.of(verification));
        ExtendedModelMap model = new ExtendedModelMap();

        String view = controller.toggleVerification(3L, model);

        assertThat(view).isEqualTo("fragment-admin/settings :: verificationFragment");
        assertThat(verification.getActive()).isTrue();
    }
}
