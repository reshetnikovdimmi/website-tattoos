package ru.tattoo.maxsim.controller.admin;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import ru.tattoo.maxsim.controller.CRUDController;
import ru.tattoo.maxsim.exceptions.FileUploadException;
import ru.tattoo.maxsim.model.AboutPage;
import ru.tattoo.maxsim.service.interf.AboutPageService;
import ru.tattoo.maxsim.service.interf.CRUDService;

import java.io.IOException;
import java.text.ParseException;

@Controller
@RequestMapping(AboutMeAdminController.URL)
public class AboutMeAdminController extends CRUDController<AboutPage, Long> {

    public static final String URL = "/admin/about-me";

    @Autowired
    private AboutPageService aboutPageService;

    @Override
    protected String getFragmentName() {
        return "fragment-admin/about-me";
    }

    @Override
    protected CRUDService<AboutPage, Long> getService() {
        return aboutPageService;
    }

    @Override
    protected void updateSection(Model model) {
        model.addAttribute("aboutPage", aboutPageService.getPage().orElse(null));
    }

    @GetMapping({"", "/"})
    public String page(Model model) {
        updateSection(model);
        return getFragmentName() + "::about-me";
    }

    /**
     * The About editor sends text and an optional image in one form. The default
     * CRUDController handler requires a file; here the file is optional and the
     * same endpoint either saves the image or only updates the text fields.
     */
    @Override
    @PostMapping("/image-import")
    public String uploadImage(@ModelAttribute("entity") AboutPage object,
                              @RequestParam(value = "file", required = false) MultipartFile fileImport,
                              @RequestParam(value = "fragment", required = false) String fragmentName,
                              Model model) throws IOException, ParseException, FileUploadException {
        if (fileImport != null && !fileImport.isEmpty()) {
            aboutPageService.saveImg(fileImport, object);
        } else {
            aboutPageService.create(object);
        }
        updateSection(model);
        return getFragmentName() + "::" + (fragmentName == null || fragmentName.isBlank() ? "about-me-page" : fragmentName);
    }
}
