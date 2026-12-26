package br.com.api.controller;

import br.com.api.dto.dashboard.ResumoDashboardResponse;
import br.com.api.dto.dashboard.GastoPorCategoriaResponse;
import br.com.api.exception.GlobalExceptionHandler;
import br.com.api.security.JwtService;
import br.com.api.security.SecurityConfig;
import br.com.api.service.DashboardService;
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
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = DashboardController.class)
@Import({SecurityConfig.class, JwtService.class, GlobalExceptionHandler.class})
@TestPropertySource(properties = {
        "api.security.jwt.secret=chave-secreta-de-teste-com-mais-de-32-bytes-para-hs256",
        "api.security.jwt.expiration-ms=3600000",
        "api.security.jwt.issuer=https://finflow.api"
})
class DashboardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private DashboardService dashboardService;

    @Test
    void deveRetornarResumoDoCicloSolicitadoParaUsuarioAutenticado() throws Exception {
        UUID usuarioId = UUID.randomUUID();
        when(dashboardService.resumo(usuarioId, 3, 2026)).thenReturn(new ResumoDashboardResponse(
                LocalDate.of(2026, 3, 5),
                LocalDate.of(2026, 4, 4),
                new BigDecimal("1000.00"),
                new BigDecimal("500.00"),
                new BigDecimal("200.00"),
                new BigDecimal("350.00"),
                new BigDecimal("1300.00")
        ));

        mockMvc.perform(get("/api/dashboard/resumo")
                        .param("mes", "3")
                        .param("ano", "2026")
                        .header("Authorization", bearer(usuarioId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dataInicio").value("2026-03-05"))
                .andExpect(jsonPath("$.dataFim").value("2026-04-04"))
                .andExpect(jsonPath("$.saldoAtualTotal").value(1000.0))
                .andExpect(jsonPath("$.receitasCiclo").value(500.0))
                .andExpect(jsonPath("$.despesasCiclo").value(200.0))
                .andExpect(jsonPath("$.faturasEmAberto").value(350.0))
                .andExpect(jsonPath("$.previsaoFechamento").value(1300.0));

        verify(dashboardService).resumo(usuarioId, 3, 2026);
    }

    @Test
    void deveRetornarGastosPorCategoriaDoCicloSolicitado() throws Exception {
        UUID usuarioId = UUID.randomUUID();
        when(dashboardService.gastosPorCategoria(usuarioId, 3, 2026)).thenReturn(List.of(
                new GastoPorCategoriaResponse(
                        UUID.randomUUID(), "Moradia", "house", "#112233",
                        new BigDecimal("350.00"), new BigDecimal("70.00")),
                new GastoPorCategoriaResponse(
                        UUID.randomUUID(), "Transporte", "bus", "#445566",
                        new BigDecimal("150.00"), new BigDecimal("30.00"))
        ));

        mockMvc.perform(get("/api/dashboard/gastos-por-categoria")
                        .param("mes", "3")
                        .param("ano", "2026")
                        .header("Authorization", bearer(usuarioId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nome").value("Moradia"))
                .andExpect(jsonPath("$[0].icone").value("house"))
                .andExpect(jsonPath("$[0].cor").value("#112233"))
                .andExpect(jsonPath("$[0].valorTotal").value(350.0))
                .andExpect(jsonPath("$[0].percentual").value(70.0))
                .andExpect(jsonPath("$[1].nome").value("Transporte"))
                .andExpect(jsonPath("$[1].percentual").value(30.0));

        verify(dashboardService).gastosPorCategoria(usuarioId, 3, 2026);
    }

    private String bearer(UUID usuarioId) {
        return "Bearer " + jwtService.generateToken(usuarioId, "usuario@finflow.com", "Usuário");
    }
}
