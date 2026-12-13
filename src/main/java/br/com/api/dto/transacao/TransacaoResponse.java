package br.com.api.dto.transacao;

import br.com.api.domain.entities.Transacao;
import br.com.api.domain.enums.TipoTransacao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record TransacaoResponse(
        UUID id,
        UUID contaId,
        UUID contaDestinoId,
        UUID cartaoId,
        UUID faturaId,
        UUID categoriaId,
        TipoTransacao tipo,
        String descricao,
        BigDecimal valor,
        LocalDate dataTransacao,
        LocalDate dataEfetivacao,
        Boolean efetivada,
        UUID parcelamentoId,
        Short numeroParcela,
        Short totalParcelas
) {
    public TransacaoResponse(
            UUID id,
            UUID contaId,
            UUID cartaoId,
            UUID faturaId,
            UUID categoriaId,
            TipoTransacao tipo,
            String descricao,
            BigDecimal valor,
            LocalDate dataTransacao,
            LocalDate dataEfetivacao,
            Boolean efetivada,
            UUID parcelamentoId,
            Short numeroParcela,
            Short totalParcelas
    ) {
        this(id, contaId, null, cartaoId, faturaId, categoriaId, tipo, descricao, valor,
                dataTransacao, dataEfetivacao, efetivada, parcelamentoId, numeroParcela, totalParcelas);
    }

    public static TransacaoResponse from(Transacao transacao) {
        return new TransacaoResponse(
                transacao.getId(),
                transacao.getConta() == null ? null : transacao.getConta().getId(),
                transacao.getContaDestino() == null ? null : transacao.getContaDestino().getId(),
                transacao.getFatura() == null ? null : transacao.getFatura().getCartao().getId(),
                transacao.getFatura() == null ? null : transacao.getFatura().getId(),
                transacao.getCategoria() == null ? null : transacao.getCategoria().getId(),
                transacao.getTipo(),
                transacao.getDescricao(),
                transacao.getValor(),
                transacao.getDataTransacao(),
                transacao.getDataEfetivacao(),
                transacao.getEfetivada(),
                transacao.getParcelamentoId(),
                transacao.getNumeroParcela(),
                transacao.getTotalParcelas()
        );
    }
}
