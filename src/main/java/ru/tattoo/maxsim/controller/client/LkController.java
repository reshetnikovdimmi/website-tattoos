package ru.tattoo.maxsim.controller.client;

import ru.tattoo.maxsim.model.DTO.GalleryQuery;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import ru.tattoo.maxsim.model.DTO.UserDTO;
import ru.tattoo.maxsim.model.Images;
import ru.tattoo.maxsim.model.ReviewsUser;
import ru.tattoo.maxsim.model.User;
import ru.tattoo.maxsim.service.interf.ImagesCommandService;
import ru.tattoo.maxsim.service.interf.ImagesQueryService;
import ru.tattoo.maxsim.service.interf.ReviewService;
import ru.tattoo.maxsim.service.interf.UserService;
import ru.tattoo.maxsim.storage.ImageStorage;
import ru.tattoo.maxsim.util.PageSize;

import java.io.IOException;
import java.security.Principal;
import java.text.ParseException;
import java.util.Date;

@Slf4j
@Controller
@Validated
public class LkController {

    @Autowired
    private ImagesQueryService imagesService;

    @Autowired
    private ImagesCommandService imagesCommandService;

    @Autowired
    private ImageStorage imageStorage;

    private static final long MAX_REVIEW_IMAGE_SIZE = 5L * 1024 * 1024;
    private static final long MAX_TATTOO_IMAGE_SIZE = 10L * 1024 * 1024;

    @Autowired
    private UserService userService;

    @Autowired
    private ReviewService reviewService;

    private static final int PAGE_NUMBER = 0;

    /**
     * Загружает личную страницу пользователя.
     */
    @GetMapping("/lk")
    public String loadPersonalPage(Model model, Principal principal) {
        model.addAttribute("userTattoo", new Images());
        loadUserDataIntoModel(model, principal); // Извлекаем данные пользователя
        model.addAttribute("gallery", imagesService.getGalleryPage(GalleryQuery.of(PAGE_NUMBER, PageSize.IMG_9.getPageSize(), null), null));
        return "lk";
    }

    /**
     * Загружает фрагмент с информацией о пользователе.
     */
    @GetMapping("/user-info")
    public String loadUserInfoFragment(Model model, Principal principal) {
        loadUserDataIntoModel(model, principal); // Извлекаем данные пользователя
        model.addAttribute("reviewsEntity", new ReviewsUser());
        return "fragment-lk::review-fragment";
    }

    /**
     * Сохраняет отзыв пользователя.
     */
    @PostMapping("/lk/reviews/import")
    public String saveUserReview(@RequestParam(value = "file", required = false) MultipartFile fileImport,
                                 @Valid @ModelAttribute("reviewsEntity") ReviewsUser object,
                                 BindingResult bindingResult,
                                 @RequestParam(value = "fragment", required = false) String fragmentName,
                                 Model model, Principal principal) throws IOException, ParseException {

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
            object.setImageName(uploadedImageName);
        }

        object.setUserName(principal.getName());
        object.setDate(new Date());
        try {
            reviewService.create(object);
        } catch (RuntimeException ex) {
            deleteReviewImageQuietly(uploadedImageName);
            throw ex;
        }

