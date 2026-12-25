package br.com.api.repository;

import br.com.api.domain.entities.Transacao;
import br.com.api.domain.enums.TipoTransacao;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.UUID;

public final class TransacaoSpecifications {

    private TransacaoSpecifications() {
    }

    public static Specification<Transacao> comFiltros(
            UUID usuarioId,
            LocalDate dataInicio,
            LocalDate dataFim,
            UUID contaId,
            UUID cartaoId,
            UUID categoriaId,
            TipoTransacao tipo,
            Boolean efetivada
    ) {
        return (root, _, criteriaBuilder) -> {
            var predicate = criteriaBuilder.equal(root.get("usuario").get("id"), usuarioId);

            if (dataInicio != null) {
                predicate = criteriaBuilder.and(predicate,
                        criteriaBuilder.greaterThanOrEqualTo(root.get("dataEfetivacao"), dataInicio));
            }
            if (dataFim != null) {
                predicate = criteriaBuilder.and(predicate,
                        criteriaBuilder.lessThanOrEqualTo(root.get("dataEfetivacao"), dataFim));
            }
            if (contaId != null) {
                predicate = criteriaBuilder.and(predicate,
                        criteriaBuilder.equal(root.get("conta").get("id"), contaId));
            }
            if (cartaoId != null) {
                predicate = criteriaBuilder.and(predicate,
                        criteriaBuilder.equal(root.get("fatura").get("cartao").get("id"), cartaoId));
            }
            if (categoriaId != null) {
                predicate = criteriaBuilder.and(predicate,
                        criteriaBuilder.equal(root.get("categoria").get("id"), categoriaId));
            }
            if (tipo != null) {
                predicate = criteriaBuilder.and(predicate,
                        criteriaBuilder.equal(root.get("tipo"), tipo));
            }
            if (efetivada != null) {
                predicate = criteriaBuilder.and(predicate,
                        criteriaBuilder.equal(root.get("efetivada"), efetivada));
            }

            return predicate;
        };
    }
}
