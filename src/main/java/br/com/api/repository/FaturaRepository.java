package br.com.api.repository;

import br.com.api.domain.entities.Fatura;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

public interface FaturaRepository extends JpaRepository<Fatura, UUID> {

    @Query(value = """
            SELECT COALESCE(SUM(t.valor), 0)
            FROM faturas f
            JOIN cartoes_credito c ON c.id = f.cartao_id
            JOIN transacoes t ON t.fatura_id = f.id
            WHERE c.usuario_id = :usuarioId
              AND f.status IN ('ABERTA', 'FECHADA')
            """, nativeQuery = true)
    BigDecimal somarFaturasEmAberto(UUID usuarioId);

    Optional<Fatura> findByCartao_IdAndAnoReferenciaAndMesReferencia(
            UUID cartaoId, Short anoReferencia, Short mesReferencia);

    Optional<Fatura> findByCartao_IdAndCartao_Usuario_IdAndAnoReferenciaAndMesReferencia(
            UUID cartaoId, UUID usuarioId, Short anoReferencia, Short mesReferencia);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Fatura> findByIdAndCartao_Usuario_Id(UUID id, UUID usuarioId);
}
