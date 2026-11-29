package ru.tattoo.maxsim.controller.client;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import ru.tattoo.maxsim.exceptions.ValidationException;
import ru.tattoo.maxsim.model.EmailDetails;
import ru.tattoo.maxsim.service.interf.ContactInfoService;
import ru.tattoo.maxsim.service.interf.EmailService;

@Controller
@RequiredArgsConstructor
@RequestMapping(ContactController.URL)
public class ContactController {

    public static final String URL = "/contact";
    public static final String CONTACT_FORM_FRAGMENT =
            "fragments/contact/contact-form :: contact-form-form";

    private final EmailService emailService;
    private final ContactInfoService contactInfoService;

    @GetMapping({"", "/"})
    public String contact(Model model) {
        model.addAttribute("details", new EmailDetails());
        model.addAttribute("contact", contactInfoService.findAll());
        return "contact";
    }

    @PostMapping("/send-mail")
    public String sendMail(@ModelAttribute("details") EmailDetails details, Model model) {
        if (!emailService.sendSimpleMail(details)) {
            throw new ValidationException("Не удалось отправить письмо. Попробуйте позже.");
        }

        model.addAttribute("details", new EmailDetails());
        model.addAttribute("status", "Письмо отправлено");
        return CONTACT_FORM_FRAGMENT;
    }
}
