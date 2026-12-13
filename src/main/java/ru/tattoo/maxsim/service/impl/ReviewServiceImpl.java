package ru.tattoo.maxsim.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.repository.CrudRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.tattoo.maxsim.model.ReviewsUser;
import ru.tattoo.maxsim.model.User;
import ru.tattoo.maxsim.repository.ReviewsUserRepository;
import ru.tattoo.maxsim.repository.UserRepository;
import ru.tattoo.maxsim.service.interf.ImagesQueryService;
import ru.tattoo.maxsim.service.interf.ReviewService;
import ru.tattoo.maxsim.storage.ImageStorage;

import java.io.IOException;
import java.util.Date;
import java.util.List;


@Service
@Slf4j
public class ReviewServiceImpl extends AbstractCRUDService<ReviewsUser,Long> implements ReviewService {

    @Autowired
    private ReviewsUserRepository reviewsUserRepository;

    @Autowired
    private ImageStorage imageStorage;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ImagesQueryService imagesQueryService;

    @Override
    protected ImageStorage getImageStorage() {
        return imageStorage;
    }

    @Override
    public void deleteById(Long id) throws IOException {
        ReviewsUser review = getRepository().findById(id).orElse(null);
        // DB is the source of truth: delete the row first, then remove only an uploaded
        // review photo. Gallery images are shared and must never be deleted here.
        getRepository().deleteById(id);

        if (review != null && review.getImageName() != null && !review.getImageName().isBlank()
                && !imagesQueryService.existsByImageName(review.getImageName())) {
            deleteReviewImageQuietly(review.getImageName());
        }
        log.debug("Сущность с ID {} удалена", id);
    }

    private void deleteReviewImageQuietly(String imageName) {
        try {
            imageStorage.deleteImage(imageName);
        } catch (IOException ex) {
            log.warn("Не удалось удалить фото отзыва {}: {}", imageName, ex.getMessage());
        }
    }

    @Override
    void prepareObject(ReviewsUser entity, String imageName) {

        log.debug("Подготовка объекта ReviewsUser для сохранения");

        setImageFileName(entity, imageName);

        // 1. Устанавливаем имя изображения
        entity.setImageName(imageName);

        // 2. Владелец всегда берётся из текущей аутентификации.
        User user = getCurrentUser();
        entity.setUser(user);
        String username = user.getLogin();

        // 3. Устанавливаем дату
        entity.setDate(new Date());

        log.info("Объект подготовлен: image={}, user={}, date={}",
                imageName, username, entity.getDate());
    }

    @Override
    @Transactional
    public void create(ReviewsUser entity) {
        User user = getCurrentUser();
        entity.setUser(user);
        String username = user.getLogin();
        entity.setDate(new Date());
        log.info("Объект подготовлен: image={}, user={}, date={}",
                entity.getImageName(), username, entity.getDate());
        getRepository().save(entity);
    }


    private User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalStateException("Пользователь не авторизован");
        }
        return userRepository.findByLogin(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Текущий пользователь не найден"));
    }

    @Override
    CrudRepository<ReviewsUser, Long> getRepository() {
        return reviewsUserRepository;
    }

    @Override
    protected String getImageFileName(ReviewsUser entity) {
        return entity != null ? entity.getImageName() : null; // Обратите внимание: image
    }

    @Override
    protected void setImageFileName(ReviewsUser entity, String fileName) {
        if (entity != null) {
            entity.setImageName(fileName);
        }
    }


    @Override
    public List<ReviewsUser> findLimit() {
        return reviewsUserRepository.findLimit();
    }

    @Override
    public int getCount() {
        return reviewsUserRepository.getCount();
    }

}
