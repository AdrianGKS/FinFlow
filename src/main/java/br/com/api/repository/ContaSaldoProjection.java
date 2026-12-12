package br.com.api.repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public interface ContaSaldoProjection {
    UUID getId();

    String getNome();

    String getTipo();

    BigDecimal getSaldoInicial();

    BigDecimal getSaldoAtual();

    Boolean getAtiva();

    Instant getCriadoEm();
}
