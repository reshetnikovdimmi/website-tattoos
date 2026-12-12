package ru.tattoo.maxsim.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import ru.tattoo.maxsim.model.Images;
import ru.tattoo.maxsim.model.User;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@ActiveProfiles("test")
class ImagesRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private ImagesRepository repository;

    private Images image(String name, String category, User user, boolean flag) {
        Images image = new Images();
        image.setImageName(name);
        image.setCategory(category);
        image.setUser(user);
        image.setFlag(flag);
        image.setDescription(name + " description");
        return image;
    }

    private User user(String login) {
        User user = new User();
        user.setLogin(login);
        user.setEmail(login + "@example.com");
        user.setPassword("secret-hash");
        user.setRole("USER");
        return user;
    }

    @Test
    void findsByCategoryAndUserLogin() {
        User alice = entityManager.persistAndFlush(user("alice"));
        User bob = entityManager.persistAndFlush(user("bob"));
        entityManager.persistAndFlush(image("one.jpg", "Реализм", alice, false));
        entityManager.persistAndFlush(image("two.jpg", "Реализм", bob, false));
        entityManager.persistAndFlush(image("three.jpg", "Олдскул", alice, false));

        Page<Images> page = repository.findByCategoryAndUserLogin(
                "Реализм", "alice", PageRequest.of(0, 10));

        assertThat(page.getContent())
                .extracting(Images::getImageName)
                .containsExactly("one.jpg");
    }

    @Test
    void findsFeaturedImagesAsList() {
        User alice = entityManager.persistAndFlush(user("alice"));
        entityManager.persistAndFlush(image("one.jpg", "Реализм", alice, true));
        entityManager.persistAndFlush(image("two.jpg", "Реализм", alice, false));

        List<Images> featured = repository.findByFlagTrue();

        assertThat(featured)
                .extracting(Images::getImageName)
                .containsExactly("one.jpg");
    }
}
