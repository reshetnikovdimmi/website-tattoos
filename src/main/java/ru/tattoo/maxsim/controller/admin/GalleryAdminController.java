package ru.tattoo.maxsim.controller.admin;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import ru.tattoo.maxsim.controller.CRUDController;
import ru.tattoo.maxsim.exceptions.FileUploadException;
import ru.tattoo.maxsim.model.DTO.GalleryQuery;
import ru.tattoo.maxsim.model.DTO.PageResult;
import ru.tattoo.maxsim.model.Images;
import ru.tattoo.maxsim.service.interf.CRUDService;
import ru.tattoo.maxsim.service.interf.ClassesSectionService;
import ru.tattoo.maxsim.service.interf.ImagesCommandService;
import ru.tattoo.maxsim.service.interf.ImagesQueryService;

import java.io.IOException;
import java.text.ParseException;

@Controller
@RequestMapping("/admin/gallery")
@Slf4j
@RequiredArgsConstructor
public class GalleryAdminController extends CRUDController<Images, Long> {

    public static final String PAGE_FRAGMENT = "fragment-admin/gallery";
    private static final String GRID_FRAGMENT = "fragment-admin/gallery::galleryGridContainer";

    private final ImagesQueryService imagesQueryService;
    private final ImagesCommandService imagesCommandService;
    private final ClassesSectionService classesSectionService;

    @Override
    protected String getFragmentName() {
        return PAGE_FRAGMENT;
    }

    @Override
    protected CRUDService<Images, Long> getService() {
        return imagesCommandService;
    }

    @Override
    protected void updateSection(Model model) {
        GalleryQuery query = GalleryQuery.of(GalleryQuery.DEFAULT_PAGE, GalleryQuery.DEFAULT_SIZE, null);
        PageResult<Images> gallery = imagesQueryService.getGalleryPage(query, null);
        model.addAttribute("gallery", gallery);
        model.addAttribute("galleryPage", gallery);
        model.addAttribute("selectedStyle", "");
        model.addAttribute("images", new Images());
        model.addAttribute("styleList", classesSectionService.findAll());
    }

    /**
     * Загрузка из админки: после сохранения оставляем выбранную категорию,
     * чтобы пользователь сразу видел новое изображение в нужном фильтре.
     */
    @Override
    @PostMapping("/image-import")
    public String uploadImage(@ModelAttribute("entity") Images object,
                              @RequestParam("file") MultipartFile fileImport,
                              @RequestParam(value = "fragment", required = false) String fragmentName,
                              Model model) throws IOException, ParseException, FileUploadException {
        imagesCommandService.saveImg(fileImport, object);
        addGalleryModel(0, GalleryQuery.DEFAULT_SIZE, object.getCategory(), model);
        return getFragmentName() + "::" + fragmentName;
    }

    /**
     * Фрагмент вкладки админки. Всегда возвращает фрагмент.
     */
    @GetMapping({"", "/"})
    public String getGalleryFragment(@RequestParam(defaultValue = "0") int page,
                                     @RequestParam(defaultValue = "9") int size,
                                     @RequestParam(required = false) String style,
                                     Model model) {
        addGalleryModel(page, size, style, model);
        return getFragmentName() + "::gallery";
    }

    /**
     * AJAX-пагинация/фильтр. Всегда возвращает только grid-фрагмент.
     */
    @GetMapping(value = {"", "/"}, params = "fragment=grid")
    public String galleryGridFragment(@RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "9") int size,
                                      @RequestParam(required = false) String style,
                                      Model model) {
        addGalleryModel(page, size, style, model);
        return GRID_FRAGMENT;
    }

    private void addGalleryModel(int page, int size, String style, Model model) {
        GalleryQuery query = GalleryQuery.of(page, size, style);
        PageResult<Images> gallery = imagesQueryService.getGalleryPage(query, null);
        model.addAttribute("gallery", gallery);
        model.addAttribute("galleryPage", gallery);
        model.addAttribute("selectedStyle", query.selectedStyle());
        model.addAttribute("images", new Images());
        model.addAttribute("styleList", classesSectionService.findAll());
    }

    /**
     * Старый AJAX-URL фильтра/пагинации. Сохранён на время миграции JS.
     */
    @Deprecated
    @GetMapping("/{style}/{page}/{number}")
    public String gallerySearch(@PathVariable("style") String style,
                                @PathVariable("page") int page,
                                @PathVariable("number") int size,
                                Model model) {
        GalleryQuery query = GalleryQuery.of(page, size, style);
        PageResult<Images> gallery = imagesQueryService.getGalleryPage(query, null);
        model.addAttribute("gallery", gallery);
        model.addAttribute("galleryPage", gallery);
        model.addAttribute("selectedStyle", query.selectedStyle());
        model.addAttribute("images", new Images());
        model.addAttribute("styleList", classesSectionService.findAll());
        return GRID_FRAGMENT;
    }

    @PostMapping("/toggle-featured")
    public String updateFlag(@RequestParam("id") Long id,
                             @RequestParam("flag") boolean flag,
                             Model model,
                             Authentication auth) {
        imagesCommandService.updateImageFlag(id, flag);
        model.addAttribute("message", "Флаг успешно обновлён");
        log.info("Обновление флага: id={}, flag={}, user={}", id, flag, auth.getName());
        return "fragments/modals/message :: message-body";
    }
}
