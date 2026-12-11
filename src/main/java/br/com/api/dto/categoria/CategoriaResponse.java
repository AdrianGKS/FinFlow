package br.com.api.dto.categoria;

import br.com.api.domain.entities.Categoria;
import br.com.api.domain.enums.TipoCategoria;

import java.time.OffsetDateTime;
import java.util.UUID;

public record CategoriaResponse(
        UUID id,
        String nome,
        TipoCategoria tipo,
        String icone,
        String cor,
        Boolean ativa,
        OffsetDateTime criadoEm
) {
    public static CategoriaResponse from(Categoria categoria) {
        return new CategoriaResponse(
                categoria.getId(),
                categoria.getNome(),
                categoria.getTipo(),
                categoria.getIcone(),
                categoria.getCor(),
                categoria.getAtiva(),
                categoria.getCriadoEm()
        );
    }
}
