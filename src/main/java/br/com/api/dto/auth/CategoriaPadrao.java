package br.com.api.dto.auth;

import br.com.api.domain.enums.TipoCategoria;

public record CategoriaPadrao(
        String nome,
        TipoCategoria tipo,
        String icone,
        String cor
) {
}
