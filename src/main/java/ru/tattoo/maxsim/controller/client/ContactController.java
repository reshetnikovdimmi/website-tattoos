package ru.tattoo.maxsim.controller.client;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletRequest;
import ru.tattoo.maxsim.exceptions.ValidationException;
import ru.tattoo.maxsim.model.ContactInfo;
import ru.tattoo.maxsim.model.EmailDetails;
import ru.tattoo.maxsim.model.ReviewsUser;
import ru.tattoo.maxsim.model.DTO.GalleryQuery;
import ru.tattoo.maxsim.service.interf.ContactInfoService;
import ru.tattoo.maxsim.service.ContactRateLimitService;
import ru.tattoo.maxsim.service.interf.EmailService;
import ru.tattoo.maxsim.service.interf.ImagesQueryService;
import ru.tattoo.maxsim.util.PageSize;

import java.util.List;

@Controller
@RequiredArgsConstructor
@RequestMapping(ContactController.URL)
public class ContactController {

    public static final String URL = "/contact";
    public static final String CONTACT_FORM_FRAGMENT =
            "fragments/contact/contact-form :: contact-form-form";

    private final EmailService emailService;
    private final ContactInfoService contactInfoService;
    private final ContactRateLimitService rateLimitService;
    private final ImagesQueryService imagesQueryService;

    @GetMapping({"", "/"})
    public String contact(Model model) {
        model.addAttribute("details", new EmailDetails());
        List<ContactInfo> contacts = contactInfoService.findAll();
        model.addAttribute("contact", contacts);
        model.addAttribute("reviewsEntity", new ReviewsUser());
        model.addAttribute("gallery", imagesQueryService.getGalleryPage(
                GalleryQuery.of(0, PageSize.IMG_9.getPageSize(), null), null));
        return "contact";
    }

    @PostMapping("/send-mail")
    public String sendMail(@ModelAttribute("details") EmailDetails details,
                           @RequestParam(value = "website-url", required = false) String honeypot,
                           HttpServletRequest request,
                           Model model) {
        // Honeypot: боты заполняют скрытое поле, люди — нет.
        if (StringUtils.hasText(honeypot)) {
            model.addAttribute("details", new EmailDetails());
            model.addAttribute("status", "Письмо отправлено");
            return CONTACT_FORM_FRAGMENT;
        }

        if (!rateLimitService.tryAcquire(request.getRemoteAddr())) {
            throw new ValidationException("Слишком много сообщений. Попробуйте позже.");
        }

        if (!emailService.sendSimpleMail(details)) {
            throw new ValidationException("Не удалось отправить письмо. Попробуйте позже.");
        }

        model.addAttribute("details", new EmailDetails());
        model.addAttribute("status", "Письмо отправлено");
        return CONTACT_FORM_FRAGMENT;
    }
}
