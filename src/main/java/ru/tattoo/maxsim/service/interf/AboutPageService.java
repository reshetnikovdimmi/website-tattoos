package ru.tattoo.maxsim.service.interf;

import ru.tattoo.maxsim.model.AboutPage;

import java.util.Optional;

public interface AboutPageService extends CRUDService<AboutPage, Long> {
    Optional<AboutPage> getPage();
}
