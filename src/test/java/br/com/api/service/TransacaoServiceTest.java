package br.com.api.service;

import br.com.api.domain.entities.CartoesCredito;
import br.com.api.domain.entities.Categoria;
import br.com.api.domain.entities.Conta;
import br.com.api.domain.entities.Fatura;
import br.com.api.domain.entities.Transacao;
import br.com.api.domain.entities.Usuario;
import br.com.api.domain.enums.EscopoExclusaoTransacao;
import br.com.api.domain.enums.TipoCategoria;
import br.com.api.domain.enums.TipoTransacao;
import br.com.api.dto.transacao.TransacaoRequest;
import br.com.api.dto.transacao.TransacaoResponse;
import br.com.api.exception.ConflitoException;
import br.com.api.exception.RegraDeNegocioException;
import br.com.api.repository.CartoesCreditoRepository;
import br.com.api.repository.CategoriaRepository;
import br.com.api.repository.ContaRepository;
import br.com.api.repository.TransacaoRepository;
import br.com.api.repository.UsuarioRepository;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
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
    void deveListarTransacoesPaginadasComFiltrosEOrdenacaoRecebidos() {
        UUID usuarioConsultaId = UUID.randomUUID();
        LocalDate dataInicio = LocalDate.of(2026, 1, 1);
        LocalDate dataFim = LocalDate.of(2026, 1, 31);
        UUID contaConsultaId = UUID.randomUUID();
        UUID cartaoConsultaId = UUID.randomUUID();
        UUID categoriaConsultaId = UUID.randomUUID();
        Pageable pageable = PageRequest.of(1, 10, Sort.by(Sort.Direction.ASC, "valor"));
        Transacao transacao = Transacao.builder()
                .id(UUID.randomUUID())
                .tipo(TipoTransacao.DESPESA)
                .descricao("Compra")
                .valor(new BigDecimal("25.50"))
                .dataTransacao(dataInicio)
                .dataEfetivacao(dataInicio.plusDays(1))
                .efetivada(false)
                .build();
        when(transacaoRepository.findAll(
                org.mockito.ArgumentMatchers.<Specification<Transacao>>any(), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(transacao), pageable, 11));

        var pagina = transacaoService.listar(usuarioConsultaId, dataInicio, dataFim,
                contaConsultaId, cartaoConsultaId, categoriaConsultaId, TipoTransacao.DESPESA, false, pageable);

        assertThat(pagina.getContent()).containsExactly(TransacaoResponse.from(transacao));
        assertThat(pagina.getNumber()).isEqualTo(1);
        assertThat(pagina.getSize()).isEqualTo(10);
        assertThat(pagina.getTotalElements()).isEqualTo(11);
        assertThat(pagina.getTotalPages()).isEqualTo(2);

        verify(transacaoRepository).findAll(
                org.mockito.ArgumentMatchers.<Specification<Transacao>>any(), eq(pageable));
        verifyNoInteractions(contaRepository, cartoesCreditoRepository, categoriaRepository,
                usuarioRepository, faturaService);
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
    void deveVincularReceitaAContaDoDestino() {
        configurarConta();
        when(transacaoRepository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));
        TransacaoRequest request = new TransacaoRequest(
                TipoTransacao.RECEITA, "Salário", new BigDecimal("2500.00"), LocalDate.of(2026, 1, 5),
                null, new TransacaoRequest.Destino(contaId), null, null, true);

        var resposta = transacaoService.criar(usuarioId, request);

        assertThat(resposta).hasSize(1);
        assertThat(resposta.getFirst().contaId()).isEqualTo(contaId);
        assertThat(resposta.getFirst().tipo()).isEqualTo(TipoTransacao.RECEITA);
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
    void deveRejeitarOrigemAusenteOuCombinacaoIncompativel() {
        assertThatThrownBy(() -> transacaoService.criar(usuarioId,
                request(null, null, "10.00", 1, LocalDate.of(2026, 1, 1))))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Origem e destino");

        assertThatThrownBy(() -> transacaoService.criar(usuarioId,
                new TransacaoRequest(TipoTransacao.DESPESA, "Compra", new BigDecimal("10.00"),
                        LocalDate.of(2026, 1, 1),
                        new TransacaoRequest.Origem(TransacaoRequest.Origem.Tipo.CARTAO, UUID.randomUUID()),
                        new TransacaoRequest.Destino(UUID.randomUUID()), null, null, false)))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Origem e destino");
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
                TipoTransacao.DESPESA, "Compra", new BigDecimal("10.00"), LocalDate.of(2026, 1, 1),
                new TransacaoRequest.Origem(TransacaoRequest.Origem.Tipo.CONTA, contaId),
                null, categoriaId, new TransacaoRequest.Parcelamento((short) 1), false);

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
                TipoTransacao.TRANSFERENCIA, "Transferência", new BigDecimal("125.50"),
                LocalDate.of(2026, 1, 10),
                new TransacaoRequest.Origem(TransacaoRequest.Origem.Tipo.CONTA, contaId),
                new TransacaoRequest.Destino(contaDestinoId), null,
                new TransacaoRequest.Parcelamento((short) 1), true);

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
                TipoTransacao.TRANSFERENCIA, "Transferência", new BigDecimal("10.00"),
                LocalDate.of(2026, 1, 10),
                new TransacaoRequest.Origem(TransacaoRequest.Origem.Tipo.CONTA, contaId),
                new TransacaoRequest.Destino(contaDestinoId), null,
                new TransacaoRequest.Parcelamento((short) 1), true);

        assertThatThrownBy(() -> transacaoService.criar(usuarioId, request))
                .isInstanceOf(RegraDeNegocioException.class)
                .hasMessageContaining("diferentes");
        verify(transacaoRepository, never()).save(any());
    }

    @Test
    void deveAlternarEfetivacaoDaTransacaoPrevista() {
        usuarioId = UUID.randomUUID();
        UUID transacaoId = UUID.randomUUID();
        Transacao transacao = Transacao.builder()
                .id(transacaoId)
                .tipo(TipoTransacao.DESPESA)
                .efetivada(false)
                .build();
        when(transacaoRepository.findByIdAndUsuario_Id(transacaoId, usuarioId))
                .thenReturn(Optional.of(transacao));

        var resposta = transacaoService.alternarEfetivada(usuarioId, transacaoId);

        assertThat(resposta.efetivada()).isTrue();
        verify(transacaoRepository).findByIdAndUsuario_Id(transacaoId, usuarioId);
    }

    @Test
    void deveImpedirAlteracaoDeLancamentoEmFaturaPaga() {
        usuarioId = UUID.randomUUID();
        UUID transacaoId = UUID.randomUUID();
        UUID faturaId = UUID.randomUUID();
        Transacao transacao = Transacao.builder()
                .id(transacaoId)
                .tipo(TipoTransacao.DESPESA)
                .efetivada(false)
                .fatura(Fatura.builder().id(faturaId).build())
                .build();
        when(transacaoRepository.findByIdAndUsuario_Id(transacaoId, usuarioId))
                .thenReturn(Optional.of(transacao));
        doThrow(new ConflitoException("Estorne o pagamento"))
                .when(faturaService).validarFaturaNaoPagaParaAlteracao(usuarioId, faturaId);

        assertThatThrownBy(() -> transacaoService.alternarEfetivada(usuarioId, transacaoId))
                .isInstanceOf(ConflitoException.class);
        assertThat(transacao.getEfetivada()).isFalse();
    }

    @Test
    void deveExcluirSomenteParcelaSelecionadaEAsFuturasNoEscopoFuturas() {
        usuarioId = UUID.randomUUID();
        UUID transacaoId = UUID.randomUUID();
        UUID parcelamentoId = UUID.randomUUID();
        Transacao parcelaDois = Transacao.builder()
                .id(transacaoId)
                .tipo(TipoTransacao.DESPESA)
                .parcelamentoId(parcelamentoId)
                .numeroParcela((short) 2)
                .build();
        Transacao parcelaTres = Transacao.builder()
                .id(UUID.randomUUID())
                .tipo(TipoTransacao.DESPESA)
                .parcelamentoId(parcelamentoId)
                .numeroParcela((short) 3)
                .build();
        when(transacaoRepository.findByIdAndUsuario_Id(transacaoId, usuarioId))
                .thenReturn(Optional.of(parcelaDois));
        when(transacaoRepository
                .findByParcelamentoIdAndUsuario_IdAndNumeroParcelaGreaterThanEqualOrderByNumeroParcelaAsc(
                        parcelamentoId, usuarioId, (short) 2))
                .thenReturn(List.of(parcelaDois, parcelaTres));

        transacaoService.excluir(usuarioId, transacaoId, EscopoExclusaoTransacao.FUTURAS);

        verify(transacaoRepository).deleteAll(argThat(transacoes -> {
            List<Transacao> selecionadas = new ArrayList<>();
            transacoes.forEach(selecionadas::add);
            return selecionadas.size() == 2
                    && selecionadas.contains(parcelaDois)
                    && selecionadas.contains(parcelaTres);
        }));
    }

    @Test
    void deveExcluirSomenteUmaParcelaNoEscopoUnica() {
        usuarioId = UUID.randomUUID();
        UUID transacaoId = UUID.randomUUID();
        Transacao transacao = Transacao.builder()
                .id(transacaoId)
                .tipo(TipoTransacao.DESPESA)
                .parcelamentoId(UUID.randomUUID())
                .numeroParcela((short) 2)
                .build();
        when(transacaoRepository.findByIdAndUsuario_Id(transacaoId, usuarioId))
                .thenReturn(Optional.of(transacao));

        transacaoService.excluir(usuarioId, transacaoId, EscopoExclusaoTransacao.UNICA);

        verify(transacaoRepository).deleteAll(List.of(transacao));
        verify(transacaoRepository, never())
                .findByParcelamentoIdAndUsuario_Id(transacao.getParcelamentoId(), usuarioId);
    }

    @Test
    void deveExcluirTodasAsParcelasNoEscopoTodas() {
        usuarioId = UUID.randomUUID();
        UUID transacaoId = UUID.randomUUID();
        UUID parcelamentoId = UUID.randomUUID();
        Transacao primeiraParcela = Transacao.builder()
                .id(transacaoId)
                .tipo(TipoTransacao.DESPESA)
                .parcelamentoId(parcelamentoId)
                .numeroParcela((short) 1)
                .build();
        Transacao segundaParcela = Transacao.builder()
                .id(UUID.randomUUID())
                .tipo(TipoTransacao.DESPESA)
                .parcelamentoId(parcelamentoId)
                .numeroParcela((short) 2)
                .build();
        when(transacaoRepository.findByIdAndUsuario_Id(transacaoId, usuarioId))
                .thenReturn(Optional.of(primeiraParcela));
        when(transacaoRepository.findByParcelamentoIdAndUsuario_Id(parcelamentoId, usuarioId))
                .thenReturn(List.of(primeiraParcela, segundaParcela));

        transacaoService.excluir(usuarioId, transacaoId, EscopoExclusaoTransacao.TODAS);

        verify(transacaoRepository).deleteAll(List.of(primeiraParcela, segundaParcela));
    }

    @Test
    void deveImpedirExclusaoDeParcelamentoSeUmaParcelaEstiverEmFaturaPaga() {
        usuarioId = UUID.randomUUID();
        UUID transacaoId = UUID.randomUUID();
        UUID faturaId = UUID.randomUUID();
        UUID parcelamentoId = UUID.randomUUID();
        Transacao parcela = Transacao.builder()
                .id(transacaoId)
                .tipo(TipoTransacao.DESPESA)
                .parcelamentoId(parcelamentoId)
                .numeroParcela((short) 1)
                .fatura(Fatura.builder().id(faturaId).build())
                .build();
        when(transacaoRepository.findByIdAndUsuario_Id(transacaoId, usuarioId))
                .thenReturn(Optional.of(parcela));
        when(transacaoRepository.findByParcelamentoIdAndUsuario_Id(parcelamentoId, usuarioId))
                .thenReturn(List.of(parcela));
        doThrow(new ConflitoException("Estorne o pagamento"))
                .when(faturaService).validarFaturaNaoPagaParaAlteracao(usuarioId, faturaId);

        assertThatThrownBy(() -> transacaoService.excluir(usuarioId, transacaoId, EscopoExclusaoTransacao.TODAS))
                .isInstanceOf(ConflitoException.class);
        verify(transacaoRepository, never()).deleteAll(anyIterable());
    }

    private TransacaoRequest request(UUID conta, UUID cartao, String valor, int parcelas, LocalDate data) {
        TransacaoRequest.Origem origem = conta == null && cartao == null
                ? null
                : cartao == null
                        ? new TransacaoRequest.Origem(TransacaoRequest.Origem.Tipo.CONTA, conta)
                        : new TransacaoRequest.Origem(TransacaoRequest.Origem.Tipo.CARTAO, cartao);
        return new TransacaoRequest(
                TipoTransacao.DESPESA,
                "  Compra  ",
                new BigDecimal(valor),
                data,
                origem,
                null,
                null,
                new TransacaoRequest.Parcelamento((short) parcelas),
                false
        );
    }
}
