package ru.tattoo.maxsim.controller.client;

import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import ru.tattoo.maxsim.model.DTO.UserDTO;
import ru.tattoo.maxsim.service.LkModelService;
import ru.tattoo.maxsim.service.interf.UserService;

import java.io.IOException;
import java.security.Principal;

@Slf4j
@Controller
public class LkProfileController {

    private static final long MAX_AVATAR_SIZE = 10L * 1024 * 1024;

    private final LkModelService modelService;
    private final UserService userService;

    public LkProfileController(LkModelService modelService, UserService userService) {
        this.modelService = modelService;
        this.userService = userService;
    }

    @GetMapping("/profile-editing")
    public String loadProfileEditForm(Model model, Principal principal) {
        modelService.addProfile(model, principal);
        return "fragment-lk::profile-editing";
    }

    @PostMapping("/lk/update/profile")
    public String updateProfile(@Valid @ModelAttribute("UserDTO") UserDTO userDTO,
                                BindingResult bindingResult,
                                Model model,
                                Principal principal,
                                @RequestParam(value = "fragment", required = false) String fragmentName,
                                @RequestParam(value = "password", required = false) String password,
                                @RequestParam(value = "confirm-password", required = false) String confirmPassword) {
        log.info("Обновление профиля для пользователя: {}", principal.getName());
        log.debug("UserDTO: login={}, email={}", userDTO.getLogin(), userDTO.getEmail());

        if (bindingResult.hasErrors()) {
            return profileError(model, principal, validationMessage(bindingResult));
        }

        if (password != null && !password.trim().isEmpty()) {
            if (password.length() < 6) {
                return profileError(model, principal, "Пароль должен содержать минимум 6 символов");
            }
            if (!password.equals(confirmPassword)) {
                return profileError(model, principal, "Пароли не совпадают");
            }
        }

        try {
            userService.updateUserProfile(userDTO, principal.getName(), password, confirmPassword);
            model.addAttribute("UserDTO", userService.findByLogin(userDTO.getLogin()));
            modelService.addTattooForm(model);
            modelService.addPublicGallery(model);
            return "lk::" + fragmentName;
        } catch (IllegalArgumentException ex) {
            log.error("Ошибка валидации при обновлении профиля: {}", ex.getMessage());
            model.addAttribute("error", ex.getMessage());
            return "fragments/modals/message :: message-body";
        } catch (Exception ex) {
            log.error("Ошибка при обновлении профиля", ex);
            model.addAttribute("error", "Не удалось обновить профиль");
            return "fragments/modals/message :: message-body";
        }
    }

    @PostMapping("/lk/update/avatar")
    public String uploadUserAvatar(@RequestParam("file") MultipartFile fileImport,
                                   Model model,
                                   @RequestParam(value = "fragment", required = false) String fragmentName,
                                   Principal principal) throws IOException {
        if (fileImport.getSize() > MAX_AVATAR_SIZE) {
            model.addAttribute("error", "Размер файла не должен превышать 10MB");
            return "fragments/modals/message :: message-body";
        }

        userService.updateUserAvatar(fileImport, principal);
        modelService.addTattooForm(model, principal);
        return "lk::" + fragmentName;
    }

    private String profileError(Model model, Principal principal, String message) {
        modelService.addProfile(model, principal);
        model.addAttribute("error", message);
        model.addAttribute("message", null);
        return "fragment-lk::profile-editing";
    }

    private String validationMessage(BindingResult bindingResult) {
        StringBuilder message = new StringBuilder();
        bindingResult.getAllErrors().forEach(error -> {
            if (message.length() > 0) {
                message.append("; ");
            }
            message.append(error.getDefaultMessage());
        });
        return message.toString();
    }
}
