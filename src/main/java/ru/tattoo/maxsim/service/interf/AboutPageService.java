package ru.tattoo.maxsim.service.interf;

import ru.tattoo.maxsim.model.AboutPage;

public interface AboutPageService extends CRUDService<AboutPage, Long> {
    AboutPage getOrCreate();
}
