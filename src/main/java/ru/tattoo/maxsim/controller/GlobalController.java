package ru.tattoo.maxsim.controller;


import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import lombok.RequiredArgsConstructor;
import ru.tattoo.maxsim.model.DTO.SiteChrome;
import ru.tattoo.maxsim.service.SeoMeta;
import ru.tattoo.maxsim.service.SiteChromeService;
import ru.tattoo.maxsim.model.ClassesSection;
import ru.tattoo.maxsim.service.interf.ClassesSectionService;

import java.util.List;

/**
 * Глобальные атрибуты модели (футер) для контроллеров приложения.
 * Ограничено пакетом controller: иначе advice срабатывает и на /actuator/**,
 * дергает БД на каждый health-check и ломает проверку живости.
 */
@ControllerAdvice(basePackages = "ru.tattoo.maxsim.controller")
@RequiredArgsConstructor
public class GlobalController {

    private final SiteChromeService siteChromeService;
    private final ObjectProvider<ClassesSectionService> classesSectionServiceProvider;

    @Value("${app.site.base-url:https://r1-tattoo.ru}")
    private String siteBaseUrl;

    @ModelAttribute
    public void addGlobalData(Model model, HttpServletRequest request) {
        SiteChrome chrome = siteChromeService.load();
        model.addAttribute("contactInfo", chrome.contactInfo());
        model.addAttribute("setting", chrome.settings());
        ClassesSectionService classesService = classesSectionServiceProvider.getIfAvailable();
        List<ClassesSection> footerStyles = classesService == null
                ? List.of()
                : classesService.findAll().stream()
                    .filter(section -> "container-fluid".equals(section.getCategoryTitle()))
                    .toList();
        model.addAttribute("footerStyles", footerStyles);
        model.addAttribute("seo", SeoMeta.from(request.getRequestURI(), chrome, siteBaseUrl));
    }

    @ModelAttribute("servletPath")
    public String getRequestServletPath(HttpServletRequest request) {
        return request.getServletPath();
    }
}