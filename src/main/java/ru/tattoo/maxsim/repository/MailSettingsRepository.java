package ru.tattoo.maxsim.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.tattoo.maxsim.model.MailSettings;

import java.util.Optional;

@Repository
public interface MailSettingsRepository extends JpaRepository<MailSettings, Long> {

    /**
     * Получить первую запись настроек (должна быть одна)
     */
    Optional<MailSettings> findFirstByOrderByIdAsc();

    /**
     * Проверить, существуют ли настройки
     */
    boolean existsBy();
}
