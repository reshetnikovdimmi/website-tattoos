package ru.tattoo.maxsim.controller.admin;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.multipart.MultipartFile;
import ru.tattoo.maxsim.model.DTO.GalleryQuery;
import ru.tattoo.maxsim.model.DTO.PageResult;
import ru.tattoo.maxsim.model.Images;
import ru.tattoo.maxsim.service.interf.ClassesSectionService;
import ru.tattoo.maxsim.service.interf.ImagesCommandService;
import ru.tattoo.maxsim.service.interf.ImagesQueryService;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GalleryAdminControllerTest {

    @Mock
    private ImagesQueryService imagesQueryService;
    @Mock
    private ImagesCommandService imagesCommandService;
    @Mock
    private ClassesSectionService classesSectionService;

    private GalleryAdminController controller;

    @BeforeEach
    void setUp() {
        controller = new GalleryAdminController(
                imagesQueryService, imagesCommandService, classesSectionService);
    }

    @Test
    void uploadShouldSaveSelectedCategoryAndKeepFilter() throws Exception {
        Images image = new Images();
        image.setCategory("Спина");
        image.setDescription("Работа");

        MultipartFile file = mock(MultipartFile.class);
        PageResult<Images> page = mock(PageResult.class);

        when(imagesQueryService.getGalleryPage(any(GalleryQuery.class), isNull()))
                .thenReturn(page);
        when(classesSectionService.findAll()).thenReturn(List.of());

        ExtendedModelMap model = new ExtendedModelMap();
        String view = controller.uploadImage(image, file, "galleryGridContainer", model);

        verify(imagesCommandService).saveImg(file, image);
        assertThat(view).isEqualTo("fragment-admin/gallery::galleryGridContainer");
        assertThat(model.get("selectedStyle")).isEqualTo("Спина");
        assertThat(image.getCategory()).isEqualTo("Спина");
    }
}
