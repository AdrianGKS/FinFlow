package br.com.api;

import br.com.api.domain.entities.CartoesCredito;
import br.com.api.domain.entities.Categoria;
import br.com.api.domain.entities.Conta;
import br.com.api.domain.entities.Fatura;
import br.com.api.domain.entities.Transacao;
import br.com.api.domain.entities.Usuario;
import br.com.api.domain.enums.StatusFatura;
import br.com.api.domain.enums.TipoCategoria;
import br.com.api.domain.enums.TipoConta;
import br.com.api.domain.enums.TipoTransacao;
import br.com.api.repository.CartoesCreditoRepository;
import br.com.api.repository.CategoriaRepository;
import br.com.api.repository.ContaRepository;
import br.com.api.repository.FaturaRepository;
import br.com.api.repository.TransacaoRepository;
import br.com.api.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class FinFlowApplicationTests {

    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private ContaRepository contaRepository;
    @Autowired
    private CartoesCreditoRepository cartoesCreditoRepository;
    @Autowired
    private CategoriaRepository categoriaRepository;
    @Autowired
    private FaturaRepository faturaRepository;
    @Autowired
    private TransacaoRepository transacaoRepository;

    @Test
    void contextLoads() {
    }

    @Test
    @Transactional
    void deveCalcularSaldoConsolidadoComReceitasDespesasTransferenciasEPagamentoDeFatura() {
        Usuario usuario = usuarioRepository.saveAndFlush(Usuario.builder()
                .nome("Teste")
                .email(UUID.randomUUID() + "@finflow.test")
                .senhaHash("hash")
                .build());
        Conta contaOrigem = contaRepository.saveAndFlush(Conta.builder()
                .usuario(usuario)
                .nome("Conta origem")
                .tipo(TipoConta.CONTA_CORRENTE)
                .saldoInicial(new BigDecimal("1000.00"))
                .build());
        Conta contaDestino = contaRepository.saveAndFlush(Conta.builder()
                .usuario(usuario)
                .nome("Conta destino")
                .tipo(TipoConta.CONTA_CORRENTE)
                .saldoInicial(new BigDecimal("200.00"))
                .build());
        CartoesCredito cartao = cartoesCreditoRepository.saveAndFlush(CartoesCredito.builder()
                .usuario(usuario)
                .nome("Cartão")
                .limite(new BigDecimal("5000.00"))
                .diaFechamento((short) 10)
                .diaVencimento((short) 20)
                .build());
        Fatura fatura = faturaRepository.saveAndFlush(Fatura.builder()
                .cartao(cartao)
                .mesReferencia((short) 4)
                .anoReferencia((short) 2026)
                .dataFechamento(LocalDate.of(2026, 4, 10))
                .dataVencimento(LocalDate.of(2026, 5, 20))
                .status(StatusFatura.PAGA)
                .build());

        transacaoRepository.saveAllAndFlush(List.of(
                movimento(usuario, contaOrigem, null, null, null, TipoTransacao.RECEITA, "450.00", true),
                movimento(usuario, contaOrigem, null, null, null, TipoTransacao.DESPESA, "125.50", true),
                movimento(usuario, contaOrigem, contaDestino, null, null, TipoTransacao.TRANSFERENCIA, "80.00", true),
                movimento(usuario, contaOrigem, null, null, fatura, TipoTransacao.PAGAMENTO_FATURA, "120.00", true),
                movimento(usuario, null, null, fatura, null, TipoTransacao.DESPESA, "120.00", true),
                movimento(usuario, contaOrigem, null, null, null, TipoTransacao.DESPESA, "999.00", false)
        ));

        var saldos = contaRepository.listarAtivasComSaldo(usuario.getId());

        assertThat(saldos).hasSize(2);
        assertThat(saldos.stream().filter(conta -> conta.getId().equals(contaOrigem.getId()))
                .findFirst().orElseThrow().getSaldoAtual()).isEqualByComparingTo("1124.50");
        assertThat(saldos.stream().filter(conta -> conta.getId().equals(contaDestino.getId()))
                .findFirst().orElseThrow().getSaldoAtual()).isEqualByComparingTo("280.00");
    }

    @Test
    @Transactional
    void deveSomarApenasReceitasEDespesasDoPeriodoEIgnorarFaturasPagas() {
        Usuario usuario = usuarioRepository.saveAndFlush(Usuario.builder()
                .nome("Resumo")
                .email(UUID.randomUUID() + "@finflow.test")
                .senhaHash("hash")
                .diaInicioCiclo((short) 5)
                .build());
        Conta contaOrigem = contaRepository.saveAndFlush(Conta.builder()
                .usuario(usuario)
                .nome("Conta origem")
                .tipo(TipoConta.CONTA_CORRENTE)
                .saldoInicial(BigDecimal.ZERO)
                .build());
        Conta contaDestino = contaRepository.saveAndFlush(Conta.builder()
                .usuario(usuario)
                .nome("Conta destino")
                .tipo(TipoConta.CONTA_CORRENTE)
                .saldoInicial(BigDecimal.ZERO)
                .build());
        CartoesCredito cartao = cartoesCreditoRepository.saveAndFlush(CartoesCredito.builder()
                .usuario(usuario)
                .nome("Cartão resumo")
                .limite(new BigDecimal("5000.00"))
                .diaFechamento((short) 10)
                .diaVencimento((short) 20)
                .build());
        Fatura faturaAberta = faturaRepository.saveAndFlush(Fatura.builder()
                .cartao(cartao)
                .mesReferencia((short) 4)
                .anoReferencia((short) 2026)
                .dataFechamento(LocalDate.of(2026, 4, 10))
                .dataVencimento(LocalDate.of(2026, 5, 20))
                .status(StatusFatura.ABERTA)
                .build());
        Fatura faturaPaga = faturaRepository.saveAndFlush(Fatura.builder()
                .cartao(cartao)
                .mesReferencia((short) 5)
                .anoReferencia((short) 2026)
                .dataFechamento(LocalDate.of(2026, 5, 10))
                .dataVencimento(LocalDate.of(2026, 6, 20))
                .status(StatusFatura.PAGA)
                .build());

        transacaoRepository.saveAllAndFlush(List.of(
                transacao(usuario, contaOrigem, null, null, null,
                        TipoTransacao.RECEITA, "200.00", LocalDate.of(2026, 4, 5)),
                transacao(usuario, null, null, faturaAberta, null,
                        TipoTransacao.DESPESA, "45.00", LocalDate.of(2026, 5, 4)),
                transacao(usuario, contaOrigem, contaDestino, null, null,
                        TipoTransacao.TRANSFERENCIA, "60.00", LocalDate.of(2026, 4, 15)),
                transacao(usuario, contaOrigem, null, null, faturaPaga,
                        TipoTransacao.PAGAMENTO_FATURA, "45.00", LocalDate.of(2026, 4, 15)),
                transacao(usuario, contaOrigem, null, null, null,
                        TipoTransacao.RECEITA, "100.00", LocalDate.of(2026, 5, 5))
        ));

        var resumo = transacaoRepository.somarReceitasEDespesasNoPeriodo(
                usuario.getId(), LocalDate.of(2026, 4, 5), LocalDate.of(2026, 5, 4));

        assertThat(resumo.getReceitasCiclo()).isEqualByComparingTo("200.00");
        assertThat(resumo.getDespesasCiclo()).isEqualByComparingTo("45.00");
        assertThat(faturaRepository.somarFaturasEmAberto(usuario.getId())).isEqualByComparingTo("45.00");
    }

    @Test
    @Transactional
    void deveAgruparDespesasPorCategoriaNoCicloEOrdenarPorValor() {
        Usuario usuario = usuarioRepository.saveAndFlush(Usuario.builder()
                .nome("Gráficos")
                .email(UUID.randomUUID() + "@finflow.test")
                .senhaHash("hash")
                .diaInicioCiclo((short) 5)
                .build());
        Conta conta = contaRepository.saveAndFlush(Conta.builder()
                .usuario(usuario)
                .nome("Conta gráficos")
                .tipo(TipoConta.CONTA_CORRENTE)
                .saldoInicial(BigDecimal.ZERO)
                .build());
        Categoria moradia = categoriaRepository.saveAndFlush(Categoria.builder()
                .usuario(usuario)
                .nome("Moradia")
                .tipo(TipoCategoria.DESPESA)
                .icone("house")
                .cor("#112233")
                .build());
        Categoria transporte = categoriaRepository.saveAndFlush(Categoria.builder()
                .usuario(usuario)
                .nome("Transporte")
                .tipo(TipoCategoria.DESPESA)
                .icone("bus")
                .cor("#445566")
                .build());

        transacaoRepository.saveAllAndFlush(List.of(
                transacao(usuario, conta,
                        "70.00", LocalDate.of(2026, 4, 5), moradia),
                transacao(usuario, conta,
                        "30.00", LocalDate.of(2026, 5, 4), transporte),
                transacao(usuario, conta,
                        "20.00", LocalDate.of(2026, 4, 20), null),
                transacao(usuario, conta,
                        "900.00", LocalDate.of(2026, 5, 5), moradia)
        ));

        var gastos = transacaoRepository.somarDespesasPorCategoriaNoPeriodo(
                usuario.getId(), LocalDate.of(2026, 4, 5), LocalDate.of(2026, 5, 4));

        assertThat(gastos).extracting("nome").containsExactly("Moradia", "Transporte", "Sem categoria");
        assertThat(gastos).extracting("valorTotal").containsExactly(
                new BigDecimal("70.00"), new BigDecimal("30.00"), new BigDecimal("20.00"));
        assertThat(gastos.getFirst().getIcone()).isEqualTo("house");
        assertThat(gastos.getFirst().getCor()).isEqualTo("#112233");
        assertThat(gastos.getLast().getCategoriaId()).isNull();
    }

    private Transacao movimento(
            Usuario usuario,
            Conta conta,
            Conta contaDestino,
            Fatura fatura,
            Fatura faturaPaga,
            TipoTransacao tipo,
            String valor,
            boolean efetivada
    ) {
        return Transacao.builder()
                .usuario(usuario)
                .conta(conta)
                .contaDestino(contaDestino)
                .fatura(fatura)
                .faturaPaga(faturaPaga)
                .tipo(tipo)
                .descricao(tipo.name())
                .valor(new BigDecimal(valor))
                .dataTransacao(LocalDate.of(2026, 4, 15))
                .dataEfetivacao(LocalDate.of(2026, 4, 15))
                .efetivada(efetivada)
                .build();
    }

    private Transacao transacao(
            Usuario usuario,
            Conta conta,
            Conta contaDestino,
            Fatura fatura,
            Fatura faturaPaga,
            TipoTransacao tipo,
            String valor,
            LocalDate data
    ) {
        return Transacao.builder()
                .usuario(usuario)
                .conta(conta)
                .contaDestino(contaDestino)
                .fatura(fatura)
                .faturaPaga(faturaPaga)
                .tipo(tipo)
                .descricao(tipo.name())
                .valor(new BigDecimal(valor))
                .dataTransacao(data)
                .dataEfetivacao(data)
                .efetivada(true)
                .build();
    }

    private Transacao transacao(
            Usuario usuario,
            Conta conta,
            String valor,
            LocalDate data,
            Categoria categoria
    ) {
        Transacao transacao = transacao(usuario, conta, null, null, null, TipoTransacao.DESPESA, valor, data);
        transacao.setCategoria(categoria);
        return transacao;
    }
}

