package br.com.api.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtException;

import javax.crypto.SecretKey;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET = "chave-secreta-de-teste-com-mais-de-32-bytes-para-hs256";
    private static final String ISSUER = "https://finflow.api";
    
    private JwtService jwtService;
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void setUp() {
        JwtProperties properties = new JwtProperties(SECRET, 3_600_000L, ISSUER);
        SecurityConfig securityConfig = new SecurityConfig();
        SecretKey secretKey = securityConfig.jwtSecretKey(properties);
        JwtEncoder jwtEncoder = securityConfig.jwtEncoder(secretKey);

        this.jwtDecoder = securityConfig.jwtDecoder(secretKey, properties);
        this.jwtService = new JwtService(jwtEncoder, properties);
    }

    @Test
    void deveGerarEDecodificarTokenComClaimsEsperadas() {
        UUID userId = UUID.randomUUID();

        String token = jwtService.generateToken(userId, "adrian@finflow.com", "Adrian");
        Jwt decoded = jwtDecoder.decode(token);

        assertThat(decoded.getSubject()).isEqualTo(userId.toString());
        assertThat(decoded.getClaimAsString("email")).isEqualTo("adrian@finflow.com");
        assertThat(decoded.getClaimAsString("nome")).isEqualTo("Adrian");
        assertThat(decoded.getIssuer().toString()).isEqualTo(ISSUER);
        assertThat(jwtService.extractUserId(decoded)).isEqualTo(userId);
        assertThat(jwtService.getExpirationSeconds()).isEqualTo(3600L);
    }

    @Test
    void deveRejeitarTokenAssinadoComOutraChave() {
        JwtProperties outraProp = new JwtProperties(
                "outra-chave-completamente-diferente-com-32-bytes!!",
                3_600_000L,
                ISSUER
        );
        SecurityConfig config = new SecurityConfig();
        JwtDecoder outroDecoder = config.jwtDecoder(config.jwtSecretKey(outraProp), outraProp);

        String token = jwtService.generateToken(UUID.randomUUID(), "a@b.com", "User");

        assertThatThrownBy(() -> outroDecoder.decode(token))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void deveRejeitarSegredoMenorQue32Bytes() {
        assertThatThrownBy(() -> new JwtProperties("curto-demais", 3_600_000L, ISSUER))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void deveRejeitarExpiracaoInvalida() {
        assertThatThrownBy(() -> new JwtProperties(SECRET, 0L, ISSUER))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void deveLancarErroQuandoJwtNuloOuSubjectInvalido() {
        assertThatThrownBy(() -> jwtService.extractUserId(null))
                .isInstanceOf(BadCredentialsException.class);

        Jwt jwtInvalido = Jwt.withTokenValue("token")
                .header("alg", "HS256")
                .subject("nao-e-uuid")
                .build();

        assertThatThrownBy(() -> jwtService.extractUserId(jwtInvalido))
                .isInstanceOf(BadCredentialsException.class);
    }
}