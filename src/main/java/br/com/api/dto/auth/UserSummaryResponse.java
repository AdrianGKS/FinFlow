package br.com.api.dto.auth;

import br.com.api.domain.entities.Usuario;

import java.util.UUID;

public record UserSummaryResponse(
        UUID id,
        String nome,
        String email,
        Short diaInicioCiclo
) {
    public static UserSummaryResponse from(Usuario usuario) {
        return new UserSummaryResponse(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getDiaInicioCiclo()
        );
    }
}
