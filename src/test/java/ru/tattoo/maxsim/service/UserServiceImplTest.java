package ru.tattoo.maxsim.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import ru.tattoo.maxsim.model.DTO.UserDTO;
import ru.tattoo.maxsim.model.User;
import ru.tattoo.maxsim.repository.UserRepository;
import ru.tattoo.maxsim.storage.ImageStorage;
import ru.tattoo.maxsim.service.impl.UserServiceImpl;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserServiceImplTest {

    private final UserServiceImpl service = new UserServiceImpl();
    private final UserRepository userRepository = mock(UserRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final ModelMapper modelMapper = mock(ModelMapper.class);
    private final ImageStorage imageStorage = mock(ImageStorage.class);

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "userRepository", userRepository);
        ReflectionTestUtils.setField(service, "passwordEncoder", passwordEncoder);
        ReflectionTestUtils.setField(service, "modelMapper", modelMapper);
        ReflectionTestUtils.setField(service, "imageStorage", imageStorage);
    }

    @Test
    void refusesToChangeLoginBecausePrincipalAndUserOwnedRecordsUseIt() {
        User existing = new User();
        existing.setLogin("alice");
        existing.setEmail("alice@example.com");
        when(userRepository.findByLogin("alice")).thenReturn(Optional.of(existing));

        UserDTO dto = new UserDTO();
        dto.setLogin("bob");
        dto.setEmail("alice@example.com");

        assertThatThrownBy(() -> service.updateUserProfile(dto, "alice", null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Логин");

        verify(userRepository, never()).save(existing);
    }

    @Test
    void updatesEmailAndEncodesANewPassword() {
        User existing = new User();
        existing.setLogin("alice");
        existing.setEmail("old@example.com");
        existing.setPassword("old-hash");
        when(userRepository.findByLogin("alice")).thenReturn(Optional.of(existing));
        when(userRepository.existsByEmail("new@example.com")).thenReturn(false);
        when(passwordEncoder.encode("new-password")).thenReturn("new-hash");
        when(userRepository.save(existing)).thenReturn(existing);

        UserDTO dto = new UserDTO();
        dto.setLogin("alice");
        dto.setEmail("new@example.com");

        service.updateUserProfile(dto, "alice", "new-password", "new-password");

        assertThat(existing.getEmail()).isEqualTo("new@example.com");
        assertThat(existing.getPassword()).isEqualTo("new-hash");
        verify(userRepository).save(existing);
    }

    @Test
    void updatesAvatarAndDeletesThePreviousFile() throws Exception {
        User existing = new User();
        existing.setLogin("alice");
        existing.setAvatar("old-avatar.jpg");
        when(userRepository.findByLogin("alice")).thenReturn(Optional.of(existing));
        when(imageStorage.generateUniqueFileName("avatar.jpg")).thenReturn("new-avatar.jpg");
        when(imageStorage.saveImage(any(), eq("new-avatar.jpg"))).thenReturn("new-avatar.jpg");
        when(imageStorage.existsImage("old-avatar.jpg")).thenReturn(true);
        when(userRepository.save(existing)).thenReturn(existing);

        MockMultipartFile file = new MockMultipartFile("file", "avatar.jpg", "image/jpeg", new byte[]{1});
        service.updateUserAvatar(file, () -> "alice");

        assertThat(existing.getAvatar()).isEqualTo("new-avatar.jpg");
        verify(imageStorage).deleteImage("old-avatar.jpg");
    }

    @Test
    void removesTheNewAvatarWhenTheUserUpdateFails() throws Exception {
        User existing = new User();
        existing.setLogin("alice");
        existing.setAvatar("old-avatar.jpg");
        when(userRepository.findByLogin("alice")).thenReturn(Optional.of(existing));
        when(imageStorage.generateUniqueFileName("avatar.jpg")).thenReturn("new-avatar.jpg");
        when(imageStorage.saveImage(any(), eq("new-avatar.jpg"))).thenReturn("new-avatar.jpg");
        when(userRepository.save(existing)).thenThrow(new IllegalStateException("db down"));

        MockMultipartFile file = new MockMultipartFile("file", "avatar.jpg", "image/jpeg", new byte[]{1});

        assertThatThrownBy(() -> service.updateUserAvatar(file, () -> "alice"))
                .isInstanceOf(IllegalStateException.class);

        verify(imageStorage).deleteImage("new-avatar.jpg");
        verify(imageStorage, never()).deleteImage("old-avatar.jpg");
        assertThat(existing.getAvatar()).isEqualTo("new-avatar.jpg");
    }

    @Test
    void userToStringDoesNotExposeThePassword() {
        User user = new User();
        user.setLogin("alice");
        user.setPassword("top-secret");

        assertThat(user.toString()).doesNotContain("top-secret");
    }
}
