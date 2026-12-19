package ru.tattoo.maxsim.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.tattoo.maxsim.model.AboutPage;
import ru.tattoo.maxsim.repository.AboutPageRepository;
import ru.tattoo.maxsim.service.interf.AboutPageService;
import ru.tattoo.maxsim.storage.ImageStorage;

@Service
public class AboutPageServiceImpl extends AbstractCRUDService<AboutPage, Long> implements AboutPageService {

    public static final String DEFAULT_IMAGE = "about-us.jpg";

    public static final String DEFAULT_HEADING =
            "Мастер, художник и профессионал своего дела с 10 летним опытом работы!";
    public static final String DEFAULT_INTRO =
            "Время самый ценный ресурс. Я не трачу ваше время и средства в пустую. Бить буду быстро больно но аккуратно!!!";
    public static final String DEFAULT_ABOUT_TITLE = "О МНЕ";
    public static final String DEFAULT_ABOUT_CONTENT = """
            Я – тату-мастер с многолетним опытом. Моя работа – это создание уникальных изображений,
            которые становятся частью вашей истории. Каждый клиент для меня особенный,
            поэтому я подхожу индивидуально к выбору стиля и дизайна,
            учитывая ваши пожелания и идеи.

            Для меня татуировка – это не просто профессия,
            это способ самовыражения и возможность делиться своей любовью к искусству с другими людьми.

            Для меня татуировка – это не просто рисунок,
            это выражение вашей личности, и я горжусь возможностью помогать людям воплощать свои мечты
            в реальность.
            """;
    public static final String DEFAULT_QUALITY_TITLE = "МОЕ КАЧЕСТВО";
    public static final String DEFAULT_QUALITY_CONTENT =
            "Безопасность и качество – мои главные принципы. Все инструменты тщательно стерилизуются, " +
            "а процесс работы соответствует высоким стандартам гигиены.";
    public static final String DEFAULT_QUALITY_ITEMS =
            "Использование качественных материалов\n" +
            "Соблюдение стандартов гигиены\n" +
            "Постоянное обучение и развитие\n" +
            "Участие в конкурсах и выставках";

    @Autowired
    private AboutPageRepository aboutPageRepository;

    @Autowired
    private ImageStorage imageStorage;

    @Override
    @Transactional
    public AboutPage getOrCreate() {
        return aboutPageRepository.findAll().stream().findFirst().orElseGet(() -> {
            AboutPage page = new AboutPage();
            page.setHeading(DEFAULT_HEADING);
            page.setIntro(DEFAULT_INTRO);
            page.setAboutTitle(DEFAULT_ABOUT_TITLE);
            page.setAboutContent(DEFAULT_ABOUT_CONTENT.strip());
            page.setQualityTitle(DEFAULT_QUALITY_TITLE);
            page.setQualityContent(DEFAULT_QUALITY_CONTENT);
            page.setQualityItems(DEFAULT_QUALITY_ITEMS);
            return aboutPageRepository.save(page);
        });
    }

    @Override
    protected ImageStorage getImageStorage() {
        return imageStorage;
    }

    @Override
    protected String getImageFileName(AboutPage entity) {
        return entity != null ? entity.getImageName() : null;
    }

    @Override
    protected void setImageFileName(AboutPage entity, String fileName) {
        if (entity != null) {
            entity.setImageName(fileName);
        }
    }

    @Override
    void prepareObject(AboutPage entity, String fileName) {
        // AboutPage is a singleton; no extra fields to prepare.
    }

    @Override
    CrudRepository<AboutPage, Long> getRepository() {
        return aboutPageRepository;
    }
}
