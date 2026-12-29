package pk.scamshield.auth;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AuthValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "12345678",          // digits only
            "abcdefgh",          // lowercase only
            "ABCDEFGH",          // uppercase only
            "Abcdefgh",          // missing digit & special char
            "Abcdef12",          // missing special char
            "abcdef1!",          // missing uppercase
            "ABCDEF1!",          // missing lowercase
            "Abcdef!@",          // missing digit
            "Ab1!xyz",           // shorter than 8 characters
            "Ab12    "           // whitespace should not satisfy special character
    })
    void registerRejectsWeakPasswords(String password) {
        RegisterRequest request = new RegisterRequest("Alice", "abc@gmail.com", password);
        assertThat(validator.validate(request))
                .anyMatch(v -> v.getPropertyPath().toString().equals("password"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "StrongPass1!",
            "Scam#2026a",
            "My_P@ssw0rd"
    })
    void registerAcceptsStrongPasswords(String password) {
        RegisterRequest request = new RegisterRequest("Alice", "abc@gmail.com", password);
        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void loginStillAcceptsLegacyPasswordForExistingUsers() {
        LoginRequest request = new LoginRequest("abc@gmail.com", "12345678");
        assertThat(validator.validate(request)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "abc@gmail.com",
            "alice.smith+tag@example.co.uk",
            "user_name-1@sub.domain.org",
            "TEST@UNIVERSITY.EDU.PK"
    })
    void validEmailsAreAcceptedForRegisterAndLogin(String email) {
        assertThat(validator.validate(new RegisterRequest("Alice", email, "StrongPass1!"))).isEmpty();
        assertThat(validator.validate(new LoginRequest(email, "12345678"))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "user@gmail",
            "user@localhost",
            "@gmail.com",
            "user@",
            "a..b@gmail.com",
            "a@gmail..com",
            ".a@gmail.com",
            "a.@gmail.com",
            "a@.gmail.com",
            "a@gmail.com.",
            "a@-gmail.com",
            "a@gmail-.com",
            "a@b.c",
            "a@b.123",
            "a b@gmail.com",
            "a@b@gmail.com"
    })
    void malformedEmailsAreRejectedForRegisterAndLogin(String email) {
        assertThat(validator.validate(new RegisterRequest("Alice", email, "StrongPass1!")))
                .anyMatch(v -> v.getPropertyPath().toString().equals("email"));
        assertThat(validator.validate(new LoginRequest(email, "12345678")))
                .anyMatch(v -> v.getPropertyPath().toString().equals("email"));
    }
}
