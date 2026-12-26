package ru.tattoo.maxsim.controller.admin;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import ru.tattoo.maxsim.model.BookingServiceItem;
import ru.tattoo.maxsim.service.interf.BookingCatalogService;

@Controller
@RequiredArgsConstructor
@RequestMapping("/admin/booking-services")
public class BookingCatalogAdminController {

    private final BookingCatalogService catalogService;

    @GetMapping({"", "/"})
    public String services(Model model) {
        populate(model);
        return "fragment-admin/booking-services::services";
    }

    @PostMapping("/save")
    public String save(@ModelAttribute BookingServiceItem item, Model model) {
        if (item.getId() == null) {
            item.setActive(true);
        }
        catalogService.save(item);
        populate(model);
        return "fragment-admin/booking-services::services";
    }

    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable long id, @RequestParam boolean active, Model model) {
        catalogService.setActive(id, active);
        populate(model);
        return "fragment-admin/booking-services::services";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable long id, Model model) {
        catalogService.delete(id);
        populate(model);
        return "fragment-admin/booking-services::services";
    }

    private void populate(Model model) {
        model.addAttribute("services", catalogService.allServices());
        model.addAttribute("serviceForm", new BookingServiceItem());
    }
}
