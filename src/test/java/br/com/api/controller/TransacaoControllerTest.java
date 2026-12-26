package br.com.api.controller;

import br.com.api.domain.enums.EscopoExclusaoTransacao;
import br.com.api.domain.enums.TipoTransacao;
import br.com.api.dto.transacao.TransacaoResponse;
import br.com.api.exception.GlobalExceptionHandler;
import br.com.api.security.JwtService;
import br.com.api.security.SecurityConfig;
import br.com.api.service.TransacaoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.argThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = TransacaoController.class)
@Import({SecurityConfig.class, JwtService.class, GlobalExceptionHandler.class})
@TestPropertySource(properties = {
        "api.security.jwt.secret=chave-secreta-de-teste-com-mais-de-32-bytes-para-hs256",
        "api.security.jwt.expiration-ms=3600000",
        "api.security.jwt.issuer=https://finflow.api"
})
class TransacaoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private TransacaoService transacaoService;

    @Test
    void deveConsultarTransacoesPaginadasComFiltrosEUsuarioDoToken() throws Exception {
        UUID usuarioId = UUID.randomUUID();
        UUID contaId = UUID.randomUUID();
        UUID cartaoId = UUID.randomUUID();
        UUID categoriaId = UUID.randomUUID();
        TransacaoResponse transacao = new TransacaoResponse(UUID.randomUUID(), contaId, cartaoId, null,
                categoriaId, TipoTransacao.DESPESA, "Compra", new BigDecimal("10.00"),
                LocalDate.of(2026, 4, 10), LocalDate.of(2026, 4, 11), false, null, null, null);
        when(transacaoService.listar(eq(usuarioId), eq(LocalDate.of(2026, 4, 1)),
                eq(LocalDate.of(2026, 4, 30)), eq(contaId), eq(cartaoId), eq(categoriaId),
                eq(TipoTransacao.DESPESA), eq(false), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(transacao)));

        mockMvc.perform(get("/api/transacoes")
                        .header("Authorization", bearer(usuarioId))
                        .queryParam("dataInicio", "2026-04-01")
                        .queryParam("dataFim", "2026-04-30")
                        .queryParam("contaId", contaId.toString())
                        .queryParam("cartaoId", cartaoId.toString())
                        .queryParam("categoriaId", categoriaId.toString())
                        .queryParam("tipo", "DESPESA")
                        .queryParam("efetivada", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(transacao.id().toString()))
                .andExpect(jsonPath("$.totalElements").value(1));

        verify(transacaoService).listar(eq(usuarioId), eq(LocalDate.of(2026, 4, 1)),
                eq(LocalDate.of(2026, 4, 30)), eq(contaId), eq(cartaoId), eq(categoriaId),
                eq(TipoTransacao.DESPESA), eq(false),
                argThat(pageable -> pageable.getPageNumber() == 0
                        && pageable.getPageSize() == 20
                        && pageable.getSort().equals(Sort.by(Sort.Direction.DESC, "dataEfetivacao"))));
    }

    @Test
    void devePermitirListagemSemFiltrosComPaginacaoExplicita() throws Exception {
        UUID usuarioId = UUID.randomUUID();
        when(transacaoService.listar(eq(usuarioId), isNull(), isNull(), isNull(), isNull(), isNull(),
                isNull(), isNull(), any(Pageable.class)))
                .thenReturn(Page.empty());

        mockMvc.perform(get("/api/transacoes")
                        .header("Authorization", bearer(usuarioId))
                        .queryParam("page", "2")
                        .queryParam("size", "5")
                        .queryParam("sort", "valor,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty());

        verify(transacaoService).listar(eq(usuarioId), isNull(), isNull(), isNull(), isNull(), isNull(),
                isNull(), isNull(), argThat(pageable -> pageable.getPageNumber() == 2
                        && pageable.getPageSize() == 5
                        && pageable.getSort().equals(Sort.by(Sort.Direction.ASC, "valor"))));
    }

    @Test
    void deveCriarTransacaoParceladaParaUsuarioAutenticado() throws Exception {
        UUID usuarioId = UUID.randomUUID();
        UUID contaId = UUID.randomUUID();
        UUID parcelamentoId = UUID.randomUUID();
        when(transacaoService.criar(eq(usuarioId), any())).thenReturn(List.of(
                new TransacaoResponse(UUID.randomUUID(), contaId, null, null, null, TipoTransacao.DESPESA,
                        "Compra", new BigDecimal("10.00"), LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 1),
                        false, parcelamentoId, (short) 1, (short) 2),
                new TransacaoResponse(UUID.randomUUID(), contaId, null, null, null, TipoTransacao.DESPESA,
                        "Compra", new BigDecimal("10.00"), LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 1),
                        false, parcelamentoId, (short) 2, (short) 2)
        ));

        mockMvc.perform(post("/api/transacoes")
                        .header("Authorization", bearer(usuarioId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tipo": "DESPESA",
                                  "descricao": "Compra",
                                  "valor": 20.00,
                                  "dataTransacao": "2026-04-01",
                                  "origem": {
                                    "tipo": "CONTA",
                                    "id": "%s"
                                  },
                                  "parcelamento": {
                                    "numeroParcelas": 2
                                  }
                                }
                                """.formatted(contaId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].numeroParcela").value(1))
                .andExpect(jsonPath("$[0].totalParcelas").value(2))
                .andExpect(jsonPath("$[0].parcelamentoId").value(parcelamentoId.toString()))
                .andExpect(jsonPath("$[1].parcelamentoId").value(parcelamentoId.toString()));

        verify(transacaoService).criar(eq(usuarioId), any());
    }

    @Test
    void deveRejeitarRequisicaoSemOrigemOuComOrigemEDestinoIncompativeis() throws Exception {
        String base = """
                {
                  %s
                  "tipo": "DESPESA",
                  "descricao": "Compra",
                  "valor": 20.00,
                  "dataTransacao": "2026-04-01"
                }
                """;

        mockMvc.perform(post("/api/transacoes")
                        .header("Authorization", bearer(UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(base.formatted("")))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/transacoes")
                        .header("Authorization", bearer(UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(base.formatted("\"origem\": {\"tipo\": \"CARTAO\", \"id\": \""
                                + UUID.randomUUID() + "\"},\n  \"destino\": {\"contaId\": \""
                                + UUID.randomUUID() + "\"},")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveAlternarEfetivacaoDaTransacaoPrevista() throws Exception {
        UUID usuarioId = UUID.randomUUID();
        UUID transacaoId = UUID.randomUUID();
        when(transacaoService.alternarEfetivada(usuarioId, transacaoId)).thenReturn(
                new TransacaoResponse(transacaoId, null, null, null, null, null, TipoTransacao.DESPESA,
                        "Compra", new BigDecimal("10.00"), LocalDate.of(2026, 4, 1),
                        LocalDate.of(2026, 4, 1), true, null, null, null));

        mockMvc.perform(patch("/api/transacoes/{id}/efetivar", transacaoId)
                        .header("Authorization", bearer(usuarioId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.efetivada").value(true));

        verify(transacaoService).alternarEfetivada(usuarioId, transacaoId);
    }

    @Test
    void deveExcluirTransacaoComEscopoInformado() throws Exception {
        UUID usuarioId = UUID.randomUUID();
        UUID transacaoId = UUID.randomUUID();

        mockMvc.perform(delete("/api/transacoes/{id}", transacaoId)
                        .queryParam("escopo", "FUTURAS")
                        .header("Authorization", bearer(usuarioId)))
                .andExpect(status().isNoContent());

        verify(transacaoService).excluir(usuarioId, transacaoId,
                EscopoExclusaoTransacao.FUTURAS);
    }

    private String bearer(UUID usuarioId) {
        return "Bearer " + jwtService.generateToken(usuarioId, "usuario@finflow.com", "Usuário");
    }
}
