package ru.tattoo.maxsim.controller;


import jakarta.servlet.http.HttpServletRequest;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import lombok.RequiredArgsConstructor;
import ru.tattoo.maxsim.model.DTO.SiteChrome;
import ru.tattoo.maxsim.service.SiteChromeService;

/**
 * Глобальные атрибуты модели (футер) для контроллеров приложения.
 * Ограничено пакетом controller: иначе advice срабатывает и на /actuator/**,
 * дергает БД на каждый health-check и ломает проверку живости.
 */
@ControllerAdvice(basePackages = "ru.tattoo.maxsim.controller")
@RequiredArgsConstructor
public class GlobalController {

    private final SiteChromeService siteChromeService;

    @ModelAttribute
    public void addGlobalData(Model model) {
        SiteChrome chrome = siteChromeService.load();
        model.addAttribute("contactInfo", chrome.contactInfo());
        model.addAttribute("setting", chrome.settings());
    }

    @ModelAttribute("servletPath")
    public String getRequestServletPath(HttpServletRequest request) {
        return request.getServletPath();
    }
}