        loadUserDataIntoModel(model, principal);
        model.addAttribute("reviewsEntity", new ReviewsUser());
        return "fragment-lk::" + (fragmentName != null ? fragmentName : "review-fragment");
    }

    private String reviewFormError(Model model, Principal principal, String message) {
        loadUserDataIntoModel(model, principal);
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

    /**
     * Загружает новое тату пользователя.
     */
    @PostMapping("/lk/import/tattoos")
    public String uploadUserTattoo(@RequestParam("file") MultipartFile fileImport,
                                   @ModelAttribute("userTattoo") Images object,
                                   @RequestParam(value = "fragment", required = false) String fragmentName,
                                   Model model,
                                   Principal principal) throws IOException, ParseException {
        if (fileImport.getSize() > MAX_TATTOO_IMAGE_SIZE) {
            model.addAttribute("error", "Размер файла не должен превышать 10MB");
            return "fragments/modals/message :: message-body";
        }
        object.setUserName(principal.getName());
        imagesCommandService.saveImg(fileImport, object); // Сохраняем изображение
        loadUserDataIntoModel(model, principal);                     // Обновляем данные пользователя
        model.addAttribute("userTattoo", new Images());
        return "fragment-lk::"+fragmentName;
    }

    /**
     * Загружает форму редактирования профиля.
     */
    @GetMapping("/profile-editing")
    public String loadProfileEditForm(Model model, Principal principal) {
        loadUserDataIntoModel(model, principal); // Извлекаем данные пользователя
        return "fragment-lk::profile-editing";
    }

    @PostMapping("/lk/update/profile")
    public String updateProfile(@Valid @ModelAttribute("UserDTO") UserDTO userDTO,
                                BindingResult bindingResult,
                                Model model,
                                Principal principal,
                                @RequestParam(value = "fragment", required = false) String fragmentName,
                                @Valid @RequestParam(value = "password", required = false) String password,
                                @Valid @RequestParam(value = "confirm-password", required = false) String confirmPassword) {

        log.info("Обновление профиля для пользователя: {}", principal.getName());
        log.debug("UserDTO: login={}, email={}", userDTO.getLogin(), userDTO.getEmail());

        // Проверяем валидацию
        if (bindingResult.hasErrors()) {
            log.error("Ошибки валидации: {}", bindingResult.getAllErrors());

            // Собираем все ошибки в одно сообщение
            StringBuilder errorMessage = new StringBuilder();
            bindingResult.getAllErrors().forEach(error -> {
                if (errorMessage.length() > 0) errorMessage.append("; ");
                errorMessage.append(error.getDefaultMessage());
            });

            loadUserDataIntoModel(model, principal);
            model.addAttribute("userTattoo", new Images());
            model.addAttribute("gallery", imagesService.getGalleryPage(GalleryQuery.of(0, PageSize.IMG_9.getPageSize(), null), null));
            model.addAttribute("error", errorMessage.toString());
            model.addAttribute("message", null);

            return "fragment-lk::profile-editing";
        }

        // Проверка пароля
        if (password != null && !password.trim().isEmpty()) {
            if (password.length() < 6) {
                loadUserDataIntoModel(model, principal);
                model.addAttribute("userTattoo", new Images());
                model.addAttribute("gallery", imagesService.getGalleryPage(GalleryQuery.of(0, PageSize.IMG_9.getPageSize(), null), null));
                model.addAttribute("error", "Пароль должен содержать минимум 6 символов");
                model.addAttribute("message", null);
                return "fragment-lk::profile-editing";
            }

            if (!password.equals(confirmPassword)) {
                loadUserDataIntoModel(model, principal);
                model.addAttribute("userTattoo", new Images());
                model.addAttribute("gallery", imagesService.getGalleryPage(GalleryQuery.of(0, PageSize.IMG_9.getPageSize(), null), null));
                model.addAttribute("error", "Пароли не совпадают");
                model.addAttribute("message", null);
                return "fragment-lk::profile-editing";
            }
        }

        try {
            // Обновляем данные пользователя
            userService.updateUserProfile(userDTO, principal.getName(), password, confirmPassword);

            // Загружаем обновленные данные в модель по новому логину
            String newLogin = userDTO.getLogin();
            model.addAttribute("UserDTO", userService.findByLogin(newLogin));
            model.addAttribute("userTattoo", new Images());
            model.addAttribute("gallery", imagesService.getGalleryPage(GalleryQuery.of(0, PageSize.IMG_9.getPageSize(), null), null));

            return "lk::" + fragmentName;

        } catch (IllegalArgumentException e) {
            log.error("Ошибка валидации при обновлении профиля: {}", e.getMessage());

            model.addAttribute("error", e.getMessage());

            return "fragments/modals/message :: message-body";

        } catch (Exception e) {
            log.error("Ошибка при обновлении профиля", e);
            model.addAttribute("error", "Не удалось обновить профиль");
            return "fragments/modals/message :: message-body";
        }
    }


    /**
     * Загружает галерею татуировок пользователя.
     */
    @GetMapping("/user-tattoos")
    public String loadUserTattoos(Model model, Principal principal) {
        model.addAttribute("userTattoo", new Images());
        loadUserDataIntoModel(model, principal); // Извлекаем данные пользователя
        return "fragment-lk::first-fragment";
    }

    /**
     * Удаляет татуировку текущего пользователя.
     */
    @PostMapping("/lk/tattoos/delete/{id}")
    public String deleteUserTattoo(@PathVariable("id") Long id,
                                   Model model,
                                   Principal principal) throws IOException {
        Images tattoo = imagesCommandService.findById(id);
        if (tattoo == null || principal == null || !principal.getName().equals(tattoo.getUserName())) {
            throw new AccessDeniedException("Нельзя удалить чужую татуировку");
        }

        imagesCommandService.deleteById(id);
        loadUserDataIntoModel(model, principal);
        model.addAttribute("userTattoo", new Images());
        return "fragment-lk::first-fragment";
    }

    /**
     * Удаляет отзыв текущего пользователя.
     */
    @PostMapping("/lk/reviews/delete/{id}")
    public String deleteUserReview(@PathVariable("id") Long id,
                                   Model model,
                                   Principal principal) throws IOException {
        ReviewsUser review = reviewService.findById(id);
        if (review == null || principal == null || !principal.getName().equals(review.getUserName())) {
            throw new AccessDeniedException("Нельзя удалить чужой отзыв");
        }

        reviewService.deleteById(id);
        loadUserDataIntoModel(model, principal);
        model.addAttribute("reviewsEntity", new ReviewsUser());
        return "fragment-lk::review-fragment";
    }

    /**
     * Загружает аватар пользователя.
     */
    @PostMapping("/lk/update/avatar")
    public String uploadUserAvatar(@RequestParam("file") MultipartFile fileImport,
                                   Model model,
                                   @RequestParam(value = "fragment", required = false) String fragmentName,
                                   Principal principal) throws IOException, ParseException {

        // Проверка размера файла (максимум 10MB)
        long maxSize = 10 * 1024 * 1024; // 10 MB
        if (fileImport.getSize() > maxSize) {
            model.addAttribute("error", "Размер файла не должен превышать 10MB");
            return "fragments/modals/message :: message-body";
        }

        userService.updateUserAvatar(fileImport, principal); // Сохраняем новый аватар
        loadUserDataIntoModel(model, principal);       // Обновляем данные пользователя
        model.addAttribute("userTattoo", new Images());
        return "lk::"+fragmentName;
    }

    /**
     * Загружает данные пользователя в модель.
     */
    private void loadUserDataIntoModel(Model model, Principal principal) {
        model.addAttribute("UserDTO", userService.findByLogin(principal.getName()));
    }

    /**
     * Загружает галерею пользователя в модель.
     */
    private void loadUserGallery(Model model, Principal principal, int number, int page) {
        model.addAttribute("gallery", imagesService.getGalleryPage(GalleryQuery.of(page, number, null),
                principal != null ? principal.getName() : null));
    }

    /**
     * Загружает галерею пользователя в модель (используется в личной странице).
     */
    private void loadUserGallery(Model model, Principal principal) {
        loadUserGallery(model, principal, PageSize.IMG_9.getPageSize(), PAGE_NUMBER);
    }
}
