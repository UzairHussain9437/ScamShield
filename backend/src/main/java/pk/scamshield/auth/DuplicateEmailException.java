package pk.scamshield.auth;

public class DuplicateEmailException extends RuntimeException {
    public DuplicateEmailException() {
        super("An account with this e-mail already exists.");
    }
}
