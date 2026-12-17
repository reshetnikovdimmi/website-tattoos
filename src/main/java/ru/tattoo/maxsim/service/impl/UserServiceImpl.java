package ru.tattoo.maxsim.service.impl;

import io.micrometer.common.util.StringUtils;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.repository.CrudRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import ru.tattoo.maxsim.exceptions.UserNotFoundException;
import ru.tattoo.maxsim.model.DTO.UserDTO;
import ru.tattoo.maxsim.model.User;
import ru.tattoo.maxsim.repository.UserRepository;
import ru.tattoo.maxsim.service.interf.UserService;
import ru.tattoo.maxsim.storage.ImageStorage;

import java.io.IOException;
import java.security.Principal;
import java.util.List;

@Service
@Slf4j
public class UserServiceImpl extends AbstractCRUDService<User, Long> implements UserService {
    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ImageStorage imageStorage;

    @Autowired
    private ModelMapper modelMapper;

    @Override
    protected ImageStorage getImageStorage() {
        return imageStorage;
    }

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    void prepareObject(User entity, String fileName) {
        setImageFileName(entity, fileName);
    }

    @Override
    CrudRepository<User, Long> getRepository() {
        return userRepository;
    }

    @Override
    protected String getImageFileName(User entity) {
        return entity != null ? entity.getAvatar() : null; // Обратите внимание: avatarName
    }

    @Override
    protected void setImageFileName(User entity, String fileName) {
        if (entity != null) {
            entity.setAvatar(fileName);
        }
    }

    @Override
    public List<User> findAll() {
        return (List<User>) getRepository().findAll();
    }



    @Override
    public void updateUserAvatar(MultipartFile fileImport, Principal principal) throws IOException {
        User user = userRepository.findByLogin(principal.getName())
            .orElseThrow(() -> new UserNotFoundException("Пользователь " + principal.getName() + " не найден"));

        String oldAvatar = user.getAvatar();

        String uniqueFileName = imageStorage.generateUniqueFileName(fileImport.getOriginalFilename());
        String savedFileName = imageStorage.saveImage(fileImport, uniqueFileName);
        generateImageVariants(fileImport, savedFileName);

        user.setAvatar(savedFileName);
        try {
            userRepository.save(user);
        } catch (RuntimeException ex) {
            // The DB is the source of truth. Do not leave the new file behind if the user row
            // could not be updated; the periodic orphan cleanup is the final safety net.
            deleteAvatarQuietly(savedFileName);
            throw ex;
        }

        if (!StringUtils.isBlank(oldAvatar) && !oldAvatar.equals(savedFileName)
                && imageStorage.existsImage(oldAvatar)) {
            deleteAvatarQuietly(oldAvatar);
        }
    }

    private void deleteAvatarQuietly(String fileName) {
        if (StringUtils.isBlank(fileName)) {
            return;
        }
        try {
            imageStorage.deleteImage(fileName);
        } catch (IOException e) {
            log.warn("Не удалось удалить аватар {}: {}. Будет очищен планировщиком.",
                    fileName, e.getMessage());
        }
    }



    @Override
    public UserDTO findByLogin(String login) {
        return modelMapper.map(userRepository.findByLogin(login).orElse(null), UserDTO.class);
    }

    @Override
    @Transactional
    public void updateUserProfile(UserDTO userDTO, String currentLogin, String password, String confirmPassword) {
        log.info("Обновление профиля пользователя: {}", currentLogin);

        // Находим существующего пользователя
        User existingUser = userRepository.findByLogin(currentLogin)
                .orElseThrow(() -> new UserNotFoundException("Пользователь " + currentLogin + " не найден"));

        // Пока логин остаётся неизменяемым: после его смены текущий Principal
        // станет недействительным до повторного входа в систему.
        if (!existingUser.getLogin().equals(userDTO.getLogin())) {
            throw new IllegalArgumentException("Логин изменить нельзя");
        }

        // Проверяем уникальность email (если изменился)
        if (!existingUser.getEmail().equals(userDTO.getEmail())) {
            if (userRepository.existsByEmail(userDTO.getEmail())) {
                throw new IllegalArgumentException("Пользователь с email '" + userDTO.getEmail() + "' уже существует");
            }
            existingUser.setEmail(userDTO.getEmail());
            log.info("Email изменён на: {}", userDTO.getEmail());
        }

        // Обновляем пароль, если он был введен
        if (password != null && !password.trim().isEmpty()) {
            log.info("Обновление пароля");
            if (password.length() < 6) {
                throw new IllegalArgumentException("Пароль должен содержать минимум 6 символов");
            }
            if (!password.equals(confirmPassword)) {
                throw new IllegalArgumentException("Пароли не совпадают");
            }
            existingUser.setPassword(passwordEncoder.encode(password));
        }

        // Сохраняем изменения
        User savedUser = userRepository.save(existingUser);
        log.info("Профиль пользователя {} успешно обновлен", savedUser.getLogin());

        // Обновляем DTO для ответа
        modelMapper.map(savedUser, userDTO);
    }

}
