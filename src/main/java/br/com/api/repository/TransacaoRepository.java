package br.com.api.repository;

import br.com.api.domain.entities.Transacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransacaoRepository extends JpaRepository<Transacao, UUID>, JpaSpecificationExecutor<Transacao> {

    @Query(value = """
            SELECT COALESCE(SUM(CASE WHEN tipo = 'RECEITA' THEN valor ELSE 0 END), 0) AS "receitasCiclo",
                   COALESCE(SUM(CASE WHEN tipo = 'DESPESA' THEN valor ELSE 0 END), 0) AS "despesasCiclo"
            FROM transacoes
            WHERE usuario_id = :usuarioId
              AND data_efetivacao BETWEEN :dataInicio AND :dataFim
              AND tipo IN ('RECEITA', 'DESPESA')
            """, nativeQuery = true)
    TransacaoResumoProjection somarReceitasEDespesasNoPeriodo(
            UUID usuarioId, LocalDate dataInicio, LocalDate dataFim);

    @Query(value = """
            SELECT c.id AS "categoriaId",
                   COALESCE(c.nome, 'Sem categoria') AS "nome",
                   c.icone AS "icone",
                   c.cor AS "cor",
                   SUM(t.valor) AS "valorTotal"
            FROM transacoes t
            LEFT JOIN categorias c ON c.id = t.categoria_id
            WHERE t.usuario_id = :usuarioId
              AND t.data_efetivacao BETWEEN :dataInicio AND :dataFim
              AND t.tipo = 'DESPESA'
            GROUP BY c.id, c.nome, c.icone, c.cor
            ORDER BY SUM(t.valor) DESC, COALESCE(c.nome, 'Sem categoria')
            """, nativeQuery = true)
    List<GastoPorCategoriaProjection> somarDespesasPorCategoriaNoPeriodo(
            UUID usuarioId, LocalDate dataInicio, LocalDate dataFim);

    List<Transacao> findByFatura_IdOrderByDataTransacaoAscIdAsc(UUID faturaId);

    Optional<Transacao> findByFaturaPaga_Id(UUID faturaId);

    Optional<Transacao> findByIdAndUsuario_Id(UUID id, UUID usuarioId);

    List<Transacao> findByParcelamentoIdAndUsuario_IdAndNumeroParcelaGreaterThanEqualOrderByNumeroParcelaAsc(
            UUID parcelamentoId, UUID usuarioId, Short numeroParcela);

    List<Transacao> findByParcelamentoIdAndUsuario_Id(UUID parcelamentoId, UUID usuarioId);
}
