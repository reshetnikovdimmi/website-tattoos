package ru.tattoo.maxsim.controller.admin;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.bind.annotation.*;
import ru.tattoo.maxsim.model.BookingForm;
import ru.tattoo.maxsim.model.BookingStatus;
import ru.tattoo.maxsim.model.WorkSchedule;
import ru.tattoo.maxsim.repository.UserRepository;
import ru.tattoo.maxsim.exceptions.BookingConflictException;
import ru.tattoo.maxsim.exceptions.ValidationException;
import ru.tattoo.maxsim.service.interf.BookingCatalogService;
import ru.tattoo.maxsim.service.interf.BookingScheduleService;
import ru.tattoo.maxsim.service.interf.BookingService;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequiredArgsConstructor
@RequestMapping("/admin/schedule")
public class BookingScheduleAdminController {

    private final BookingScheduleService scheduleService;
    private final BookingService bookingService;
    private final BookingCatalogService catalogService;
    private final UserRepository userRepository;
    private final Clock clock;

    @GetMapping({"", "/"})
    public String schedule(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate week,
                           Model model) {
        populate(model, week);
        return "fragment-admin/schedule::schedule";
    }

    @PostMapping("/save")
    public String save(@RequestParam int dayOfWeek,
                       @RequestParam @DateTimeFormat(pattern = "HH:mm") LocalTime startTime,
                       @RequestParam @DateTimeFormat(pattern = "HH:mm") LocalTime endTime,
                       @RequestParam(defaultValue = "false") boolean active,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate week,
                       Model model) {
        scheduleService.saveSchedule(dayOfWeek, startTime, endTime, active);
        populate(model, week);
        return "fragment-admin/schedule::schedule";
    }

    @PostMapping("/bookings/create")
    public String createBooking(@Valid @ModelAttribute("bookingForm") BookingForm form,
                                BindingResult bindingResult,
                                @RequestParam(required = false) String login,
                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate week,
                                Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("bookingError", "Проверьте заполнение полей");
        } else {
            try {
                bookingService.create(form, (login == null || login.isBlank()) ? null : login);
                model.addAttribute("bookingSuccess", "Запись создана");
            } catch (BookingConflictException | ValidationException e) {
                model.addAttribute("bookingError", e.getMessage());
            }
        }
        populate(model, week);
        return "fragment-admin/schedule::schedule";
    }

    @PostMapping("/bookings/{id}/status")
    public String updateBookingStatus(@PathVariable long id,
                                      @RequestParam BookingStatus status,
                                      @RequestParam(required = false) String adminComment,
                                      @RequestParam(required = false) Integer durationMinutes,
                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate week,
                                      Model model) {
        if (durationMinutes != null) {
            bookingService.updateDuration(id, durationMinutes);
        }
        bookingService.updateStatus(id, status, adminComment);
        populate(model, week);
        return "fragment-admin/schedule::schedule";
    }

    @PostMapping("/bookings/{id}/delete")
    public String deleteBooking(@PathVariable long id,
                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate week,
                                Model model) {
        bookingService.delete(id);
        populate(model, week);
        return "fragment-admin/schedule::schedule";
    }

    private void populate(Model model, LocalDate week) {
        LocalDate today = LocalDate.now(clock);
        LocalDate monday = (week == null ? today : week)
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        List<LocalDate> dates = java.util.stream.IntStream.range(0, 7)
                .mapToObj(monday::plusDays).toList();
        Map<Integer, WorkSchedule> byDay = new LinkedHashMap<>();
        scheduleService.allSchedules().forEach(s -> byDay.put(s.getDayOfWeek(), s));
        List<WorkSchedule> weekSchedules = new java.util.ArrayList<>();
        for (int day = 1; day <= 7; day++) {
            WorkSchedule existing = byDay.get(day);
            weekSchedules.add(existing != null ? existing
                    : new WorkSchedule(null, day, LocalTime.of(10, 0), LocalTime.of(20, 0), true));
        }
        model.addAttribute("schedulesByDay", byDay);
        model.addAttribute("weekSchedules", weekSchedules);
        model.addAttribute("weekStart", monday);
        model.addAttribute("weekDates", dates);
        model.addAttribute("prevWeek", monday.minusWeeks(1));
        model.addAttribute("nextWeek", monday.plusWeeks(1));
        model.addAttribute("dayNames", List.of("ПН", "ВТ", "СР", "ЧТ", "ПТ", "СБ", "ВС"));
        model.addAttribute("rows", scheduleService.weekTimetable(monday));
        model.addAttribute("statuses", BookingStatus.values());
        model.addAttribute("users", userRepository.findAll());
        model.addAttribute("services", catalogService.activeServices());
    }
}
