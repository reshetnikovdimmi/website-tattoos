package ru.tattoo.maxsim.controller.admin;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import ru.tattoo.maxsim.controller.CRUDController;
import ru.tattoo.maxsim.model.*;
import ru.tattoo.maxsim.model.DTO.BackupSet;
import ru.tattoo.maxsim.model.DTO.DiskItem;
import ru.tattoo.maxsim.repository.SettingWebsiteRepository;
import ru.tattoo.maxsim.model.DTO.SiteChrome;
import ru.tattoo.maxsim.service.BackupSettingsService;
import ru.tattoo.maxsim.service.SiteChromeService;
import ru.tattoo.maxsim.service.SeoSettingsService;
import ru.tattoo.maxsim.service.SeoPathRegistry;
import ru.tattoo.maxsim.service.HtmlSanitizerService;
import ru.tattoo.maxsim.service.interf.*;

import java.io.IOException;
import java.text.ParseException;
import java.util.List;

@Controller
@Slf4j
@RequestMapping(SettingWebsiteController.URL)
public class SettingWebsiteController extends CRUDController<SettingWebsite, Long> {

    public static final String URL = "/admin/setting";

    @Autowired
    private SettingWebsiteService settingWebsiteService;
    @Autowired
    private UserService userService;
    @Autowired
    private ContactInfoService contactInfoService;
    @Autowired
    private MailSettingsService mailSettingsService;
    @Autowired
    private SiteVerificationService verificationService;
    @Autowired
    private BackupSettingsService settingsService;
    @Autowired
    private HtmlSanitizerService htmlSanitizerService;
    @Autowired
    private SiteChromeService siteChromeService;
    @Autowired
    private SeoSettingsService seoSettingsService;
    @Autowired
    private SeoPathRegistry seoPathRegistry;

    @GetMapping({"", "/"})
    public String getGalleryFragment(Model model, HttpServletRequest request) {
        log.info("Получено page {}",
                request.getRequestURL());

        updateSection(model);

        return getFragmentName()+"::setting";
    }
    @GetMapping("/delete-user/{id}")
    public String deleteUser(@PathVariable("id") Long id,
                               Model model) throws IOException, ParseException {

        userService.deleteById(id);
        updateSection(model);

        return getFragmentName()+"::user";
    }


    @Override
    @PostMapping("/import")
    public String createEntity(@ModelAttribute("entity") SettingWebsite object,
                               @RequestParam(value = "fragment", required = false) String fragmentName,
                               Model model) throws IOException, ParseException {
        String view = super.createEntity(object, fragmentName, model);
        siteChromeService.evict();
        SiteChrome chrome = siteChromeService.load();
        model.addAttribute("setting", chrome.settings());
        model.addAttribute("contactInfo", chrome.contactInfo());
        return view;
    }

    @PostMapping("/contact/import")
    public String createContact(@ModelAttribute() ContactInfo object,
                         Model model) throws IOException, ParseException {

        log.info("📞 СОХРАНЕНИЕ КОНТАКТОВ");
        log.info("   ID: {}", object.getId());
        log.info("   Телефон: {}", object.getTell());
        log.info("   Email: {}", object.getEmail());
        log.info("   Адрес: {}", object.getAddress());
        log.info("   Часы работы: {}", object.getWorkHours());

        // C3 FIX: Санитизация mapIframe для предотвращения XSS
        if (object.getMapIframe() != null && !object.getMapIframe().isEmpty()) {
            String sanitized = htmlSanitizerService.sanitize(object.getMapIframe());
            object.setMapIframe(sanitized);
            log.info("✅ mapIframe санитизирован (удалены опасные теги и скрипты)");
        }

        contactInfoService.create(object);
        siteChromeService.evict();
        SiteChrome chrome = siteChromeService.load();
        model.addAttribute("contactInfo",
                chrome.contactInfo() != null ? chrome.contactInfo() : object);
        return getFragmentName() + "::contact-admin";
    }

    @GetMapping("/footer-fragment")
    public String getFooterFragment(Model model) {
        SiteChrome chrome = siteChromeService.load();
        model.addAttribute("setting", chrome.settings());
        model.addAttribute("contactInfo", chrome.contactInfo());
        return "fragments/footer/footer::footer";
    }

    @PostMapping("/footer/import")
    public String createFooter(@ModelAttribute() SettingWebsite object,
                                Model model) throws IOException, ParseException {

        log.debug("ID объекта SettingWebsite до обработки: {}", object.getId());

        settingWebsiteService.create(object);
        siteChromeService.evict();
        SiteChrome chrome = siteChromeService.load();

        model.addAttribute("setting", chrome.settings());
        model.addAttribute("contactInfo", chrome.contactInfo());

        return "fragments/footer/footer::footer";
    }


    @PostMapping("/logo-import")
    public String uploadLogo(@ModelAttribute() SettingWebsite object,
                              @RequestParam("file") MultipartFile fileImport,
                              @RequestParam(value = "fragment", required = false) String fragmentName,
                              Model model) throws IOException, ParseException {

        log.debug("Детали объекта до обработки: {}", object != null ? object.toString() : "null");

        getService().saveImg(fileImport, object);
        siteChromeService.evict();
        SiteChrome chrome = siteChromeService.load();

        updateSection(model);
        model.addAttribute("setting", chrome.settings());
        model.addAttribute("contactInfo", chrome.contactInfo());

        return getFragmentName() + "::" + fragmentName;
    }

    @PostMapping("/breadcrumb-import")
    public String uploadBreadcrumb(@ModelAttribute() SettingWebsite object,
                             @RequestParam("file") MultipartFile fileImport,
                             @RequestParam(value = "fragment", required = false) String fragmentName,
                             Model model) throws IOException, ParseException {

        log.debug("Детали объекта до обработки: {}", object != null ? object.toString() : "null");

        log.info("Фрагмент для обновления {}",
                fragmentName);

        getService().saveImg(fileImport, object);
        siteChromeService.evict();
        SiteChrome chrome = siteChromeService.load();

        updateSection(model);
        model.addAttribute("setting", chrome.settings());
        model.addAttribute("contactInfo", chrome.contactInfo());

        return getFragmentName() + "::" + fragmentName;
    }

    String getEntityName(SettingWebsite object) {
        return getFragmentName() + object.getSection();
    }

    @Override
    protected String getFragmentName() {
        return "fragment-admin/settings";
    }

    @Override
    protected CRUDService<SettingWebsite, Long> getService() {
        return settingWebsiteService;
    }

    @Override
    protected void updateSection(Model model) {
        model.addAttribute("users", userService.findAll());
        model.addAttribute("mailSettings", mailSettingsService.getSettings());
        model.addAttribute("verifications", verificationService.getAll());
        model.addAttribute("backup", settingsService.getSettings());
        model.addAttribute("seoSettings", seoSettingsService.getSettings());
        model.addAttribute("seoPages", seoPathRegistry.allPaths());
        try {
            model.addAttribute("backupSets", BackupSet.from(settingsService.listBackups()));
        } catch (Exception e) {
            model.addAttribute("backupSets", List.of());
            model.addAttribute("backupError", "Не удалось получить список бэкапов. Проверьте токен и папку на Диске.");
        }
    }
}
