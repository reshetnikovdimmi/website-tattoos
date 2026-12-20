package ru.tattoo.maxsim.controller.admin;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.ui.ExtendedModelMap;
import ru.tattoo.maxsim.controller.CRUDController;
import ru.tattoo.maxsim.model.AboutPage;
import ru.tattoo.maxsim.service.interf.AboutPageService;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AboutMeAdminControllerTest {

    private final AboutPageService service = mock(AboutPageService.class);
    private final AboutMeAdminController controller = new AboutMeAdminController();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(controller, "aboutPageService", service);
    }

    @Test
    void extendsCrudController() {
        assertThat(controller).isInstanceOf(CRUDController.class);
    }

    @Test
    void inheritedImportEndpointSavesText() throws Exception {
        AboutPage page = new AboutPage();
        when(service.getPage()).thenReturn(Optional.of(page));
        ExtendedModelMap model = new ExtendedModelMap();

        String view = controller.createEntity(page, "about-me-page", model);

        verify(service).create(page);
        assertThat(view).isEqualTo("fragment-admin/about-me::about-me-page");
    }

    @Test
    void rendersEmptyFormWhenAboutPageDoesNotExist() {
        when(service.getPage()).thenReturn(Optional.empty());

        ExtendedModelMap model = new ExtendedModelMap();
        String view = controller.page(model);

        assertThat(view).isEqualTo("fragment-admin/about-me::about-me");
        assertThat(model.get("aboutPage")).isNull();
    }

    @Test
    void rendersAboutMeFragmentWithCurrentPage() {
        AboutPage page = new AboutPage();
        page.setId(1L);
        when(service.getPage()).thenReturn(Optional.of(page));

        ExtendedModelMap model = new ExtendedModelMap();
        String view = controller.page(model);

        assertThat(view).isEqualTo("fragment-admin/about-me::about-me");
        assertThat(model.get("aboutPage")).isSameAs(page);
    }

    @Test
    void savesTextWithoutFile() throws Exception {
        AboutPage page = new AboutPage();
        page.setId(1L);
        when(service.getPage()).thenReturn(Optional.of(page));
        ExtendedModelMap model = new ExtendedModelMap();

        String view = controller.uploadImage(page, null, "about-me-page", model);

        verify(service).create(page);
        assertThat(view).isEqualTo("fragment-admin/about-me::about-me-page");
    }

    @Test
    void savesTextAndImageTogether() throws Exception {
        AboutPage page = new AboutPage();
        page.setId(1L);
        MockMultipartFile file = new MockMultipartFile("file", "about.png", "image/png", new byte[]{1, 2});
        when(service.getPage()).thenReturn(Optional.of(page));
        ExtendedModelMap model = new ExtendedModelMap();

        controller.uploadImage(page, file, "about-me-page", model);

        verify(service).saveImg(file, page);
    }
}
