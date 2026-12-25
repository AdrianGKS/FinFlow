package br.com.api.controller;

import br.com.api.domain.enums.StatusFatura;
import br.com.api.dto.cartao.FaturaItemResponse;
import br.com.api.dto.cartao.FaturaResponse;
import br.com.api.exception.ConflitoException;
import br.com.api.exception.GlobalExceptionHandler;
import br.com.api.security.JwtService;
import br.com.api.security.SecurityConfig;
import br.com.api.service.FaturaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {FaturaController.class, FaturaPagamentoController.class})
@Import({SecurityConfig.class, JwtService.class, GlobalExceptionHandler.class})
@TestPropertySource(properties = {
        "api.security.jwt.secret=chave-secreta-de-teste-com-mais-de-32-bytes-para-hs256",
        "api.security.jwt.expiration-ms=3600000",
        "api.security.jwt.issuer=https://finflow.api"
})
class FaturaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private FaturaService faturaService;

    @Test
    void deveRetornarCabecalhoTotalEItensDaFaturaDoUsuarioAutenticado() throws Exception {
        UUID usuarioId = UUID.randomUUID();
        UUID cartaoId = UUID.randomUUID();
        UUID faturaId = UUID.randomUUID();
        when(faturaService.buscarPorCartaoECompetencia(usuarioId, cartaoId, 3, 2026))
                .thenReturn(new FaturaResponse(
                        faturaId,
                        cartaoId,
                        (short) 3,
                        (short) 2026,
                        LocalDate.of(2026, 3, 10),
                        LocalDate.of(2026, 4, 20),
                        StatusFatura.ABERTA,
                        new BigDecimal("125.50"),
                        List.of(new FaturaItemResponse(
                                UUID.randomUUID(),
                                "Compra",
                                new BigDecimal("125.50"),
                                LocalDate.of(2026, 3, 5),
                                LocalDate.of(2026, 3, 5),
                                false,
                                null,
                                null
                        ))
                ));

        mockMvc.perform(get("/api/cartoes/{id}/faturas", cartaoId)
                        .param("mes", "3")
                        .param("ano", "2026")
                        .header("Authorization", bearer(usuarioId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(faturaId.toString()))
                .andExpect(jsonPath("$.cartaoId").value(cartaoId.toString()))
                .andExpect(jsonPath("$.total").value(125.50))
                .andExpect(jsonPath("$.itens[0].descricao").value("Compra"))
                .andExpect(jsonPath("$.itens[0].valor").value(125.50));

        verify(faturaService).buscarPorCartaoECompetencia(usuarioId, cartaoId, 3, 2026);
    }

    @Test
    void deveExigirMesEAnoNaConsulta() throws Exception {
        mockMvc.perform(get("/api/cartoes/{id}/faturas", UUID.randomUUID())
                        .header("Authorization", bearer(UUID.randomUUID())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void devePagarFaturaUsandoContaDoUsuarioAutenticado() throws Exception {
        UUID usuarioId = UUID.randomUUID();
        UUID faturaId = UUID.randomUUID();
        UUID contaId = UUID.randomUUID();

        mockMvc.perform(post("/api/faturas/{id}/pagar", faturaId)
                        .contentType("application/json")
                        .content("{\"contaId\":\"" + contaId + "\"}")
                        .header("Authorization", bearer(usuarioId)))
                .andExpect(status().isNoContent());

        verify(faturaService).pagar(usuarioId, faturaId, contaId);
    }

    @Test
    void deveEstornarPagamentoDaFaturaAutenticada() throws Exception {
        UUID usuarioId = UUID.randomUUID();
        UUID faturaId = UUID.randomUUID();

        mockMvc.perform(post("/api/faturas/{id}/estornar", faturaId)
                        .header("Authorization", bearer(usuarioId)))
                .andExpect(status().isNoContent());

        verify(faturaService).estornarPagamento(usuarioId, faturaId);
    }

    @Test
    void deveRetornarConflitoAoTentarPagarFaturaJaPaga() throws Exception {
        UUID usuarioId = UUID.randomUUID();
        UUID faturaId = UUID.randomUUID();
        UUID contaId = UUID.randomUUID();
        doThrow(new ConflitoException("Esta fatura já foi paga."))
                .when(faturaService).pagar(usuarioId, faturaId, contaId);

        mockMvc.perform(post("/api/faturas/{id}/pagar", faturaId)
                        .contentType("application/json")
                        .content("{\"contaId\":\"" + contaId + "\"}")
                        .header("Authorization", bearer(usuarioId)))
                .andExpect(status().isConflict());
    }

    private String bearer(UUID usuarioId) {
        return "Bearer " + jwtService.generateToken(usuarioId, "usuario@finflow.com", "Usuário");
    }
}
