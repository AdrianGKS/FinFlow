package br.com.api.repository;

import br.com.api.domain.entities.Transacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransacaoRepository extends JpaRepository<Transacao, UUID>, JpaSpecificationExecutor<Transacao> {

    List<Transacao> findByFatura_IdOrderByDataTransacaoAscIdAsc(UUID faturaId);

    Optional<Transacao> findByFaturaPaga_Id(UUID faturaId);

    Optional<Transacao> findByIdAndUsuario_Id(UUID id, UUID usuarioId);

    List<Transacao> findByParcelamentoIdAndUsuario_IdAndNumeroParcelaGreaterThanEqualOrderByNumeroParcelaAsc(
            UUID parcelamentoId, UUID usuarioId, Short numeroParcela);

    List<Transacao> findByParcelamentoIdAndUsuario_Id(UUID parcelamentoId, UUID usuarioId);
}
