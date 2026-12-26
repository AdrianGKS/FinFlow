package br.com.api.dto.dashboard;

import java.math.BigDecimal;
import java.util.UUID;

public record GastoPorCategoriaResponse(
        UUID categoriaId,
        String nome,
        String icone,
        String cor,
        BigDecimal valorTotal,
        BigDecimal percentual
) {
}
