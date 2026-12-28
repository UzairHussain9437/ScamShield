package pk.scamshield.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Enter your name.")
        @Size(max = 100, message = "Name must be 100 characters or fewer.")
        String name,

        @NotBlank(message = "Enter your e-mail address.")
        @Email(message = "Enter a valid e-mail address.")
        @Size(max = 255, message = "E-mail address is too long.")
        String email,

        @NotBlank(message = "Enter your password.")
        @Size(min = 8, max = 72, message = "Use a password with between 8 and 72 characters.")
        String password) {
}
