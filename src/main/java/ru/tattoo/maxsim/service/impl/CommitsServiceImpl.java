package ru.tattoo.maxsim.service.impl;

import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.repository.CrudRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.tattoo.maxsim.model.Commits;
import ru.tattoo.maxsim.model.User;
import ru.tattoo.maxsim.model.DTO.CommitsDTO;
import ru.tattoo.maxsim.repository.CommitsRepository;
import ru.tattoo.maxsim.repository.UserRepository;
import ru.tattoo.maxsim.service.interf.CommitsService;
import ru.tattoo.maxsim.storage.ImageStorage;

import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class CommitsServiceImpl extends AbstractCRUDService<Commits, Long> implements CommitsService {

    @Autowired
    private ModelMapper modelMapper;

    @Autowired
    private CommitsRepository commitsRepository;

    @Autowired
    private ImageStorage imageStorage;

    @Autowired
    private UserRepository userRepository;

    @Override
    protected ImageStorage getImageStorage() {
        return imageStorage;
    }

    @Override
    protected String getImageFileName(Commits entity) {
        return null;
    }

    @Override
    protected void setImageFileName(Commits entity, String fileName) {
        // Комментарии не имеют изображений.
    }

    @Override
    void prepareObject(Commits entity, String fileName) {
        // Комментарии не имеют изображений.
    }

    @Override
    CrudRepository<Commits, Long> getRepository() {
        return commitsRepository;
    }

    @Override
    public List<CommitsDTO> findLimit() {
        return commitsRepository.findLimit()
                .stream()
                .map(commit -> {
                    CommitsDTO dto = modelMapper.map(commit, CommitsDTO.class);
                    dto.setUserName(commit.getUserName());
                    return dto;
                })
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void create(Commits entity) {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof org.springframework.security.authentication.AnonymousAuthenticationToken)) {
            userRepository.findByLogin(authentication.getName()).ifPresent(entity::setUser);
        }
        entity.setDate(new Date());

        getRepository().save(entity);
    }
}