package br.com.api.dto.cartao;

import br.com.api.domain.entities.Transacao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record FaturaItemResponse(
        UUID id,
        String descricao,
        BigDecimal valor,
        LocalDate dataTransacao,
        LocalDate dataEfetivacao,
        Boolean efetivada,
        Short numeroParcela,
        Short totalParcelas
) {
    public static FaturaItemResponse from(Transacao transacao) {
        return new FaturaItemResponse(
                transacao.getId(),
                transacao.getDescricao(),
                transacao.getValor(),
                transacao.getDataTransacao(),
                transacao.getDataEfetivacao(),
                transacao.getEfetivada(),
                transacao.getNumeroParcela(),
                transacao.getTotalParcelas()
        );
    }
}
