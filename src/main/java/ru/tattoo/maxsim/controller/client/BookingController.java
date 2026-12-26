package ru.tattoo.maxsim.controller.client;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.tattoo.maxsim.exceptions.BookingConflictException;
import ru.tattoo.maxsim.exceptions.ValidationException;
import ru.tattoo.maxsim.model.BookingForm;
import ru.tattoo.maxsim.model.DTO.BookingSlot;
import ru.tattoo.maxsim.repository.UserRepository;
import ru.tattoo.maxsim.service.interf.BookingCatalogService;
import ru.tattoo.maxsim.service.interf.BookingScheduleService;
import ru.tattoo.maxsim.service.interf.BookingService;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;

@Controller
@RequiredArgsConstructor
public class BookingController {

    private final BookingCatalogService catalogService;
    private final BookingScheduleService scheduleService;
    private final BookingService bookingService;
    private final UserRepository userRepository;

    @GetMapping("/booking")
    public String page(Model model, Principal principal) {
        BookingForm form = new BookingForm();
        if (principal != null) {
            userRepository.findByLogin(principal.getName()).ifPresent(user -> {
                form.setClientName(user.getLogin());
                form.setClientEmail(user.getEmail() == null ? "" : user.getEmail());
            });
        }
        model.addAttribute("bookingForm", form);
        addFormData(model);
        return "booking";
    }

    @GetMapping("/booking/slots")
    @ResponseBody
    public List<BookingSlot> slots(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                   @RequestParam long serviceId) {
        return scheduleService.availableSlots(date, serviceId);
    }

    @PostMapping("/booking")
    public String create(@Valid @ModelAttribute("bookingForm") BookingForm form,
                         BindingResult bindingResult,
                         Principal principal,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            addFormData(model);
            return "booking";
        }
        try {
            bookingService.create(form, principal == null ? null : principal.getName());
        } catch (BookingConflictException | ValidationException e) {
            bindingResult.reject("booking.error", e.getMessage());
            addFormData(model);
            return "booking";
        }
        redirectAttributes.addFlashAttribute("bookingSuccess", true);
        return "redirect:/booking";
    }

    private void addFormData(Model model) {
        model.addAttribute("services", catalogService.activeServices());
    }
}
