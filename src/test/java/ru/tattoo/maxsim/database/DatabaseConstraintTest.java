package ru.tattoo.maxsim.database;

import io.qameta.allure.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import jakarta.persistence.EntityManager;
import jakarta.validation.ConstraintViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import ru.tattoo.maxsim.model.User;
import ru.tattoo.maxsim.repository.UserRepository;

import static org.junit.jupiter.api.Assertions.*;

@Epic("База данных")
@Feature("Constraints")
@SpringBootTest
@ActiveProfiles("test")
@DisplayName("Тесты ограничений базы данных")
class DatabaseConstraintsTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @Story("NOT NULL constraint")
    @DisplayName("2.3.2.1 - NOT NULL constraint - проверка обязательных полей")
    @Description("Проверяет, что NOT NULL constraints работают")
    void notNullConstraintShouldWork() {
        Allure.step("Создание сущности без обязательного поля section");

        User user = new User();
        user.setEmail("not-null@example.com");
        user.setPassword("secret-hash");
        user.setRole("USER");
        // Не устанавливаем обязательный login

        Allure.addAttachment("Сущность", "login = null (обязательное поле)");

        Allure.step("Попытка сохранить сущность - ожидается исключение");

        assertThrows(ConstraintViolationException.class, () -> {
            userRepository.save(user);
            entityManager.flush();
        }, "Должно быть выброшено исключение при нарушении NOT NULL constraint");

        Allure.step("✅ NOT NULL constraint работает корректно");
    }

    @Test
    @Severity(SeverityLevel.CRITICAL)
    @Story("UNIQUE constraint")
    @DisplayName("2.3.2.2 - UNIQUE constraint - проверка уникальности")
    @Description("Проверяет, что UNIQUE constraints работают")
    @Transactional
    void uniqueConstraintShouldWork() {
        Allure.step("Создание первой записи");

        User user1 = new User();
        user1.setLogin("unique-user");
        user1.setEmail("unique-user@example.com");
        user1.setPassword("secret-hash");
        user1.setRole("USER");
        userRepository.save(user1);
        entityManager.flush();

        Allure.addAttachment("Первая запись", "login = unique-user");

        Allure.step("Создание второй записи с таким же уникальным значением");

        User user2 = new User();
        user2.setLogin("unique-user");
        user2.setEmail("another@example.com");
        user2.setPassword("secret-hash");
        user2.setRole("USER");

        Allure.step("Попытка сохранить дубликат - ожидается исключение");

        assertThrows(DataIntegrityViolationException.class, () -> {
            userRepository.save(user2);
            entityManager.flush();
        }, "Должно быть выброшено исключение при нарушении UNIQUE constraint");

        Allure.step("✅ UNIQUE constraint работает корректно");
    }
}
