package ru.tattoo.maxsim.controller.client;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import ru.tattoo.maxsim.model.WorkSchedule;
import ru.tattoo.maxsim.service.interf.BookingScheduleService;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequiredArgsConstructor
public class LkScheduleController {

    private final BookingScheduleService scheduleService;

    @GetMapping("/lk/schedule")
    public String schedule(Model model) {
        List<WorkSchedule> schedules = scheduleService.allSchedules();
        Map<Integer, WorkSchedule> byDay = new LinkedHashMap<>();
        schedules.forEach(s -> byDay.put(s.getDayOfWeek(), s));
        model.addAttribute("schedules", schedules);
        model.addAttribute("schedulesByDay", byDay);
        return "fragment-lk::schedule-fragment";
    }
}
