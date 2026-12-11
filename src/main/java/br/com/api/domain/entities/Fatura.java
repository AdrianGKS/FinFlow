package br.com.api.domain.entities;

import br.com.api.domain.enums.StatusFatura;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "faturas")
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(of = "id")
public class Fatura {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false)
    private UUID id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "cartao_id", nullable = false)
    private CartoesCredito cartao;

    @NotNull
    @Column(name = "mes_referencia", nullable = false)
    private Short mesReferencia;

    @NotNull
    @Column(name = "ano_referencia", nullable = false)
    private Short anoReferencia;

    @NotNull
    @Column(name = "data_fechamento", nullable = false)
    private LocalDate dataFechamento;

    @NotNull
    @Column(name = "data_vencimento", nullable = false)
    private LocalDate dataVencimento;

    @NotNull
    @Builder.Default
    @ColumnDefault("'ABERTA'")
    @Column(name = "status", nullable = false)
    @Enumerated(EnumType.STRING)
    private StatusFatura status = StatusFatura.ABERTA;

    @CreationTimestamp
    @Column(name = "criado_em", nullable = false, updatable = false)
    private OffsetDateTime criadoEm;

    @UpdateTimestamp
    @Column(name = "atualizado_em", nullable = false)
    private OffsetDateTime atualizadoEm;
}