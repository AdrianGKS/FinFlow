package br.com.api.controller;

import br.com.api.dto.cartao.CartaoResponse;
import br.com.api.exception.GlobalExceptionHandler;
import br.com.api.security.JwtService;
import br.com.api.security.SecurityConfig;
import br.com.api.service.CartaoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = CartaoController.class)
@Import({SecurityConfig.class, JwtService.class, GlobalExceptionHandler.class})
@TestPropertySource(properties = {
        "api.security.jwt.secret=chave-secreta-de-teste-com-mais-de-32-bytes-para-hs256",
        "api.security.jwt.expiration-ms=3600000",
        "api.security.jwt.issuer=https://finflow.api"
})
class CartaoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private CartaoService cartaoService;

    @Test
    void deveListarCartoesComLimitesDoUsuarioAutenticado() throws Exception {
        UUID usuarioId = UUID.randomUUID();
        when(cartaoService.listar(usuarioId)).thenReturn(List.of(cartao()));

        mockMvc.perform(get("/api/cartoes").header("Authorization", bearer(usuarioId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].limiteTotal").value(1000.0))
                .andExpect(jsonPath("$[0].limiteUtilizado").value(250.0))
                .andExpect(jsonPath("$[0].limiteDisponivel").value(750.0));

        verify(cartaoService).listar(usuarioId);
    }

    @Test
    void deveCriarCartaoParaUsuarioAutenticado() throws Exception {
        UUID usuarioId = UUID.randomUUID();
        when(cartaoService.criar(eq(usuarioId), any())).thenReturn(cartao());

        mockMvc.perform(post("/api/cartoes")
                        .header("Authorization", bearer(usuarioId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Cartão principal",
                                  "limite": 1000.00,
                                  "diaFechamento": 10,
                                  "diaVencimento": 20
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.limiteDisponivel").value(750.0));
    }

    @Test
    void deveRejeitarLimiteOuDiasForaDosIntervalosPermitidos() throws Exception {
        mockMvc.perform(post("/api/cartoes")
                        .header("Authorization", bearer(UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Cartão inválido",
                                  "limite": 0,
                                  "diaFechamento": 0,
                                  "diaVencimento": 32
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").isArray());
    }

    @Test
    void deveAtualizarCartaoDoUsuarioAutenticado() throws Exception {
        UUID usuarioId = UUID.randomUUID();
        UUID cartaoId = UUID.randomUUID();
        when(cartaoService.atualizar(eq(usuarioId), eq(cartaoId), any())).thenReturn(cartao());

        mockMvc.perform(put("/api/cartoes/{id}", cartaoId)
                        .header("Authorization", bearer(usuarioId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Cartão principal",
                                  "limite": 1000.00,
                                  "diaFechamento": 10,
                                  "diaVencimento": 20
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.limiteTotal").value(1000.0));

        verify(cartaoService).atualizar(eq(usuarioId), eq(cartaoId), any());
    }

    @Test
    void deveInativarCartaoERetornar204() throws Exception {
        UUID usuarioId = UUID.randomUUID();
        UUID cartaoId = UUID.randomUUID();

        mockMvc.perform(delete("/api/cartoes/{id}", cartaoId)
                        .header("Authorization", bearer(usuarioId)))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(cartaoService).inativar(usuarioId, cartaoId);
    }

    private String bearer(UUID usuarioId) {
        return "Bearer " + jwtService.generateToken(usuarioId, "usuario@finflow.com", "Usuário");
    }

    private CartaoResponse cartao() {
        return new CartaoResponse(
                UUID.randomUUID(),
                "Cartão principal",
                new BigDecimal("1000.00"),
                new BigDecimal("250.00"),
                new BigDecimal("750.00"),
                (short) 10,
                (short) 20,
                true,
                OffsetDateTime.now()
        );
    }
}
