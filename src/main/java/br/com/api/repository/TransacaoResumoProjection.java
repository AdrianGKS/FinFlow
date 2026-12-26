package br.com.api.repository;

import java.math.BigDecimal;

public interface TransacaoResumoProjection {
    BigDecimal getReceitasCiclo();

    BigDecimal getDespesasCiclo();
}
