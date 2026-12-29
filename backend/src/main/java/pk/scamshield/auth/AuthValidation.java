package pk.scamshield.auth;

/** Shared validation patterns for authentication requests (registration and login). */
public final class AuthValidation {

    /**
     * Strict practical email format:
     * - rejects missing local part/domain/extension, consecutive dots, leading/trailing dots or label hyphens
     * - allows standard addresses without requiring digits (e.g. abc@gmail.com)
     */
    public static final String EMAIL_PATTERN =
            "^[A-Za-z0-9_%+-]+(?:\\.[A-Za-z0-9_%+-]+)*@(?:[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?\\.)+[A-Za-z]{2,63}$";

    /**
     * Strong password policy (applied to new registrations only, not existing logins):
     * 8-72 chars, at least one uppercase, one lowercase, one digit, and one non-whitespace special character.
     */
    public static final String PASSWORD_PATTERN =
            "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9\\s]).{8,72}$";

    private AuthValidation() {
    }
}
