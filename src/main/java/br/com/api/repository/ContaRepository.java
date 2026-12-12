package br.com.api.repository;

import br.com.api.domain.entities.Conta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ContaRepository extends JpaRepository<Conta, UUID> {

    @Query(value = """
            SELECT c.id AS id,
                   c.nome AS nome,
                   c.tipo AS tipo,
                   c.saldo_inicial AS "saldoInicial",
                   c.saldo_inicial + COALESCE(SUM(
                       CASE
                           WHEN t.conta_id = c.id AND t.tipo = 'RECEITA' THEN t.valor
                           WHEN t.conta_id = c.id AND t.tipo IN ('DESPESA', 'PAGAMENTO_FATURA', 'TRANSFERENCIA') THEN -t.valor
                           WHEN t.conta_destino_id = c.id AND t.tipo = 'TRANSFERENCIA' THEN t.valor
                           ELSE 0
                       END
                   ), 0) AS "saldoAtual",
                   c.ativa AS ativa,
                   c.criado_em AS "criadoEm"
            FROM contas c
            LEFT JOIN transacoes t
                   ON t.usuario_id = c.usuario_id
                  AND t.efetivada = TRUE
                  AND (t.conta_id = c.id OR t.conta_destino_id = c.id)
            WHERE c.usuario_id = :usuarioId
              AND c.ativa = TRUE
            GROUP BY c.id, c.nome, c.tipo, c.saldo_inicial, c.ativa, c.criado_em
            ORDER BY c.nome
            """, nativeQuery = true)
    List<ContaSaldoProjection> listarAtivasComSaldo(UUID usuarioId);

    @Query(value = """
            SELECT c.id AS id,
                   c.nome AS nome,
                   c.tipo AS tipo,
                   c.saldo_inicial AS "saldoInicial",
                   c.saldo_inicial + COALESCE(SUM(
                       CASE
                           WHEN t.conta_id = c.id AND t.tipo = 'RECEITA' THEN t.valor
                           WHEN t.conta_id = c.id AND t.tipo IN ('DESPESA', 'PAGAMENTO_FATURA', 'TRANSFERENCIA') THEN -t.valor
                           WHEN t.conta_destino_id = c.id AND t.tipo = 'TRANSFERENCIA' THEN t.valor
                           ELSE 0
                       END
                   ), 0) AS "saldoAtual",
                   c.ativa AS ativa,
                   c.criado_em AS "criadoEm"
            FROM contas c
            LEFT JOIN transacoes t
                   ON t.usuario_id = c.usuario_id
                  AND t.efetivada = TRUE
                  AND (t.conta_id = c.id OR t.conta_destino_id = c.id)
            WHERE c.usuario_id = :usuarioId
              AND c.id = :contaId
              AND c.ativa = TRUE
            GROUP BY c.id, c.nome, c.tipo, c.saldo_inicial, c.ativa, c.criado_em
            """, nativeQuery = true)
    Optional<ContaSaldoProjection> buscarAtivaComSaldo(UUID usuarioId, UUID contaId);

    Optional<Conta> findByIdAndUsuario_IdAndAtivaTrue(UUID id, UUID usuarioId);
}
