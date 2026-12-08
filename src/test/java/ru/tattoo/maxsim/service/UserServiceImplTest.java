package ru.tattoo.maxsim.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import ru.tattoo.maxsim.model.DTO.UserDTO;
import ru.tattoo.maxsim.model.User;
import ru.tattoo.maxsim.repository.UserRepository;
import ru.tattoo.maxsim.service.impl.UserServiceImpl;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserServiceImplTest {

    private final UserServiceImpl service = new UserServiceImpl();
    private final UserRepository userRepository = mock(UserRepository.class);

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "userRepository", userRepository);
        ReflectionTestUtils.setField(service, "passwordEncoder", mock(PasswordEncoder.class));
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
}
