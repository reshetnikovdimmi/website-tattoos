package ru.tattoo.maxsim.controller;

import io.qameta.allure.Allure;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.tattoo.maxsim.config.StorageProperties;
import ru.tattoo.maxsim.controller.admin.HeroSectionController;
import ru.tattoo.maxsim.model.DTO.SiteChrome;
import ru.tattoo.maxsim.service.RateLimitService;
import ru.tattoo.maxsim.service.SiteChromeService;
import ru.tattoo.maxsim.service.interf.HeroSectionService;
import ru.tattoo.maxsim.service.interf.HomeService;
import ru.tattoo.maxsim.service.interf.SiteVerificationService;
import ru.tattoo.maxsim.storage.ImageStorage;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(HeroSectionController.class)
@EnableConfigurationProperties(StorageProperties.class)
@WithMockUser(authorities = "ADMIN")
@DisplayName("Тесты HeroSectionController")
class HeroSectionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private HeroSectionService heroSectionService;

    @MockitoBean
    private HomeService homeService;

    @MockitoBean
    private ImageStorage imageStorage;

    @MockitoBean
    private SiteChromeService siteChromeService;

    @MockitoBean
    private SiteVerificationService siteVerificationService;

    @MockitoBean
    private RateLimitService rateLimitService;

    @BeforeEach
    void setUp() {
        when(siteChromeService.load()).thenReturn(new SiteChrome(null, List.of()));
        when(homeService.findAll()).thenReturn(List.of());
    }

    @Nested
    @DisplayName("Загрузка изображения")
    class ImageUploadTests {

        @Test
        @DisplayName("POST /admin/hero/image-import сохраняет изображение")
        void uploadImage_ShouldSaveImage() throws Exception {
            MockMultipartFile file = new MockMultipartFile(
                    "file", "test.jpg", "image/jpeg", "test content".getBytes());
            when(heroSectionService.saveImg(any(), any())).thenReturn(null);

            mockMvc.perform(multipart("/admin/hero/image-import")
                            .file(file)
                            .param("fragment", "hero")
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(view().name("fragment-admin/home::hero"));

            verify(heroSectionService).saveImg(any(), any());
            Allure.addAttachment("Результат", "Изображение успешно загружено");
        }
    }

    @Nested
    @DisplayName("Удаление слайда")
    class DeleteSlideTests {

        @Test
        @DisplayName("POST /admin/hero/delete-section/{id} удаляет слайд")
        void deleteSlide_ShouldDeleteSlide() throws Exception {
            doNothing().when(heroSectionService).deleteById(1L);

            mockMvc.perform(post("/admin/hero/delete-section/{id}", 1L)
                            .param("fragment", "hero")
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(view().name("fragment-admin/home::hero"));

            verify(heroSectionService).deleteById(1L);
            Allure.addAttachment("Результат", "Слайд успешно удален");
        }
    }
}
