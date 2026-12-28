package pk.scamshield.auth;

/** Public user representation returned by auth endpoints (never includes passwordHash). */
public record UserDto(Long id, String name, String email) {
    public static UserDto from(UserEntity user) {
        return new UserDto(user.getId(), user.getName(), user.getEmail());
    }
}
