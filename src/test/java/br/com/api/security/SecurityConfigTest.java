package br.com.api.security;

import br.com.api.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = SecurityConfigTest.DummySecuredController.class)
@Import({
        SecurityConfig.class,
        JwtService.class,
        GlobalExceptionHandler.class,
        SecurityConfigTest.DummySecuredController.class
})
@TestPropertySource(properties = {
        "api.security.jwt.secret=chave-secreta-de-teste-com-mais-de-32-bytes-para-hs256",
        "api.security.jwt.expiration-ms=3600000",
        "api.security.jwt.issuer=https://finflow.api"
})
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Test
    void devePermitirAcessoSemTokenEmRotaPublicaDeAuth() throws Exception {
        mockMvc.perform(get("/api/auth/ping"))
                .andExpect(status().isOk())
                .andExpect(content().string("pong"));
    }

    @Test
    void deveRetornar401EmProblemDetailQuandoRotaProtegidaSemToken() throws Exception {
        mockMvc.perform(get("/api/protegido"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Não autenticado"))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void deveRetornar401EmProblemDetailQuandoTokenInvalido() throws Exception {
        mockMvc.perform(get("/api/protegido")
                        .header("Authorization", "Bearer token.invalido.aqui"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Não autenticado"))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void devePermitirAcessoEmRotaProtegidaComJwtValido() throws Exception {
        UUID userId = UUID.randomUUID();
        String token = jwtService.generateToken(userId, "adrian@finflow.com", "Adrian");

        mockMvc.perform(get("/api/protegido")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().string(userId.toString()));
    }

    @RestController
    static class DummySecuredController {

        private final JwtService jwtService;

        DummySecuredController(JwtService jwtService) {
            this.jwtService = jwtService;
        }

        @GetMapping("/api/auth/ping")
        String ping() {
            return "pong";
        }

        @GetMapping("/api/protegido")
        String protegido(@AuthenticationPrincipal Jwt jwt) {
            return jwtService.extractUserId(jwt).toString();
        }
    }
}