package ru.tattoo.maxsim.controller.client;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import ru.tattoo.maxsim.service.LkModelService;
import ru.tattoo.maxsim.service.interf.BookingCatalogService;

import java.util.List;

import java.security.Principal;

@Controller
public class LkPageController {

    private final LkModelService modelService;

    @Autowired(required = false)
    private BookingCatalogService bookingCatalogService;

    public LkPageController(LkModelService modelService) {
        this.modelService = modelService;
    }

    @GetMapping("/lk")
    public String loadPersonalPage(Model model, Principal principal) {
        modelService.addTattooForm(model, principal);
        modelService.addPublicGallery(model);
        model.addAttribute("services", bookingCatalogService == null
                ? List.of() : bookingCatalogService.activeServices());
        return "lk";
    }

    @GetMapping("/user-info")
    public String loadUserInfoFragment(Model model, Principal principal) {
        modelService.addUser(model, principal);
        modelService.addReviewForm(model);
        return "fragment-lk::review-fragment";
    }

    @GetMapping("/user-tattoos")
    public String loadUserTattoos(Model model, Principal principal) {
        modelService.addTattooForm(model, principal);
        return "fragment-lk::first-fragment";
    }
}
