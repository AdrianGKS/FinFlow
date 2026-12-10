package br.com.api.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.charset.StandardCharsets;

@ConfigurationProperties(prefix = "api.security.jwt")
public record JwtProperties(String secret,
                            long expirationMs,
                            String issuer
) {

    private static final int MIN_SECRET_BYTES = 32;

    public JwtProperties {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalArgumentException("A chave JWT (api.security.jwt.secret) deve ter pelo menos 32 bytes.");
        }
        if (expirationMs <= 0) {
            throw new IllegalArgumentException("O tempo de expiração do JWT deve ser maior que zero.");
        }
        if (issuer == null || issuer.isBlank()) {
            issuer = "https://finflow.api";
        }
    }
}
