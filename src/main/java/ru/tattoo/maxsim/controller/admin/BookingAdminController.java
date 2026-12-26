package ru.tattoo.maxsim.controller.admin;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import ru.tattoo.maxsim.model.BookingStatus;
import ru.tattoo.maxsim.service.interf.BookingService;

@Controller
@RequiredArgsConstructor
@RequestMapping("/admin/bookings")
public class BookingAdminController {

    private final BookingService bookingService;

    @GetMapping({"", "/"})
    public String bookings(@RequestParam(required = false) BookingStatus status, Model model) {
        populate(model, status);
        return "fragment-admin/bookings::bookings";
    }

    @PostMapping("/{id}/status")
    public String updateStatus(@PathVariable long id,
                               @RequestParam BookingStatus status,
                               @RequestParam(required = false) String adminComment,
                               Model model) {
        bookingService.updateStatus(id, status, adminComment);
        populate(model, null);
        return "fragment-admin/bookings::bookings";
    }

    private void populate(Model model, BookingStatus selected) {
        model.addAttribute("bookings", bookingService.findForAdmin(selected));
        model.addAttribute("statuses", BookingStatus.values());
        model.addAttribute("selectedStatus", selected);
    }
}
