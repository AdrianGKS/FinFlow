package br.com.api.service;

import br.com.api.domain.entities.CartoesCredito;
import br.com.api.domain.entities.Categoria;
import br.com.api.domain.entities.Conta;
import br.com.api.domain.entities.Fatura;
import br.com.api.domain.entities.Transacao;
import br.com.api.domain.entities.Usuario;
import br.com.api.domain.enums.TipoCategoria;
import br.com.api.domain.enums.TipoTransacao;
import br.com.api.dto.transacao.TransacaoRequest;
import br.com.api.exception.RegraDeNegocioException;
import br.com.api.repository.CartoesCreditoRepository;
import br.com.api.repository.CategoriaRepository;
import br.com.api.repository.ContaRepository;
import br.com.api.repository.TransacaoRepository;
import br.com.api.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransacaoServiceTest {

    @Mock
    private TransacaoRepository transacaoRepository;
    @Mock
    private ContaRepository contaRepository;
    @Mock
    private CartoesCreditoRepository cartoesCreditoRepository;
    @Mock
    private CategoriaRepository categoriaRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private FaturaService faturaService;

    @InjectMocks
    private TransacaoService transacaoService;

    private UUID usuarioId;
    private UUID contaId;

    private void configurarUsuario() {
        usuarioId = UUID.randomUUID();
        when(usuarioRepository.findById(usuarioId))
                .thenReturn(Optional.of(Usuario.builder().id(usuarioId).build()));
    }

    private void configurarConta() {
        configurarUsuario();
        contaId = UUID.randomUUID();
        when(contaRepository.findByIdAndUsuario_IdAndAtivaTrue(contaId, usuarioId))
                .thenReturn(Optional.of(Conta.builder().id(contaId).build()));
    }

    @Test
    void deveParcelarEmCentavosAjustandoRestoNaPrimeiraParcela() {
        configurarConta();
        when(transacaoRepository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));
        var resposta = transacaoService.criar(usuarioId, request(contaId, null, "100.00", 3, LocalDate.of(2026, 1, 31)));

        assertThat(resposta).hasSize(3);
        assertThat(resposta).extracting("valor")
                .containsExactly(new BigDecimal("33.34"), new BigDecimal("33.33"), new BigDecimal("33.33"));
        assertThat(resposta).extracting("numeroParcela").containsExactly((short) 1, (short) 2, (short) 3);
        assertThat(resposta).extracting("totalParcelas").containsOnly((short) 3);
        assertThat(resposta).extracting("parcelamentoId").containsOnly(resposta.getFirst().parcelamentoId());
        assertThat(resposta.getFirst().parcelamentoId()).isNotNull();
        assertThat(resposta).extracting("dataEfetivacao").containsExactly(
                LocalDate.of(2026, 1, 31), LocalDate.of(2026, 2, 28), LocalDate.of(2026, 3, 31));
        assertThat(resposta).extracting("dataTransacao").containsOnly(LocalDate.of(2026, 1, 31));
        verify(faturaService, never()).buscarOuCriarFatura(any(), any());
    }

    @Test
    void deveVincularCadaParcelaDoCartaoAFaturaCorrespondente() {
        configurarUsuario();
        when(transacaoRepository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));
        UUID cartaoId = UUID.randomUUID();
        CartoesCredito cartao = CartoesCredito.builder().id(cartaoId).build();
        when(cartoesCreditoRepository.findByIdAndUsuario_IdAndAtivoTrue(cartaoId, usuarioId))
                .thenReturn(Optional.of(cartao));
        when(faturaService.buscarOuCriarFatura(eq(cartao), any(LocalDate.class)))
                .thenAnswer(invocation -> Fatura.builder()
                        .id(UUID.randomUUID())
                        .cartao(cartao)
                        .dataFechamento(invocation.getArgument(1))
                        .build());

        var resposta = transacaoService.criar(usuarioId,
                request(null, cartaoId, "60.00", 2, LocalDate.of(2026, 1, 11)));

        assertThat(resposta).hasSize(2);
        assertThat(resposta).extracting("faturaId").doesNotContainNull().doesNotHaveDuplicates();
        assertThat(resposta).extracting("dataEfetivacao")
                .containsExactly(LocalDate.of(2026, 1, 11), LocalDate.of(2026, 2, 11));
        assertThat(resposta).extracting("dataTransacao").containsOnly(LocalDate.of(2026, 1, 11));
        verify(faturaService).buscarOuCriarFatura(cartao, LocalDate.of(2026, 1, 11));
        verify(faturaService).buscarOuCriarFatura(cartao, LocalDate.of(2026, 2, 11));
    }

    @Test
    void deveRejeitarDestinoAusenteOuDuplicado() {
        assertThatThrownBy(() -> transacaoService.criar(usuarioId,
                request(null, null, "10.00", 1, LocalDate.of(2026, 1, 1))))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("exatamente um destino");

        assertThatThrownBy(() -> transacaoService.criar(usuarioId,
                request(UUID.randomUUID(), UUID.randomUUID(), "10.00", 1, LocalDate.of(2026, 1, 1))))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("exatamente um destino");
        verifyNoInteractions(usuarioRepository, transacaoRepository);
    }

    @Test
    void deveDeixarParcelamentoNuloEmLancamentoAvista() {
        configurarConta();
        when(transacaoRepository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));
        var resposta = transacaoService.criar(usuarioId, request(contaId, null, "10.00", 1, LocalDate.of(2026, 1, 1)));

        assertThat(resposta).hasSize(1);
        assertThat(resposta.getFirst().parcelamentoId()).isNull();
        assertThat(resposta.getFirst().numeroParcela()).isNull();
        assertThat(resposta.getFirst().totalParcelas()).isNull();
    }

    @Test
    void deveRecusarParcelasComValorMenorQueUmCentavo() {
        configurarConta();
        assertThatThrownBy(() -> transacaoService.criar(usuarioId,
                request(contaId, null, "0.01", 2, LocalDate.of(2026, 1, 1))))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("R$ 0,01");
        verify(transacaoRepository, never()).saveAll(any());
    }

    @Test
    void deveRecusarCategoriaDeTipoDiferenteDaTransacao() {
        configurarConta();
        UUID categoriaId = UUID.randomUUID();
        when(categoriaRepository.findByIdAndUsuario_IdAndAtivaTrue(categoriaId, usuarioId))
                .thenReturn(Optional.of(Categoria.builder().tipo(TipoCategoria.RECEITA).build()));
        TransacaoRequest request = new TransacaoRequest(
                contaId, null, categoriaId, TipoTransacao.DESPESA, "Compra", new BigDecimal("10.00"),
                LocalDate.of(2026, 1, 1), (short) 1, false);

        assertThatThrownBy(() -> transacaoService.criar(usuarioId, request))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("não corresponde");
        verify(transacaoRepository, never()).saveAll(any());
    }

    @Test
    void deveCriarTransferenciaEntreContasDoMesmoUsuario() {
        configurarUsuario();
        UUID contaDestinoId = UUID.randomUUID();
        contaId = UUID.randomUUID();
        Conta contaOrigem = Conta.builder().id(contaId).build();
        Conta contaDestino = Conta.builder().id(contaDestinoId).build();
        when(contaRepository.findByIdAndUsuario_IdAndAtivaTrue(contaId, usuarioId))
                .thenReturn(Optional.of(contaOrigem));
        when(contaRepository.findByIdAndUsuario_IdAndAtivaTrue(contaDestinoId, usuarioId))
                .thenReturn(Optional.of(contaDestino));
        when(transacaoRepository.save(any(Transacao.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TransacaoRequest request = new TransacaoRequest(
                contaId, contaDestinoId, null, null, TipoTransacao.TRANSFERENCIA, "Transferência",
                new BigDecimal("125.50"), LocalDate.of(2026, 1, 10), (short) 1, true);

        var respostas = transacaoService.criar(usuarioId, request);

        assertThat(respostas).hasSize(1);
        assertThat(respostas.getFirst().tipo()).isEqualTo(TipoTransacao.TRANSFERENCIA);
        assertThat(respostas.getFirst().contaId()).isEqualTo(contaId);
        assertThat(respostas.getFirst().contaDestinoId()).isEqualTo(contaDestinoId);
        verify(transacaoRepository).save(argThat(transacao ->
                transacao.getTipo() == TipoTransacao.TRANSFERENCIA
                        && transacao.getConta().getId().equals(contaId)
                        && transacao.getContaDestino().getId().equals(contaDestinoId)
                        && transacao.getEfetivada()));
    }

    @Test
    void deveRecusarTransferenciaParaAMesmaConta() {
        usuarioId = UUID.randomUUID();
        UUID contaDestinoId = contaId = UUID.randomUUID();

        TransacaoRequest request = new TransacaoRequest(
                contaId, contaDestinoId, null, null, TipoTransacao.TRANSFERENCIA, "Transferência",
                new BigDecimal("10.00"), LocalDate.of(2026, 1, 10), (short) 1, true);

        assertThatThrownBy(() -> transacaoService.criar(usuarioId, request))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("diferentes");
        verify(transacaoRepository, never()).save(any());
    }

    private TransacaoRequest request(UUID conta, UUID cartao, String valor, int parcelas, LocalDate data) {
        return new TransacaoRequest(
                conta,
                cartao,
                null,
                TipoTransacao.DESPESA,
                "  Compra  ",
                new BigDecimal(valor),
                data,
                (short) parcelas,
                false
        );
    }
}
