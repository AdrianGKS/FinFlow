package br.com.api.dto.dashboard;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ResumoDashboardResponse(
        LocalDate dataInicio,
        LocalDate dataFim,
        BigDecimal saldoAtualTotal,
        BigDecimal receitasCiclo,
        BigDecimal despesasCiclo,
        BigDecimal faturasEmAberto,
        BigDecimal previsaoFechamento
) {
}
