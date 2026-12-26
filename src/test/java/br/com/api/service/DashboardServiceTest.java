package br.com.api.service;

import br.com.api.domain.entities.Usuario;
import br.com.api.repository.GastoPorCategoriaProjection;
import br.com.api.exception.RegraDeNegocioException;
import br.com.api.repository.ContaRepository;
import br.com.api.repository.ContaSaldoProjection;
import br.com.api.repository.FaturaRepository;
import br.com.api.repository.TransacaoRepository;
import br.com.api.repository.TransacaoResumoProjection;
import br.com.api.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private ContaRepository contaRepository;
    @Mock
    private FaturaRepository faturaRepository;
    @Mock
    private TransacaoRepository transacaoRepository;
    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private DashboardService dashboardService;

    @Test
    void deveCalcularResumoNoCicloConfiguradoEProjetarSaldoDeFechamento() {
        UUID usuarioId = UUID.randomUUID();
        when(usuarioRepository.findById(usuarioId)).thenReturn(Optional.of(
                Usuario.builder().diaInicioCiclo((short) 31).build()));
        ContaSaldoProjection conta = mock(ContaSaldoProjection.class);
        when(conta.getSaldoAtual()).thenReturn(new BigDecimal("1000.00"));
        when(contaRepository.listarAtivasComSaldo(usuarioId)).thenReturn(List.of(conta));
        TransacaoResumoProjection transacoes = mock(TransacaoResumoProjection.class);
        when(transacoes.getReceitasCiclo()).thenReturn(new BigDecimal("500.00"));
        when(transacoes.getDespesasCiclo()).thenReturn(new BigDecimal("200.00"));
        when(transacaoRepository.somarReceitasEDespesasNoPeriodo(
                usuarioId, LocalDate.of(2026, 1, 31), LocalDate.of(2026, 2, 27)))
                .thenReturn(transacoes);
        when(faturaRepository.somarFaturasEmAberto(usuarioId)).thenReturn(new BigDecimal("350.00"));

        var resumo = dashboardService.resumo(usuarioId, 1, 2026);

        assertThat(resumo.dataInicio()).isEqualTo(LocalDate.of(2026, 1, 31));
        assertThat(resumo.dataFim()).isEqualTo(LocalDate.of(2026, 2, 27));
        assertThat(resumo.saldoAtualTotal()).isEqualByComparingTo("1000.00");
        assertThat(resumo.receitasCiclo()).isEqualByComparingTo("500.00");
        assertThat(resumo.despesasCiclo()).isEqualByComparingTo("200.00");
        assertThat(resumo.faturasEmAberto()).isEqualByComparingTo("350.00");
        assertThat(resumo.previsaoFechamento()).isEqualByComparingTo("1300.00");
        verify(transacaoRepository).somarReceitasEDespesasNoPeriodo(
                usuarioId, LocalDate.of(2026, 1, 31), LocalDate.of(2026, 2, 27));
    }

    @Test
    void deveRejeitarCompetenciaInvalida() {
        assertThatThrownBy(() -> dashboardService.resumo(UUID.randomUUID(), 13, 2026))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessage("A competência informada é inválida.");
    }

    @Test
    void deveCalcularPercentuaisDeGastosNoCicloEManterOrdemDoMaiorParaOMenor() {
        UUID usuarioId = UUID.randomUUID();
        when(usuarioRepository.findById(usuarioId)).thenReturn(Optional.of(
                Usuario.builder().diaInicioCiclo((short) 31).build()));
        GastoPorCategoriaProjection maiorGasto = gasto("Moradia", "350.00");
        GastoPorCategoriaProjection menorGasto = gasto("Transporte", "150.00");
        when(transacaoRepository.somarDespesasPorCategoriaNoPeriodo(
                usuarioId, LocalDate.of(2026, 1, 31), LocalDate.of(2026, 2, 27)))
                .thenReturn(List.of(maiorGasto, menorGasto));

        var gastos = dashboardService.gastosPorCategoria(usuarioId, 1, 2026);

        assertThat(gastos).extracting("nome").containsExactly("Moradia", "Transporte");
        assertThat(gastos).extracting("valorTotal").containsExactly(
                new BigDecimal("350.00"), new BigDecimal("150.00"));
        assertThat(gastos).extracting("percentual").containsExactly(
                new BigDecimal("70.00"), new BigDecimal("30.00"));
        verify(transacaoRepository).somarDespesasPorCategoriaNoPeriodo(
                usuarioId, LocalDate.of(2026, 1, 31), LocalDate.of(2026, 2, 27));
    }

    private GastoPorCategoriaProjection gasto(String nome, String valor) {
        GastoPorCategoriaProjection gasto = mock(GastoPorCategoriaProjection.class);
        when(gasto.getNome()).thenReturn(nome);
        when(gasto.getValorTotal()).thenReturn(new BigDecimal(valor));
        return gasto;
    }
}
