package br.com.api.dto.cartao;

import br.com.api.domain.entities.Fatura;
import br.com.api.domain.entities.Transacao;
import br.com.api.domain.enums.StatusFatura;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record FaturaResponse(
        UUID id,
        UUID cartaoId,
        Short mesReferencia,
        Short anoReferencia,
        LocalDate dataFechamento,
        LocalDate dataVencimento,
        StatusFatura status,
        BigDecimal total,
        List<FaturaItemResponse> itens
) {
    public static FaturaResponse from(Fatura fatura, List<Transacao> transacoes) {
        List<FaturaItemResponse> itens = transacoes.stream()
                .map(FaturaItemResponse::from)
                .toList();
        BigDecimal total = transacoes.stream()
                .map(Transacao::getValor)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new FaturaResponse(
                fatura.getId(),
                fatura.getCartao().getId(),
                fatura.getMesReferencia(),
                fatura.getAnoReferencia(),
                fatura.getDataFechamento(),
                fatura.getDataVencimento(),
                fatura.getStatus(),
                total,
                itens
        );
    }
}
