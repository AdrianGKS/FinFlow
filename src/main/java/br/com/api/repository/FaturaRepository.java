package br.com.api.repository;

import br.com.api.domain.entities.Fatura;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface FaturaRepository extends JpaRepository<Fatura, UUID> {

    Optional<Fatura> findByCartao_IdAndAnoReferenciaAndMesReferencia(
            UUID cartaoId, Short anoReferencia, Short mesReferencia);

    Optional<Fatura> findByCartao_IdAndCartao_Usuario_IdAndAnoReferenciaAndMesReferencia(
            UUID cartaoId, UUID usuarioId, Short anoReferencia, Short mesReferencia);
}
