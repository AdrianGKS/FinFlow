package br.com.api.service;

import br.com.api.domain.entities.CartoesCredito;
import br.com.api.domain.entities.Conta;
import br.com.api.domain.entities.Fatura;
import br.com.api.domain.entities.Transacao;
import br.com.api.domain.enums.StatusFatura;
import br.com.api.domain.enums.TipoTransacao;
import br.com.api.dto.cartao.FaturaResponse;
import br.com.api.exception.ConflitoException;
import br.com.api.exception.RecursoNaoEncontradoException;
import br.com.api.exception.RegraDeNegocioException;
import br.com.api.repository.ContaRepository;
import br.com.api.repository.FaturaRepository;
import br.com.api.repository.TransacaoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

@Service
public class FaturaService {

    private final FaturaRepository faturaRepository;
    private final TransacaoRepository transacaoRepository;
    private final ContaRepository contaRepository;

    public FaturaService(
            FaturaRepository faturaRepository,
            TransacaoRepository transacaoRepository,
            ContaRepository contaRepository
    ) {
        this.faturaRepository = faturaRepository;
        this.transacaoRepository = transacaoRepository;
        this.contaRepository = contaRepository;
    }

    @Transactional
    public Fatura buscarOuCriarFatura(CartoesCredito cartao, LocalDate dataTransacao) {
        YearMonth competencia = YearMonth.from(dataTransacao);
        int diaFechamento = Math.min(cartao.getDiaFechamento(), competencia.lengthOfMonth());
        if (dataTransacao.getDayOfMonth() > diaFechamento) {
            competencia = competencia.plusMonths(1);
        }
        if (competencia.getYear() < 2000 || competencia.getYear() > Short.MAX_VALUE) {
            throw new RegraDeNegocioException("A data da transação produz uma competência inválida.");
        }

        YearMonth competenciaFatura = competencia;
        Short ano = (short) competenciaFatura.getYear();
        Short mes = (short) competenciaFatura.getMonthValue();
        return faturaRepository.findByCartao_IdAndAnoReferenciaAndMesReferencia(cartao.getId(), ano, mes)
                .orElseGet(() -> criarFatura(cartao, competenciaFatura));
    }

    @Transactional(readOnly = true)
    public FaturaResponse buscarPorCartaoECompetencia(UUID usuarioId, UUID cartaoId, int mes, int ano) {
        if (mes < 1 || mes > 12 || ano < 2000 || ano > Short.MAX_VALUE) {
            throw new RegraDeNegocioException("A competência informada é inválida.");
        }

        Fatura fatura = faturaRepository.findByCartao_IdAndCartao_Usuario_IdAndAnoReferenciaAndMesReferencia(
                        cartaoId, usuarioId, (short) ano, (short) mes)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Fatura não encontrada."));
        List<Transacao> transacoes = transacaoRepository.findByFatura_IdOrderByDataTransacaoAscIdAsc(fatura.getId());
        return FaturaResponse.from(fatura, transacoes);
    }

    @Transactional
    public void pagar(UUID usuarioId, UUID faturaId, UUID contaId) {
        Fatura fatura = buscarFaturaBloqueada(usuarioId, faturaId);
        if (fatura.getStatus() == StatusFatura.PAGA
                || transacaoRepository.findByFaturaPaga_Id(faturaId).isPresent()) {
            throw new ConflitoException("Esta fatura já foi paga.");
        }

        Conta conta = contaRepository.findByIdAndUsuario_IdAndAtivaTrue(contaId, usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Conta não encontrada."));
        List<Transacao> itens = transacaoRepository.findByFatura_IdOrderByDataTransacaoAscIdAsc(faturaId);
        BigDecimal total = itens.stream()
                .map(Transacao::getValor)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total.signum() <= 0) {
            throw new RegraDeNegocioException("Não é possível pagar uma fatura sem lançamentos.");
        }

        LocalDate hoje = LocalDate.now();
        Transacao pagamento = Transacao.builder()
                .usuario(fatura.getCartao().getUsuario())
                .conta(conta)
                .faturaPaga(fatura)
                .tipo(TipoTransacao.PAGAMENTO_FATURA)
                .descricao(String.format("Pagamento da fatura %02d/%d",
                        fatura.getMesReferencia(), fatura.getAnoReferencia()))
                .valor(total)
                .dataTransacao(hoje)
                .dataEfetivacao(hoje)
                .efetivada(true)
                .build();

        transacaoRepository.save(pagamento);
        fatura.setStatus(StatusFatura.PAGA);
    }

    @Transactional
    public void estornarPagamento(UUID usuarioId, UUID faturaId) {
        Fatura fatura = buscarFaturaBloqueada(usuarioId, faturaId);
        if (fatura.getStatus() != StatusFatura.PAGA) {
            throw new ConflitoException("Esta fatura não possui pagamento para estornar.");
        }

        Transacao pagamento = transacaoRepository.findByFaturaPaga_Id(faturaId)
                .orElseThrow(() -> new ConflitoException("O pagamento desta fatura não foi encontrado."));
        transacaoRepository.delete(pagamento);
        fatura.setStatus(StatusFatura.ABERTA);
    }

    @Transactional
    public void validarFaturaNaoPagaParaAlteracao(UUID usuarioId, UUID faturaId) {
        Fatura fatura = buscarFaturaBloqueada(usuarioId, faturaId);
        if (fatura.getStatus() == StatusFatura.PAGA
                || transacaoRepository.findByFaturaPaga_Id(faturaId).isPresent()) {
            throw new ConflitoException("Estorne o pagamento da fatura antes de alterar ou excluir seus lançamentos.");
        }
    }

    private Fatura buscarFaturaBloqueada(UUID usuarioId, UUID faturaId) {
        return faturaRepository.findByIdAndCartao_Usuario_Id(faturaId, usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Fatura não encontrada."));
    }

    private Fatura criarFatura(CartoesCredito cartao, YearMonth competencia) {
        LocalDate dataFechamento = competencia.atDay(Math.min(cartao.getDiaFechamento(), competencia.lengthOfMonth()));
        YearMonth competenciaVencimento = competencia.plusMonths(1);
        LocalDate dataVencimento = competenciaVencimento.atDay(
                Math.min(cartao.getDiaVencimento(), competenciaVencimento.lengthOfMonth()));

        return faturaRepository.save(Fatura.builder()
                .cartao(cartao)
                .mesReferencia((short) competencia.getMonthValue())
                .anoReferencia((short) competencia.getYear())
                .dataFechamento(dataFechamento)
                .dataVencimento(dataVencimento)
                .status(StatusFatura.ABERTA)
                .build());
    }
}
