package ru.tattoo.maxsim.controller.client;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import ru.tattoo.maxsim.exceptions.BookingConflictException;
import ru.tattoo.maxsim.exceptions.ValidationException;
import ru.tattoo.maxsim.model.BookingForm;
import ru.tattoo.maxsim.model.WorkSchedule;
import ru.tattoo.maxsim.repository.UserRepository;
import ru.tattoo.maxsim.service.interf.BookingCatalogService;
import ru.tattoo.maxsim.service.interf.BookingScheduleService;
import ru.tattoo.maxsim.service.interf.BookingService;

import java.security.Principal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequiredArgsConstructor
public class LkScheduleController {

    private final BookingScheduleService scheduleService;
    private final BookingCatalogService catalogService;
    private final BookingService bookingService;
    private final UserRepository userRepository;
    private final Clock clock;

    @GetMapping("/lk/schedule")
    public String schedule(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate week,
                           Model model, Principal principal) {
        populate(model, week, principal);
        return "fragment-lk::schedule-fragment";
    }

    @PostMapping("/lk/schedule/book")
    public String book(@Valid @ModelAttribute("bookingForm") BookingForm form,
                       BindingResult bindingResult,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate week,
                       Model model, Principal principal) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("bookingError", "Проверьте заполнение полей");
        } else {
            try {
                bookingService.create(form, principal == null ? null : principal.getName());
                model.addAttribute("bookingSuccess", "Вы записаны. Мы свяжемся с вами для подтверждения.");
            } catch (BookingConflictException | ValidationException e) {
                model.addAttribute("bookingError", e.getMessage());
            }
        }
        populate(model, week, principal);
        return "fragment-lk::schedule-fragment";
    }

    private void populate(Model model, LocalDate week, Principal principal) {
        LocalDate today = LocalDate.now(clock);
        LocalDate monday = (week == null ? today : week)
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        List<LocalDate> dates = java.util.stream.IntStream.range(0, 7)
                .mapToObj(monday::plusDays).toList();
        model.addAttribute("weekStart", monday);
        model.addAttribute("weekDates", dates);
        model.addAttribute("prevWeek", monday.minusWeeks(1));
        model.addAttribute("nextWeek", monday.plusWeeks(1));
        model.addAttribute("dayNames", List.of("ПН", "ВТ", "СР", "ЧТ", "ПТ", "СБ", "ВС"));
        model.addAttribute("rows", scheduleService.weekTimetable(monday));
        model.addAttribute("services", catalogService.activeServices());
        if (!model.containsAttribute("bookingForm")) {
            BookingForm form = new BookingForm();
            if (principal != null) {
                userRepository.findByLogin(principal.getName()).ifPresent(user -> {
                    form.setClientName(user.getLogin());
                    form.setClientEmail(user.getEmail() == null ? "" : user.getEmail());
                });
            }
            model.addAttribute("bookingForm", form);
        }
        Map<Integer, WorkSchedule> byDay = new LinkedHashMap<>();
        scheduleService.allSchedules().forEach(s -> byDay.put(s.getDayOfWeek(), s));
        model.addAttribute("schedulesByDay", byDay);
    }
}
