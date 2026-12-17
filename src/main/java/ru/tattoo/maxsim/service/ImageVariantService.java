package ru.tattoo.maxsim.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import ru.tattoo.maxsim.storage.ImageStorage;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Generates responsive image variants. WebP/AVIF are produced only when a matching
 * ImageIO writer is present on the runtime classpath; otherwise the endpoint falls
 * back to the original format and the browser uses the ordinary img fallback.
 */
@Service
@Slf4j
public class ImageVariantService {

    public static final List<Integer> WIDTHS = List.of(480, 960, 1440);

    private final ImageStorage imageStorage;

    public ImageVariantService(ImageStorage imageStorage) {
        this.imageStorage = imageStorage;
    }

    public List<String> generateVariants(MultipartFile file, String originalName) {
        try {
            BufferedImage source = ImageIO.read(new ByteArrayInputStream(file.getBytes()));
            if (source == null) {
                return List.of();
            }
            return generate(source, originalName);
        } catch (IOException | RuntimeException ex) {
            log.warn("Не удалось подготовить варианты изображения {}: {}", originalName, ex.getMessage());
            return List.of();
        }
    }

    public List<String> generate(BufferedImage source, String originalName) throws IOException {
        List<String> created = new ArrayList<>();
        String extension = extension(originalName);
        String baseFormat = formatForExtension(extension);
        List<String> formats = new ArrayList<>();
        if (baseFormat != null) {
            formats.add(baseFormat);
            if (!"jpg".equals(baseFormat)) {
                formats.add("jpg");
            }
        }
        if (supports("webp")) {
            formats.add("webp");
        }
        if (supports("avif")) {
            formats.add("avif");
        }
        if (formats.isEmpty()) {
            return created;
        }

        for (int width : WIDTHS) {
            BufferedImage scaled = resize(source, width);
            for (String format : formats) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                if (!ImageIO.write(toRgbIfNeeded(scaled, format), format, out)) {
                    continue;
                }
                String variantName = variantName(originalName, width, format);
                imageStorage.storeBytes(out.toByteArray(), variantName);
                created.add(variantName);
            }
        }
        return created;
    }

    public byte[] variant(String originalName, int width, String format) throws IOException {
        String variantName = variantName(originalName, width, format);
        if (imageStorage.existsImage(variantName)) {
            return imageStorage.getImage(variantName);
        }
        byte[] original = imageStorage.getImage(originalName);
        BufferedImage source = ImageIO.read(new ByteArrayInputStream(original));
        if (source == null) {
            throw new IOException("Изображение не читается: " + originalName);
        }
        BufferedImage scaled = resize(source, width);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        if (!ImageIO.write(toRgbIfNeeded(scaled, format), format, out)) {
            throw new IOException("Формат не поддерживается: " + format);
        }
        byte[] bytes = out.toByteArray();
        imageStorage.storeBytes(bytes, variantName);
        return bytes;
    }

    private BufferedImage resize(BufferedImage source, int maxWidth) {
        if (source.getWidth() <= maxWidth) {
            return source;
        }
        int height = Math.max(1, (int) Math.round(source.getHeight() * (maxWidth / (double) source.getWidth())));
        BufferedImage target = new BufferedImage(maxWidth, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = target.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        graphics.drawImage(source, 0, 0, maxWidth, height, null);
        graphics.dispose();
        return target;
    }

    private BufferedImage toRgbIfNeeded(BufferedImage image, String format) {
        if ("png".equals(format) || "webp".equals(format) || "avif".equals(format)) {
            return image;
        }
        BufferedImage rgb = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = rgb.createGraphics();
        graphics.drawImage(image, 0, 0, null);
        graphics.dispose();
        return rgb;
    }

    public static boolean supports(String format) {
        return ImageIO.getImageWritersByFormatName(format).hasNext();
    }

    public static String variantName(String originalName, int width, String format) {
        String stem = originalName;
        int dot = originalName.lastIndexOf('.');
        if (dot > 0) {
            stem = originalName.substring(0, dot);
        }
        return stem + "-" + width + "." + format;
    }

    public static List<String> likelyVariantNames(String originalName) {
        List<String> names = new ArrayList<>();
        for (int width : WIDTHS) {
            for (String format : List.of("jpg", "jpeg", "png", "webp", "avif")) {
                names.add(variantName(originalName, width, format));
            }
        }
        return names;
    }

    public static String extension(String name) {
        int dot = name == null ? -1 : name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private String formatForExtension(String extension) {
        return switch (extension) {
            case "jpg", "jpeg" -> "jpg";
            case "png" -> "png";
            default -> null;
        };
    }
}
