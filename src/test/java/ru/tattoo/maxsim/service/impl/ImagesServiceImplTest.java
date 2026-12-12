package ru.tattoo.maxsim.service.impl;

import ru.tattoo.maxsim.exceptions.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import ru.tattoo.maxsim.model.DTO.GalleryQuery;
import ru.tattoo.maxsim.model.Images;
import ru.tattoo.maxsim.repository.ImagesRepository;
import ru.tattoo.maxsim.repository.UserRepository;
import ru.tattoo.maxsim.storage.ImageStorage;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ImagesServiceImplTest {

    private ImagesRepository imagesRepository;
    private ImageStorage imageStorage;
    private UserRepository userRepository;
    private ImagesServiceImpl imagesService;

    @BeforeEach
    void setUp() {
        imagesRepository = mock(ImagesRepository.class);
        imageStorage = mock(ImageStorage.class);
        userRepository = mock(UserRepository.class);
        imagesService = new ImagesServiceImpl(imageStorage, imagesRepository, userRepository);
    }

    @Test
    void anonymousCategoryUsesPublicQuery() {
        Page<Images> page = new PageImpl<>(List.of(), PageRequest.of(0, 9), 0);
        when(imagesRepository.findByCategory(eq("Реализм"), any(Pageable.class))).thenReturn(page);

        imagesService.getGalleryPage(GalleryQuery.of(0, 9, "Реализм"), null);

        verify(imagesRepository).findByCategory(eq("Реализм"), any(Pageable.class));
    }

    @Test
    void userCategoryUsesCategoryAndUserQuery() {
        Page<Images> page = new PageImpl<>(List.of(), PageRequest.of(0, 9), 0);
        when(imagesRepository.findByCategoryAndUserLogin(eq("Реализм"), eq("alice"), any(Pageable.class)))
                .thenReturn(page);

        imagesService.getGalleryPage(GalleryQuery.of(0, 9, "Реализм"), "alice");

        verify(imagesRepository).findByCategoryAndUserLogin(eq("Реализм"), eq("alice"), any(Pageable.class));
    }

    @Test
    void userWithoutCategoryUsesUserNameQuery() {
        Page<Images> page = new PageImpl<>(List.of(), PageRequest.of(0, 9), 0);
        when(imagesRepository.findAllByUserLogin(eq("alice"), any(Pageable.class))).thenReturn(page);

        imagesService.getGalleryPage(GalleryQuery.of(0, 9, null), "alice");

        verify(imagesRepository).findAllByUserLogin(eq("alice"), any(Pageable.class));
    }

    @Test
    void publicGalleryUsesFindAll() {
        Page<Images> page = new PageImpl<>(List.of(), PageRequest.of(0, 9), 0);
        when(imagesRepository.findAll(any(Pageable.class))).thenReturn(page);

        imagesService.getGalleryPage(GalleryQuery.of(0, 9, null), null);

        verify(imagesRepository).findAll(any(Pageable.class));
    }

    @Test
    void returnsFeaturedImagesAsList() {
        Images image = new Images();
        image.setId(7L);
        image.setFlag(true);
        when(imagesRepository.findByFlagTrue()).thenReturn(List.of(image));

        List<Images> result = imagesService.findByFlagTrue();

        assertThat(result).containsExactly(image);
        verify(imagesRepository).findByFlagTrue();
    }

    @Test
    void saveImgSetsGeneratedNameOnce() throws Exception {
        MultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", "image/jpeg", validImageBytes());
        when(imageStorage.generateUniqueFileName("photo.jpg")).thenReturn("unique.jpg");
        when(imageStorage.saveImage(file, "unique.jpg")).thenReturn("unique.jpg");

        Images image = new Images();
        when(imagesRepository.save(image)).thenReturn(image);

        Images saved = imagesService.saveImg(file, image);

        assertThat(saved.getImageName()).isEqualTo("unique.jpg");
        verify(imageStorage).saveImage(file, "unique.jpg");
        verify(imagesRepository).save(image);
    }

    private static byte[] validImageBytes() throws IOException {
        BufferedImage image = new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    @Test
    void updatesFlagOfExistingImage() {
        Images image = new Images();
        image.setId(10L);
        image.setFlag(false);
        when(imagesRepository.findById(10L)).thenReturn(Optional.of(image));

        imagesService.updateImageFlag(10L, true);

        assertThat(image.isFlag()).isTrue();
        verify(imagesRepository).save(image);
    }

    @Test
    void rejectsUnknownImage() {
        when(imagesRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> imagesService.updateImageFlag(99L, true))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }
}
