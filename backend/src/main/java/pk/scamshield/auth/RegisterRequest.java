package pk.scamshield.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Enter your name.")
        @Size(max = 100, message = "Name must be 100 characters or fewer.")
        String name,

        @NotBlank(message = "Enter your e-mail address.")
        @Size(max = 255, message = "E-mail address is too long.")
        @Pattern(regexp = AuthValidation.EMAIL_PATTERN, message = "Enter a valid e-mail address (for example, name@example.com).")
        String email,

        @NotBlank(message = "Enter your password.")
        @Size(min = 8, max = 72, message = "Use a password with between 8 and 72 characters.")
        @Pattern(
                regexp = AuthValidation.PASSWORD_PATTERN,
                message = "Password must include at least one uppercase letter, one lowercase letter, one number, and one special character.")
        String password) {
}
