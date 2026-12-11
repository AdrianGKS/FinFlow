package br.com.api.dto.auth;

public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        UserSummaryResponse usuario
) {
    public static AuthResponse bearer(String accessToken, long expiresIn, UserSummaryResponse usuario) {
        return new AuthResponse(accessToken, "Bearer", expiresIn, usuario);
    }
}
