package ru.tattoo.maxsim.controller.client;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import ru.tattoo.maxsim.model.Images;
import ru.tattoo.maxsim.service.LkModelService;
import ru.tattoo.maxsim.service.interf.ImagesCommandService;

import java.io.IOException;
import java.security.Principal;

@Controller
public class LkTattooController {

    private static final long MAX_TATTOO_IMAGE_SIZE = 10L * 1024 * 1024;

    private final LkModelService modelService;
    private final ImagesCommandService imagesCommandService;

    public LkTattooController(LkModelService modelService,
                              ImagesCommandService imagesCommandService) {
        this.modelService = modelService;
        this.imagesCommandService = imagesCommandService;
    }

    @PostMapping("/lk/import/tattoos")
    public String uploadUserTattoo(@RequestParam("file") MultipartFile fileImport,
                                   @ModelAttribute("userTattoo") Images object,
                                   @RequestParam(value = "fragment", required = false) String fragmentName,
                                   Model model,
                                   Principal principal) throws IOException {
        if (fileImport.getSize() > MAX_TATTOO_IMAGE_SIZE) {
            model.addAttribute("error", "Размер файла не должен превышать 10MB");
            return "fragments/modals/message :: message-body";
        }
        imagesCommandService.saveImg(fileImport, object);
        modelService.addTattooForm(model, principal);
        return "fragment-lk::" + fragmentName;
    }

    @PostMapping("/lk/tattoos/delete/{id}")
    public String deleteUserTattoo(@PathVariable("id") Long id,
                                   Model model,
                                   Principal principal) throws IOException {
        Images tattoo = imagesCommandService.findById(id);
        if (tattoo == null || principal == null || !principal.getName().equals(tattoo.getUserName())) {
            throw new AccessDeniedException("Нельзя удалить чужую татуировку");
        }

        imagesCommandService.deleteById(id);
        modelService.addTattooForm(model, principal);
        return "fragment-lk::first-fragment";
    }
}
