package br.com.api.service;

import br.com.api.domain.entities.CartoesCredito;
import br.com.api.domain.entities.Fatura;
import br.com.api.domain.entities.Transacao;
import br.com.api.domain.enums.StatusFatura;
import br.com.api.dto.cartao.FaturaResponse;
import br.com.api.exception.RecursoNaoEncontradoException;
import br.com.api.exception.RegraDeNegocioException;
import br.com.api.repository.FaturaRepository;
import br.com.api.repository.TransacaoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

@Service
public class FaturaService {

    private final FaturaRepository faturaRepository;
    private final TransacaoRepository transacaoRepository;

    public FaturaService(FaturaRepository faturaRepository, TransacaoRepository transacaoRepository) {
        this.faturaRepository = faturaRepository;
        this.transacaoRepository = transacaoRepository;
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
