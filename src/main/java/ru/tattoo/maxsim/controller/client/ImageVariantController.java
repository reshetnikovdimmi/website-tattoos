package ru.tattoo.maxsim.controller.client;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import ru.tattoo.maxsim.service.ImageVariantService;

import java.time.Duration;
import java.util.Locale;

@RestController
public class ImageVariantController {

    private final ImageVariantService variantService;

    public ImageVariantController(ImageVariantService variantService) {
        this.variantService = variantService;
    }

    @GetMapping("/images/variants/{width}/{format}/{name:.+}")
    public ResponseEntity<byte[]> variant(@PathVariable int width,
                                          @PathVariable String format,
                                          @PathVariable String name) {
        String normalizedFormat = format.toLowerCase(Locale.ROOT);
        if (!ImageVariantService.WIDTHS.contains(width)
                || !isAllowedFormat(normalizedFormat)
                || (!normalizedFormat.equals("jpg") && !ImageVariantService.supports(normalizedFormat))) {
            return ResponseEntity.notFound().build();
        }
        try {
            byte[] bytes = variantService.variant(name, width, normalizedFormat);
            return ResponseEntity.ok()
                    .contentType(contentType(normalizedFormat))
                    .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic())
                    .body(bytes);
        } catch (Exception ex) {
            return ResponseEntity.notFound().build();
        }
    }

    private boolean isAllowedFormat(String format) {
        return format.equals("jpg") || format.equals("png")
                || format.equals("webp") || format.equals("avif");
    }

    private MediaType contentType(String format) {
        return switch (format) {
            case "png" -> MediaType.IMAGE_PNG;
            case "webp" -> MediaType.parseMediaType("image/webp");
            case "avif" -> MediaType.parseMediaType("image/avif");
            default -> MediaType.IMAGE_JPEG;
        };
    }
}
