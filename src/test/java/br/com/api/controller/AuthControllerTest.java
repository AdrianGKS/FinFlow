package br.com.api.controller;

import br.com.api.dto.auth.AuthResponse;
import br.com.api.dto.auth.UserSummaryResponse;
import br.com.api.exception.ConflitoException;
import br.com.api.exception.GlobalExceptionHandler;
import br.com.api.security.SecurityConfig;
import br.com.api.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AuthController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@TestPropertySource(properties = {
        "api.security.jwt.secret=chave-secreta-de-teste-com-mais-de-32-bytes-para-hs256",
        "api.security.jwt.expiration-ms=3600000",
        "api.security.jwt.issuer=https://finflow.api"
})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @Test
    void deveRetornar201AoCadastrarUsuarioValido() throws Exception {
        UUID userId = UUID.randomUUID();
        AuthResponse response = AuthResponse.bearer(
                "jwt-token",
                3600L,
                new UserSummaryResponse(userId, "Adrian", "adrian@finflow.com", (short) 1)
        );
        when(authService.register(any())).thenReturn(response);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Adrian",
                                  "email": "adrian@finflow.com",
                                  "senha": "senhaForte123"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").value("jwt-token"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.usuario.email").value("adrian@finflow.com"));
    }

    @Test
    void deveRetornar400QuandoDadosDeCadastroForemInvalidos() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "",
                                  "email": "invalido",
                                  "senha": "123"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Erro de validação"))
                .andExpect(jsonPath("$.errors").isArray());
    }

    @Test
    void deveRetornar409QuandoEmailJaCadastrado() throws Exception {
        when(authService.register(any())).thenThrow(new ConflitoException("Já existe um usuário cadastrado com este e-mail."));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Adrian",
                                  "email": "adrian@finflow.com",
                                  "senha": "senhaForte123"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Conflito de dados"));
    }

    @Test
    void deveRetornar200AoFazerLoginComSucesso() throws Exception {
        UUID userId = UUID.randomUUID();
        AuthResponse response = AuthResponse.bearer(
                "jwt-token",
                3600L,
                new UserSummaryResponse(userId, "Adrian", "adrian@finflow.com", (short) 1)
        );
        when(authService.login(any())).thenReturn(response);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "adrian@finflow.com",
                                  "senha": "senhaForte123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("jwt-token"));
    }

    @Test
    void deveRetornar401QuandoCredenciaisForemInvalidas() throws Exception {
        when(authService.login(any())).thenThrow(new BadCredentialsException("E-mail ou senha inválidos."));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "adrian@finflow.com",
                                  "senha": "senhaErrada"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Não autenticado"));
    }
}