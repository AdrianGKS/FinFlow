package br.com.api.repository;

import br.com.api.domain.entities.Transacao;
import br.com.api.domain.enums.TipoTransacao;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@SuppressWarnings("unchecked")
class TransacaoSpecificationsTest {

    @Test
    void deveAplicarIsolamentoDoUsuarioETodosOsFiltrosOpcionais() {
        UUID usuarioId = UUID.randomUUID();
        UUID contaId = UUID.randomUUID();
        UUID cartaoId = UUID.randomUUID();
        UUID categoriaId = UUID.randomUUID();
        LocalDate dataInicio = LocalDate.of(2026, 2, 1);
        LocalDate dataFim = LocalDate.of(2026, 2, 28);
        Root<Transacao> root = mock(Root.class, RETURNS_DEEP_STUBS);
        CriteriaQuery<Transacao> query = mock(CriteriaQuery.class);
        Predicate predicate = mock(Predicate.class);
        CriteriaBuilder criteriaBuilder = mock(CriteriaBuilder.class, _ -> predicate);

        Specification<Transacao> specification = TransacaoSpecifications.comFiltros(
                usuarioId, dataInicio, dataFim, contaId, cartaoId, categoriaId, TipoTransacao.DESPESA, false);

        assertThat(specification.toPredicate(root, query, criteriaBuilder)).isSameAs(predicate);
        var equalValues = org.mockito.ArgumentCaptor.forClass(Object.class);
        verify(criteriaBuilder, times(6)).equal(any(Expression.class), equalValues.capture());
        assertThat(equalValues.getAllValues()).containsExactlyInAnyOrder(
                usuarioId, contaId, cartaoId, categoriaId, TipoTransacao.DESPESA, false);
        verify(criteriaBuilder).greaterThanOrEqualTo(any(Expression.class), eq(dataInicio));
        verify(criteriaBuilder).lessThanOrEqualTo(any(Expression.class), eq(dataFim));
        verify(criteriaBuilder, times(7)).and(any(Expression.class), any(Expression.class));
        verify(root.get("usuario")).get("id");
        verify(root.get("conta")).get("id");
        verify(root.get("fatura").get("cartao")).get("id");
        verify(root.get("categoria")).get("id");
        verify(root).get("tipo");
        verify(root).get("efetivada");
    }

    @Test
    void deveManterSomenteFiltroDeUsuarioQuandoOsFiltrosOpcionaisSaoNulos() {
        UUID usuarioId = UUID.randomUUID();
        Root<Transacao> root = mock(Root.class, RETURNS_DEEP_STUBS);
        CriteriaQuery<Transacao> query = mock(CriteriaQuery.class);
        Predicate predicate = mock(Predicate.class);
        CriteriaBuilder criteriaBuilder = mock(CriteriaBuilder.class, _ -> predicate);

        Specification<Transacao> specification = TransacaoSpecifications.comFiltros(
                usuarioId, null, null, null, null, null, null, null);

        assertThat(specification.toPredicate(root, query, criteriaBuilder)).isSameAs(predicate);
        verify(criteriaBuilder).equal(any(Expression.class), eq(usuarioId));
        verify(criteriaBuilder, times(0)).and(any(Expression.class), any(Expression.class));
        verify(criteriaBuilder, times(0)).greaterThanOrEqualTo(
                any(Expression.class), any(Comparable.class));
        verify(criteriaBuilder, times(0)).lessThanOrEqualTo(
                any(Expression.class), any(Comparable.class));
    }
}
