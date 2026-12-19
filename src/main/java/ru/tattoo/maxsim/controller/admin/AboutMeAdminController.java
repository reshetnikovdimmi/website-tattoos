package ru.tattoo.maxsim.controller.admin;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import ru.tattoo.maxsim.model.AboutPage;
import ru.tattoo.maxsim.service.interf.AboutPageService;

import java.io.IOException;

@Controller
@RequestMapping("/admin/about-me")
public class AboutMeAdminController {

    private final AboutPageService aboutPageService;

    public AboutMeAdminController(AboutPageService aboutPageService) {
        this.aboutPageService = aboutPageService;
    }

    @GetMapping({"", "/"})
    public String page(Model model) {
        addModel(model);
        return "fragment-admin/about-me::about-me";
    }

    @PostMapping("/save")
    public String save(@ModelAttribute AboutPage page,
                       @RequestParam(value = "file", required = false) MultipartFile file,
                       @RequestParam(value = "fragment", required = false) String fragment,
                       Model model) throws IOException {
        if (file != null && !file.isEmpty()) {
            aboutPageService.saveImg(file, page);
        } else {
            aboutPageService.create(page);
        }
        addModel(model);
        return "fragment-admin/about-me::" + (fragment == null || fragment.isBlank() ? "about-me-page" : fragment);
    }

    private void addModel(Model model) {
        model.addAttribute("aboutPage", aboutPageService.getOrCreate());
    }
}
