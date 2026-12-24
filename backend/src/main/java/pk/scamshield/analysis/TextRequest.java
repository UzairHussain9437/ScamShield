package pk.scamshield.analysis;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TextRequest(
        @NotBlank(message = "Please paste a message or upload a screenshot first.")
        @Size(max = 2000, message = "This message is too long. Please keep it under 2,000 characters.")
        String text) {
}
