package br.com.api.repository;

import java.math.BigDecimal;
import java.util.UUID;

public interface GastoPorCategoriaProjection {
    UUID getCategoriaId();

    String getNome();

    String getIcone();

    String getCor();

    BigDecimal getValorTotal();
}
