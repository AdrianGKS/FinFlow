package br.com.api.domain.entities;

import br.com.api.domain.enums.TipoCategoria;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "categorias")
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(of = "id")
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

    @NotNull
    @Column(name = "tipo", nullable = false)
    @Enumerated(EnumType.STRING)
    private TipoCategoria tipo;

    @Size(max = 50)
    @Column(name = "icone", length = 50)
    private String icone;

    @Size(max = 7)
    @Column(name = "cor", length = 7)
    private String cor;

    @Builder.Default
    @NotNull
    @ColumnDefault("true")
    @Column(name = "ativa", nullable = false)
    private Boolean ativa = true;

    @CreationTimestamp
    @Column(name = "criado_em", nullable = false, updatable = false)
    private OffsetDateTime criadoEm;
}