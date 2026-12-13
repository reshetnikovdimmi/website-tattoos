package ru.tattoo.maxsim.service;

import org.springframework.stereotype.Service;
import org.springframework.ui.Model;
import ru.tattoo.maxsim.model.DTO.GalleryQuery;
import ru.tattoo.maxsim.model.DTO.UserDTO;
import ru.tattoo.maxsim.model.Images;
import ru.tattoo.maxsim.model.ReviewsUser;
import ru.tattoo.maxsim.service.interf.ImagesQueryService;
import ru.tattoo.maxsim.service.interf.UserService;
import ru.tattoo.maxsim.util.PageSize;

import java.security.Principal;

/**
 * Builds the model shared by the personal-cabinet controllers.
 */
@Service
public class LkModelService {

    private static final int PAGE_NUMBER = 0;

    private final UserService userService;
    private final ImagesQueryService imagesService;

    public LkModelService(UserService userService, ImagesQueryService imagesService) {
        this.userService = userService;
        this.imagesService = imagesService;
    }

    public UserDTO currentUser(Principal principal) {
        return userService.findByLogin(principal.getName());
    }

    public void addUser(Model model, Principal principal) {
        model.addAttribute("UserDTO", currentUser(principal));
    }

    public void addTattooForm(Model model, Principal principal) {
        model.addAttribute("userTattoo", new Images());
        addUser(model, principal);
    }

    public void addTattooForm(Model model) {
        model.addAttribute("userTattoo", new Images());
    }

    public void addReviewForm(Model model) {
        model.addAttribute("reviewsEntity", new ReviewsUser());
    }

    public void addProfile(Model model, Principal principal) {
        addTattooForm(model, principal);
        model.addAttribute("gallery", imagesService.getGalleryPage(
                GalleryQuery.of(PAGE_NUMBER, PageSize.IMG_9.getPageSize(), null), null));
    }

    public void addPublicGallery(Model model) {
        model.addAttribute("gallery", imagesService.getGalleryPage(
                GalleryQuery.of(PAGE_NUMBER, PageSize.IMG_9.getPageSize(), null), null));
    }
}
