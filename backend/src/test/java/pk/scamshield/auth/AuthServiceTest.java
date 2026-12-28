package pk.scamshield.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class AuthServiceTest {

    private UserRepository users;
    private PasswordEncoder encoder;
    private AuthService service;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        encoder = new BCryptPasswordEncoder();
        service = new AuthService(users, encoder);
    }

    @Test
    void frUa01_registerHashesPasswordAndNormalizesEmail() {
        when(users.existsByEmail("alice@example.com")).thenReturn(false);
        when(users.save(any(UserEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        UserDto dto = service.register(new RegisterRequest("  Alice  ", "  ALICE@Example.COM ", "StrongPass1"));

        ArgumentCaptor<UserEntity> saved = ArgumentCaptor.forClass(UserEntity.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getName()).isEqualTo("Alice");
        assertThat(saved.getValue().getEmail()).isEqualTo("alice@example.com");
        assertThat(saved.getValue().getPasswordHash()).isNotEqualTo("StrongPass1");
        assertThat(encoder.matches("StrongPass1", saved.getValue().getPasswordHash())).isTrue();
        assertThat(dto.name()).isEqualTo("Alice");
        assertThat(dto.email()).isEqualTo("alice@example.com");
    }

    @Test
    void frUa01_registerRejectsDuplicateEmail() {
        when(users.existsByEmail("alice@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.register(new RegisterRequest("Alice", "Alice@Example.com", "StrongPass1")))
                .isInstanceOf(DuplicateEmailException.class);
        verify(users, never()).save(any());
    }

    @Test
    void frUa02_loginSucceedsWithCorrectPassword() {
        UserEntity stored = new UserEntity("Alice", "alice@example.com", encoder.encode("StrongPass1"));
        when(users.findByEmail("alice@example.com")).thenReturn(Optional.of(stored));

        UserDto dto = service.login(new LoginRequest("ALICE@example.com", "StrongPass1"));

        assertThat(dto.name()).isEqualTo("Alice");
        assertThat(dto.email()).isEqualTo("alice@example.com");
    }

    @Test
    void frUa02_loginRejectsWrongPassword() {
        UserEntity stored = new UserEntity("Alice", "alice@example.com", encoder.encode("StrongPass1"));
        when(users.findByEmail("alice@example.com")).thenReturn(Optional.of(stored));

        assertThatThrownBy(() -> service.login(new LoginRequest("alice@example.com", "WrongPass9")))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Incorrect e-mail or password.");
    }

    @Test
    void frUa02_loginRejectsUnknownEmail() {
        when(users.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(new LoginRequest("nobody@example.com", "StrongPass1")))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Incorrect e-mail or password.");
    }
}
