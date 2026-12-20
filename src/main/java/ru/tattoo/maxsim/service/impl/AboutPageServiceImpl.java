package ru.tattoo.maxsim.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Service;
import ru.tattoo.maxsim.model.AboutPage;
import ru.tattoo.maxsim.repository.AboutPageRepository;
import ru.tattoo.maxsim.service.interf.AboutPageService;
import ru.tattoo.maxsim.storage.ImageStorage;

import java.util.Optional;

@Service
public class AboutPageServiceImpl extends AbstractCRUDService<AboutPage, Long> implements AboutPageService {

    @Autowired
    private AboutPageRepository aboutPageRepository;

    @Autowired
    private ImageStorage imageStorage;

    @Override
    public Optional<AboutPage> getPage() {
        return aboutPageRepository.findFirstByOrderByIdAsc();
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
