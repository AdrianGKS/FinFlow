package br.com.api.dto.conta;

import br.com.api.domain.enums.TipoConta;
import br.com.api.repository.ContaSaldoProjection;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

public record ContaResponse(
        UUID id,
        String nome,
        TipoConta tipo,
        BigDecimal saldoInicial,
        BigDecimal saldoAtual,
        Boolean ativa,
        OffsetDateTime criadoEm
) {
    public static ContaResponse from(ContaSaldoProjection conta) {
        return new ContaResponse(
                conta.getId(),
                conta.getNome(),
                TipoConta.valueOf(conta.getTipo()),
                conta.getSaldoInicial(),
                conta.getSaldoAtual(),
                conta.getAtiva(),
                conta.getCriadoEm().atOffset(ZoneOffset.UTC)
        );
    }
}
