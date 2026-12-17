package ru.tattoo.maxsim.controller.client;

import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import ru.tattoo.maxsim.model.ReviewsUser;
import ru.tattoo.maxsim.service.ImageVariantService;
import ru.tattoo.maxsim.service.LkModelService;
import ru.tattoo.maxsim.service.interf.ImagesQueryService;
import ru.tattoo.maxsim.service.interf.ReviewService;
import ru.tattoo.maxsim.storage.ImageStorage;

import java.io.IOException;
import java.security.Principal;
import java.util.Date;

@Slf4j
@Controller
public class LkReviewController {

    private static final long MAX_REVIEW_IMAGE_SIZE = 5L * 1024 * 1024;

    private final LkModelService modelService;
    private final ReviewService reviewService;
    private final ImagesQueryService imagesService;
    private final ImageStorage imageStorage;
    private final ImageVariantService imageVariantService;

    public LkReviewController(LkModelService modelService,
                              ReviewService reviewService,
                              ImagesQueryService imagesService,
                              ImageStorage imageStorage,
                              ImageVariantService imageVariantService) {
        this.modelService = modelService;
        this.reviewService = reviewService;
        this.imagesService = imagesService;
        this.imageStorage = imageStorage;
        this.imageVariantService = imageVariantService;
    }

    @PostMapping("/lk/reviews/import")
    public String saveUserReview(@RequestParam(value = "file", required = false) MultipartFile fileImport,
                                 @Valid @ModelAttribute("reviewsEntity") ReviewsUser object,
                                 BindingResult bindingResult,
                                 @RequestParam(value = "fragment", required = false) String fragmentName,
                                 Model model, Principal principal) throws IOException {
        if (bindingResult.hasErrors()) {
            return reviewFormError(model, principal,
                    bindingResult.getAllErrors().get(0).getDefaultMessage());
        }

        String uploadedImageName = null;
        if (fileImport != null && !fileImport.isEmpty()) {
            if (fileImport.getSize() > MAX_REVIEW_IMAGE_SIZE) {
                return reviewFormError(model, principal, "Фото отзыва не должно превышать 5MB");
            }
            if (fileImport.getContentType() == null
                    || !fileImport.getContentType().startsWith("image/")) {
                return reviewFormError(model, principal, "Можно загрузить только изображение");
            }

            log.info("Загрузка фото отзыва: '{}', {} байт",
                    fileImport.getOriginalFilename(), fileImport.getSize());
            String fileName = imageStorage.generateUniqueFileName(fileImport.getOriginalFilename());
            uploadedImageName = imageStorage.saveImage(fileImport, fileName);
            imageVariantService.generateVariants(fileImport, uploadedImageName);
            object.setImageName(uploadedImageName);
        }

        object.setDate(new Date());
        try {
            reviewService.create(object);
        } catch (RuntimeException ex) {
            deleteReviewImageQuietly(uploadedImageName);
            throw ex;
        }

        modelService.addUser(model, principal);
        modelService.addReviewForm(model);
        return "fragment-lk::" + (fragmentName != null ? fragmentName : "review-fragment");
    }

    @PostMapping("/lk/reviews/delete/{id}")
    public String deleteUserReview(@PathVariable("id") Long id,
                                   Model model,
                                   Principal principal) throws IOException {
        ReviewsUser review = reviewService.findById(id);
        if (review == null || principal == null || !principal.getName().equals(review.getUserName())) {
            throw new AccessDeniedException("Нельзя удалить чужой отзыв");
        }

        String imageName = review.getImageName();
        reviewService.deleteById(id);

        if (imageName != null && !imageName.isBlank()
                && !imagesService.existsByImageName(imageName)) {
            deleteReviewImageQuietly(imageName);
        }

        modelService.addUser(model, principal);
        modelService.addReviewForm(model);
        return "fragment-lk::review-fragment";
    }

    private String reviewFormError(Model model, Principal principal, String message) {
        modelService.addUser(model, principal);
        model.addAttribute("error", message);
        return "fragment-lk::review-fragment";
    }

    private void deleteReviewImageQuietly(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return;
        }
        try {
            imageStorage.deleteImage(fileName);
        } catch (IOException ex) {
            log.warn("Не удалось удалить фото отзыва {}: {}", fileName, ex.getMessage());
        }
    }
}
