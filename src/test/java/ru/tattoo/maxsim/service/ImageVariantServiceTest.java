package ru.tattoo.maxsim.service;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import ru.tattoo.maxsim.storage.Impl.InMemoryImageStorage;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ImageVariantServiceTest {

    private final InMemoryImageStorage storage = new InMemoryImageStorage();
    private final ImageVariantService service = new ImageVariantService(storage);

    @Test
    void generatesResponsiveJpegVariantsOnUpload() throws Exception {
        byte[] image = imageBytes(1600, 900);
        MockMultipartFile file = new MockMultipartFile("file", "photo.png", "image/png", image);

        List<String> variants = service.generateVariants(file, "photo.png");

        assertThat(variants).contains("photo-480.jpg", "photo-960.jpg", "photo-1440.jpg");
        assertThat(storage.listImages()).contains("photo-480.jpg", "photo-960.jpg", "photo-1440.jpg");

        BufferedImage resized = ImageIO.read(new ByteArrayInputStream(storage.getImage("photo-480.jpg")));
        assertThat(resized.getWidth()).isEqualTo(480);
    }

    @Test
    void createsAVariantOnDemandForAnExistingImage() throws Exception {
        storage.storeBytes(imageBytes(1200, 800), "old.png");

        byte[] variant = service.variant("old.png", 480, "jpg");

        BufferedImage image = ImageIO.read(new ByteArrayInputStream(variant));
        assertThat(image.getWidth()).isEqualTo(480);
        assertThat(storage.existsImage("old-480.jpg")).isTrue();
    }

    private byte[] imageBytes(int width, int height) throws Exception {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }
}
