package br.com.api.controller;

import br.com.api.dto.conta.ContaResponse;
import br.com.api.domain.enums.TipoConta;
import br.com.api.exception.GlobalExceptionHandler;
import br.com.api.security.JwtService;
import br.com.api.security.SecurityConfig;
import br.com.api.service.ContaService;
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

@WebMvcTest(controllers = ContaController.class)
@Import({SecurityConfig.class, JwtService.class, GlobalExceptionHandler.class})
@TestPropertySource(properties = {
        "api.security.jwt.secret=chave-secreta-de-teste-com-mais-de-32-bytes-para-hs256",
        "api.security.jwt.expiration-ms=3600000",
        "api.security.jwt.issuer=https://finflow.api"
})
class ContaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private ContaService contaService;

    @Test
    void deveListarContasComSaldoDoUsuarioAutenticado() throws Exception {
        UUID usuarioId = UUID.randomUUID();
        ContaResponse conta = conta();
        when(contaService.listar(usuarioId)).thenReturn(List.of(conta));

        mockMvc.perform(get("/api/contas").header("Authorization", bearer(usuarioId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].saldoAtual").value(125.5));

        verify(contaService).listar(usuarioId);
    }

    @Test
    void deveCriarContaParaUsuarioAutenticado() throws Exception {
        UUID usuarioId = UUID.randomUUID();
        ContaResponse conta = conta();
        when(contaService.criar(eq(usuarioId), any())).thenReturn(conta);

        mockMvc.perform(post("/api/contas")
                        .header("Authorization", bearer(usuarioId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Carteira",
                                  "tipo": "DINHEIRO",
                                  "saldoInicial": 100.00
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.saldoAtual").value(125.5));
    }

    @Test
    void deveAtualizarContaDoUsuarioAutenticado() throws Exception {
        UUID usuarioId = UUID.randomUUID();
        UUID contaId = UUID.randomUUID();
        when(contaService.atualizar(eq(usuarioId), eq(contaId), any())).thenReturn(conta());

        mockMvc.perform(put("/api/contas/{id}", contaId)
                        .header("Authorization", bearer(usuarioId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Carteira",
                                  "tipo": "DINHEIRO",
                                  "saldoInicial": 100.00
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saldoAtual").value(125.5));

        verify(contaService).atualizar(eq(usuarioId), eq(contaId), any());
    }

    @Test
    void deveInativarContaERetornar204() throws Exception {
        UUID usuarioId = UUID.randomUUID();
        UUID contaId = UUID.randomUUID();

        mockMvc.perform(delete("/api/contas/{id}", contaId)
                        .header("Authorization", bearer(usuarioId)))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(contaService).inativar(usuarioId, contaId);
    }

    private String bearer(UUID usuarioId) {
        return "Bearer " + jwtService.generateToken(usuarioId, "usuario@finflow.com", "Usuário");
    }

    private ContaResponse conta() {
        return new ContaResponse(
                UUID.randomUUID(),
                "Carteira",
                TipoConta.DINHEIRO,
                new BigDecimal("100.00"),
                new BigDecimal("125.50"),
                true,
                OffsetDateTime.now()
        );
    }
}
