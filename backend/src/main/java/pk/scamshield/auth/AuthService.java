package pk.scamshield.auth;

import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserDto register(RegisterRequest request) {
        String name = request.name().trim();
        String email = normalizeEmail(request.email());
        if (users.existsByEmail(email)) {
            throw new DuplicateEmailException();
        }
        String hash = passwordEncoder.encode(request.password());
        UserEntity saved = users.save(new UserEntity(name, email, hash));
        return UserDto.from(saved);
    }

    @Transactional(readOnly = true)
    public UserDto login(LoginRequest request) {
        String email = normalizeEmail(request.email());
        UserEntity user = users.findByEmail(email).orElseThrow(InvalidCredentialsException::new);
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }
        return UserDto.from(user);
    }

    @Transactional(readOnly = true)
    public UserDto getCurrentUser(Long userId) {
        UserEntity user = users.findById(userId).orElseThrow(InvalidCredentialsException::new);
        return UserDto.from(user);
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
