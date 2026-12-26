package ru.tattoo.maxsim.controller.admin;

import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import ru.tattoo.maxsim.model.WorkSchedule;
import ru.tattoo.maxsim.service.interf.BookingScheduleService;

import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Controller
@RequiredArgsConstructor
@RequestMapping("/admin/schedule")
public class BookingScheduleAdminController {

    private final BookingScheduleService scheduleService;

    @GetMapping({"", "/"})
    public String schedule(Model model) {
        populate(model);
        return "fragment-admin/schedule::schedule";
    }

    @PostMapping("/save")
    public String save(@RequestParam int dayOfWeek,
                       @RequestParam @DateTimeFormat(pattern = "HH:mm") LocalTime startTime,
                       @RequestParam @DateTimeFormat(pattern = "HH:mm") LocalTime endTime,
                       @RequestParam(defaultValue = "false") boolean active,
                       Model model) {
        scheduleService.saveSchedule(dayOfWeek, startTime, endTime, active);
        populate(model);
        return "fragment-admin/schedule::schedule";
    }

    private void populate(Model model) {
        Map<Integer, WorkSchedule> byDay = new LinkedHashMap<>();
        scheduleService.allSchedules().forEach(s -> byDay.put(s.getDayOfWeek(), s));
        model.addAttribute("schedulesByDay", byDay);
    }
}
