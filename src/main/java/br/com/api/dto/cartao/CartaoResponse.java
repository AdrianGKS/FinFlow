package br.com.api.dto.cartao;

import br.com.api.repository.CartaoLimiteProjection;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

public record CartaoResponse(
        UUID id,
        String nome,
        BigDecimal limiteTotal,
        BigDecimal limiteUtilizado,
        BigDecimal limiteDisponivel,
        Short diaFechamento,
        Short diaVencimento,
        Boolean ativo,
        OffsetDateTime criadoEm
) {
    public static CartaoResponse from(CartaoLimiteProjection cartao) {
        return new CartaoResponse(
                cartao.getId(),
                cartao.getNome(),
                cartao.getLimiteTotal(),
                cartao.getLimiteUtilizado(),
                cartao.getLimiteDisponivel(),
                cartao.getDiaFechamento(),
                cartao.getDiaVencimento(),
                cartao.getAtivo(),
                cartao.getCriadoEm().atOffset(ZoneOffset.UTC)
        );
    }
}
