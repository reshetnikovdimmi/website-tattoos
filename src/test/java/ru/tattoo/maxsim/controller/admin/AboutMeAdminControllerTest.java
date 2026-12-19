package ru.tattoo.maxsim.controller.admin;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.ui.ExtendedModelMap;
import ru.tattoo.maxsim.model.AboutPage;
import ru.tattoo.maxsim.service.interf.AboutPageService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AboutMeAdminControllerTest {

    private final AboutPageService service = mock(AboutPageService.class);
    private final AboutMeAdminController controller = new AboutMeAdminController(service);

    @Test
    void rendersAboutMeFragmentWithCurrentPage() {
        AboutPage page = new AboutPage();
        page.setId(1L);
        when(service.getOrCreate()).thenReturn(page);

        ExtendedModelMap model = new ExtendedModelMap();
        String view = controller.page(model);

        assertThat(view).isEqualTo("fragment-admin/about-me::about-me");
        assertThat(model.get("aboutPage")).isSameAs(page);
    }

    @Test
    void savesTextWithoutFile() throws Exception {
        AboutPage page = new AboutPage();
        page.setId(1L);
        page.setHeading("Новый заголовок");
        when(service.getOrCreate()).thenReturn(page);
        ExtendedModelMap model = new ExtendedModelMap();

        String view = controller.save(page, null, "about-me-page", model);

        verify(service).create(page);
        assertThat(view).isEqualTo("fragment-admin/about-me::about-me-page");
        assertThat(model.get("aboutPage")).isSameAs(page);
    }

    @Test
    void savesTextAndImageTogether() throws Exception {
        AboutPage page = new AboutPage();
        page.setId(1L);
        MockMultipartFile file = new MockMultipartFile("file", "about.png", "image/png", new byte[]{1, 2});
        when(service.getOrCreate()).thenReturn(page);
        ExtendedModelMap model = new ExtendedModelMap();

        controller.save(page, file, "about-me-page", model);

        verify(service).saveImg(file, page);
    }
}
