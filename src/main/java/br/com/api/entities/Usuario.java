package br.com.api.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

import java.time.OffsetDateTime;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "usuarios")
public class Usuario {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false)
    private UUID id;

    @Size(max = 120)
    @NotNull
    @Column(name = "nome", nullable = false, length = 120)
    private String nome;

    @Size(max = 255)
    @NotNull
    @Column(name = "email", nullable = false)
    private String email;

    @Size(max = 255)
    @NotNull
    @Column(name = "senha_hash", nullable = false)
    private String senhaHash;

    @NotNull
    @ColumnDefault("1")
    @Column(name = "dia_inicio_ciclo", nullable = false)
    private Short diaInicioCiclo;

    @NotNull
    @ColumnDefault("now()")
    @Column(name = "criado_em", nullable = false)
    private OffsetDateTime criadoEm;

    @NotNull
    @ColumnDefault("now()")
    @Column(name = "atualizado_em", nullable = false)
    private OffsetDateTime atualizadoEm;

    @OneToMany(mappedBy = "usuario")
    private Set<CartoesCredito> cartoesCreditos = new LinkedHashSet<>();

    @OneToMany(mappedBy = "usuario")
    private Set<Categoria> categorias = new LinkedHashSet<>();

    @OneToMany(mappedBy = "usuario")
    private Set<Conta> contas = new LinkedHashSet<>();

    @OneToMany(mappedBy = "usuario")
    private Set<Transacao> transacoes = new LinkedHashSet<>();


}