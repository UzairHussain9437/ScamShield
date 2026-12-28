package pk.scamshield.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "Enter your e-mail and password.")
        @Email(message = "Enter a valid e-mail address.")
        @Size(max = 255, message = "E-mail address is too long.")
        String email,

        @NotBlank(message = "Enter your e-mail and password.")
        @Size(max = 72, message = "Incorrect e-mail or password.")
        String password) {
}
