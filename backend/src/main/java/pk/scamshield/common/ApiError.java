package pk.scamshield.common;

/** Standard JSON error response shape (docs/architecture.md section 5). */
public record ApiError(String code, String message) {
}
