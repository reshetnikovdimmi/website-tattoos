package ru.tattoo.maxsim.controller.client;

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import ru.tattoo.maxsim.service.ImageVariantService;
import ru.tattoo.maxsim.storage.Impl.InMemoryImageStorage;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

import static org.assertj.core.api.Assertions.assertThat;

class ImageVariantControllerTest {

    private final InMemoryImageStorage storage = new InMemoryImageStorage();
    private final ImageVariantController controller =
            new ImageVariantController(new ImageVariantService(storage));

    @Test
    void servesResizedImageWithPublicCacheHeader() throws Exception {
        storage.storeBytes(imageBytes(), "original.png");

        ResponseEntity<byte[]> response = controller.variant(480, "jpg", "original.png");

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getHeaders().getContentType().toString()).isEqualTo("image/jpeg");
        assertThat(response.getHeaders().getCacheControl()).contains("public").contains("max-age=31536000");
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(response.getBody()));
        assertThat(image.getWidth()).isEqualTo(480);
    }

    @Test
    void rejectsUnsupportedWidthAndFormat() throws Exception {
        storage.storeBytes(imageBytes(), "original.png");

        assertThat(controller.variant(999, "jpg", "original.png").getStatusCode().value()).isEqualTo(404);
        assertThat(controller.variant(480, "gif", "original.png").getStatusCode().value()).isEqualTo(404);
        assertThat(controller.variant(480, "jpg", "missing.png").getStatusCode().value()).isEqualTo(404);
    }

    private byte[] imageBytes() throws Exception {
        BufferedImage image = new BufferedImage(800, 600, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }
}
