package pk.scamshield.auth;

public class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException() {
        super("Incorrect e-mail or password.");
    }
}
