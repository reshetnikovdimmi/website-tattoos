package ru.tattoo.maxsim.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.context.ActiveProfiles;
import ru.tattoo.maxsim.model.Images;
import ru.tattoo.maxsim.model.User;
import ru.tattoo.maxsim.model.Video;

import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ImageReferenceServiceTest {

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private ImageReferenceService service;

    @Test
    void collectsImageNameAvatarAndPreviewImage() {
        User user = new User();
        user.setLogin("avatar-user");
        user.setEmail("avatar@example.com");
        user.setPassword("secret-hash");
        user.setRole("USER");
        user.setAvatar("avatar.jpg");
        entityManager.persist(user);

        Video video = new Video();
        video.setTitle("Video");
        video.setVideoUrl("https://example.com/video");
        video.setPreviewImage("preview.jpg");
        video.setCreatedAt(LocalDateTime.now());
        entityManager.persist(video);

        Images image = new Images();
        image.setImageName("gallery.jpg");
        entityManager.persist(image);

        entityManager.flush();

        assertThat(service.collectReferencedImageNames())
                .contains("avatar.jpg", "preview.jpg", "gallery.jpg");
    }
}
