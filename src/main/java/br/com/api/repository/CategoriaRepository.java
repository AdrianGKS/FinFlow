package br.com.api.repository;

import br.com.api.domain.entities.Categoria;
import br.com.api.domain.enums.TipoCategoria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CategoriaRepository extends JpaRepository<Categoria, UUID> {

    @Query("""
        SELECT c FROM Categoria c
        WHERE c.usuario.id = :usuarioId
          AND c.ativa = true
          AND (:tipo IS NULL OR c.tipo = :tipo)
        ORDER BY c.nome ASC
    """)
    List<Categoria> listarAtivasDoUsuario(UUID usuarioId, TipoCategoria tipo);

    Optional<Categoria> findByIdAndUsuario_IdAndAtivaTrue(UUID id, UUID usuarioId);

    boolean existsByUsuario_IdAndTipoAndNome(UUID usuarioId, TipoCategoria tipo, String nome);

    boolean existsByUsuario_IdAndTipoAndNomeAndIdNot(
            UUID usuarioId,
            TipoCategoria tipo,
            String nome,
            UUID id
    );
}
