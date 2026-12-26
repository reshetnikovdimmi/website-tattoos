package ru.tattoo.maxsim.controller.client;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import ru.tattoo.maxsim.service.interf.BookingService;

import java.security.Principal;

@Controller
@RequiredArgsConstructor
public class LkBookingController {

    private final BookingService bookingService;

    @GetMapping("/lk/bookings")
    public String page(Model model, Principal principal) {
        model.addAttribute("bookings", bookingService.findByUser(principal.getName()));
        return "fragment-lk::bookings-fragment";
    }

    @PostMapping("/lk/bookings/{id}/cancel")
    public String cancel(@PathVariable long id, Principal principal) {
        bookingService.cancelByUser(id, principal.getName());
        return "redirect:/lk?tab=bookings";
    }
}
