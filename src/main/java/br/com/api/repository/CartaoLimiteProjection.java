package br.com.api.repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public interface CartaoLimiteProjection {
    UUID getId();

    String getNome();

    BigDecimal getLimiteTotal();

    BigDecimal getLimiteUtilizado();

    BigDecimal getLimiteDisponivel();

    Short getDiaFechamento();

    Short getDiaVencimento();

    Boolean getAtivo();

    Instant getCriadoEm();
}
