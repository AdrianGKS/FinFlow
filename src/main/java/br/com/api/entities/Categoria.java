package br.com.api.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.OffsetDateTime;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "categorias")
public class Categoria {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false)
    private UUID id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Size(max = 80)
    @NotNull
    @Column(name = "nome", nullable = false, length = 80)
    private String nome;

    @Size(max = 15)
    @NotNull
    @Column(name = "tipo", nullable = false, length = 15)
    private String tipo;

    @Size(max = 50)
    @Column(name = "icone", length = 50)
    private String icone;

    @Size(max = 7)
    @Column(name = "cor", length = 7)
    private String cor;

    @NotNull
    @ColumnDefault("true")
    @Column(name = "ativa", nullable = false)
    private Boolean ativa;

    @NotNull
    @ColumnDefault("now()")
    @Column(name = "criado_em", nullable = false)
    private OffsetDateTime criadoEm;

    @OneToMany(mappedBy = "categoria")
    private Set<Transacao> transacoes = new LinkedHashSet<>();


}