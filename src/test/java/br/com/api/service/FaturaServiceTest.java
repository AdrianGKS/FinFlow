package br.com.api.service;

import br.com.api.domain.entities.CartoesCredito;
import br.com.api.domain.entities.Fatura;
import br.com.api.domain.entities.Transacao;
import br.com.api.domain.entities.Usuario;
import br.com.api.repository.FaturaRepository;
import br.com.api.repository.TransacaoRepository;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FaturaServiceTest {

    @Mock
    private FaturaRepository faturaRepository;

    @Mock
    private TransacaoRepository transacaoRepository;

    @InjectMocks
    private FaturaService faturaService;

    @Test
    void deveCriarFaturaNaCompetenciaDoFechamentoQuandoTransacaoOcorreNoDiaDoFechamento() {
        CartoesCredito cartao = cartao((short) 10, (short) 20);
        when(faturaRepository.findByCartao_IdAndAnoReferenciaAndMesReferencia(
                cartao.getId(), (short) 2026, (short) 3)).thenReturn(Optional.empty());
        when(faturaRepository.save(any(Fatura.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Fatura fatura = faturaService.buscarOuCriarFatura(cartao, LocalDate.of(2026, 3, 10));

        assertThat(fatura.getMesReferencia()).isEqualTo((short) 3);
        assertThat(fatura.getAnoReferencia()).isEqualTo((short) 2026);
        assertThat(fatura.getDataFechamento()).isEqualTo(LocalDate.of(2026, 3, 10));
        assertThat(fatura.getDataVencimento()).isEqualTo(LocalDate.of(2026, 4, 20));
    }

    @Test
    void deveAvancarCompetenciaETratarViradaDeAno() {
        CartoesCredito cartao = cartao((short) 10, (short) 31);
        when(faturaRepository.findByCartao_IdAndAnoReferenciaAndMesReferencia(
                cartao.getId(), (short) 2027, (short) 1)).thenReturn(Optional.empty());
        when(faturaRepository.save(any(Fatura.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Fatura fatura = faturaService.buscarOuCriarFatura(cartao, LocalDate.of(2026, 12, 11));

        assertThat(fatura.getMesReferencia()).isEqualTo((short) 1);
        assertThat(fatura.getAnoReferencia()).isEqualTo((short) 2027);
        assertThat(fatura.getDataFechamento()).isEqualTo(LocalDate.of(2027, 1, 10));
        assertThat(fatura.getDataVencimento()).isEqualTo(LocalDate.of(2027, 2, 28));
    }

    @Test
    void deveAjustarFechamentoDeDiaTrintaEUmEmFevereiro() {
        CartoesCredito cartao = cartao((short) 31, (short) 31);
        when(faturaRepository.findByCartao_IdAndAnoReferenciaAndMesReferencia(
                cartao.getId(), (short) 2025, (short) 2)).thenReturn(Optional.empty());
        when(faturaRepository.save(any(Fatura.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Fatura fatura = faturaService.buscarOuCriarFatura(cartao, LocalDate.of(2025, 2, 28));

        assertThat(fatura.getMesReferencia()).isEqualTo((short) 2);
        assertThat(fatura.getDataFechamento()).isEqualTo(LocalDate.of(2025, 2, 28));
        assertThat(fatura.getDataVencimento()).isEqualTo(LocalDate.of(2025, 3, 31));
    }

    @Test
    void deveReutilizarFaturaDaMesmaCompetencia() {
        CartoesCredito cartao = cartao((short) 10, (short) 20);
        Fatura existente = Fatura.builder().cartao(cartao).mesReferencia((short) 3).anoReferencia((short) 2026).build();
        when(faturaRepository.findByCartao_IdAndAnoReferenciaAndMesReferencia(
                cartao.getId(), (short) 2026, (short) 3)).thenReturn(Optional.of(existente));

        assertThat(faturaService.buscarOuCriarFatura(cartao, LocalDate.of(2026, 3, 10))).isSameAs(existente);
        verify(faturaRepository, never()).save(any(Fatura.class));
    }

    @Test
    void deveRetornarItensETotalDaFaturaSomenteParaOUsuarioDoCartao() {
        UUID usuarioId = UUID.randomUUID();
        UUID cartaoId = UUID.randomUUID();
        CartoesCredito cartao = CartoesCredito.builder().id(cartaoId).build();
        Fatura fatura = Fatura.builder()
                .id(UUID.randomUUID())
                .cartao(cartao)
                .mesReferencia((short) 3)
                .anoReferencia((short) 2026)
                .dataFechamento(LocalDate.of(2026, 3, 10))
                .dataVencimento(LocalDate.of(2026, 4, 20))
                .build();
        Transacao item = Transacao.builder()
                .id(UUID.randomUUID())
                .descricao("Compra")
                .valor(new BigDecimal("25.50"))
                .dataTransacao(LocalDate.of(2026, 3, 5))
                .dataEfetivacao(LocalDate.of(2026, 3, 5))
                .efetivada(false)
                .build();
        when(faturaRepository.findByCartao_IdAndCartao_Usuario_IdAndAnoReferenciaAndMesReferencia(
                cartaoId, usuarioId, (short) 2026, (short) 3)).thenReturn(Optional.of(fatura));
        when(transacaoRepository.findByFatura_IdOrderByDataTransacaoAscIdAsc(fatura.getId()))
                .thenReturn(List.of(item));

        var resposta = faturaService.buscarPorCartaoECompetencia(usuarioId, cartaoId, 3, 2026);

        assertThat(resposta.total()).isEqualByComparingTo("25.50");
        assertThat(resposta.itens()).hasSize(1);
        assertThat(resposta.itens().getFirst().descricao()).isEqualTo("Compra");
        verify(faturaRepository).findByCartao_IdAndCartao_Usuario_IdAndAnoReferenciaAndMesReferencia(
                cartaoId, usuarioId, (short) 2026, (short) 3);
    }

    private CartoesCredito cartao(Short fechamento, Short vencimento) {
        return CartoesCredito.builder()
                .id(UUID.randomUUID())
                .usuario(Usuario.builder().id(UUID.randomUUID()).build())
                .nome("Cartão")
                .diaFechamento(fechamento)
                .diaVencimento(vencimento)
                .build();
    }
}
