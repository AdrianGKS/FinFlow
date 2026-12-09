package br.com.api.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "faturas")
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

    @Size(max = 15)
    @NotNull
    @ColumnDefault("'ABERTA'")
    @Column(name = "status", nullable = false, length = 15)
    private String status;

    @NotNull
    @ColumnDefault("now()")
    @Column(name = "criado_em", nullable = false)
    private OffsetDateTime criadoEm;

    @NotNull
    @ColumnDefault("now()")
    @Column(name = "atualizado_em", nullable = false)
    private OffsetDateTime atualizadoEm;

    @OneToMany(mappedBy = "fatura")
    private Set<Transacao> transacoes = new LinkedHashSet<>();

    @OneToOne(mappedBy = "faturaPaga")
    private Transacao transacao;


}