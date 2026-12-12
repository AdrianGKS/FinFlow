package br.com.api.repository;

import br.com.api.domain.entities.CartoesCredito;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CartoesCreditoRepository extends JpaRepository<CartoesCredito, UUID> {

    @Query(value = """
            SELECT c.id AS id,
                   c.nome AS nome,
                   c.limite AS "limiteTotal",
                   COALESCE(SUM(t.valor), 0) AS "limiteUtilizado",
                   c.limite - COALESCE(SUM(t.valor), 0) AS "limiteDisponivel",
                   c.dia_fechamento AS "diaFechamento",
                   c.dia_vencimento AS "diaVencimento",
                   c.ativo AS ativo,
                   c.criado_em AS "criadoEm"
            FROM cartoes_credito c
            LEFT JOIN faturas f
                   ON f.cartao_id = c.id
                  AND f.status IN ('ABERTA', 'FECHADA')
            LEFT JOIN transacoes t ON t.fatura_id = f.id
            WHERE c.usuario_id = :usuarioId
              AND c.ativo = TRUE
            GROUP BY c.id, c.nome, c.limite, c.dia_fechamento, c.dia_vencimento, c.ativo, c.criado_em
            ORDER BY c.nome
            """, nativeQuery = true)
    List<CartaoLimiteProjection> listarAtivosComLimite(UUID usuarioId);

    @Query(value = """
            SELECT c.id AS id,
                   c.nome AS nome,
                   c.limite AS "limiteTotal",
                   COALESCE(SUM(t.valor), 0) AS "limiteUtilizado",
                   c.limite - COALESCE(SUM(t.valor), 0) AS "limiteDisponivel",
                   c.dia_fechamento AS "diaFechamento",
                   c.dia_vencimento AS "diaVencimento",
                   c.ativo AS ativo,
                   c.criado_em AS "criadoEm"
            FROM cartoes_credito c
            LEFT JOIN faturas f
                   ON f.cartao_id = c.id
                  AND f.status IN ('ABERTA', 'FECHADA')
            LEFT JOIN transacoes t ON t.fatura_id = f.id
            WHERE c.usuario_id = :usuarioId
              AND c.id = :cartaoId
              AND c.ativo = TRUE
            GROUP BY c.id, c.nome, c.limite, c.dia_fechamento, c.dia_vencimento, c.ativo, c.criado_em
            """, nativeQuery = true)
    Optional<CartaoLimiteProjection> buscarAtivoComLimite(UUID usuarioId, UUID cartaoId);

    Optional<CartoesCredito> findByIdAndUsuario_IdAndAtivoTrue(UUID id, UUID usuarioId);
}
