package br.com.api.service;

import br.com.api.domain.entities.Categoria;
import br.com.api.domain.entities.Usuario;
import br.com.api.domain.enums.TipoCategoria;
import br.com.api.dto.auth.CategoriaPadrao;
import br.com.api.repository.CategoriaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoriaOnboardingService {

    private static final List<CategoriaPadrao> CATEGORIAS_PADRAO = List.of(
            new CategoriaPadrao("Salário", TipoCategoria.RECEITA, "wallet", "#10B981"),
            new CategoriaPadrao("Freelance", TipoCategoria.RECEITA, "briefcase", "#3B82F6"),
            new CategoriaPadrao("Investimentos", TipoCategoria.RECEITA, "trending-up", "#8B5CF6"),
            new CategoriaPadrao("Outras Receitas", TipoCategoria.RECEITA, "plus-circle", "#6B7280"),

            new CategoriaPadrao("Alimentação", TipoCategoria.DESPESA, "utensils", "#EF4444"),
            new CategoriaPadrao("Moradia", TipoCategoria.DESPESA, "home", "#F97316"),
            new CategoriaPadrao("Transporte", TipoCategoria.DESPESA, "car", "#EAB308"),
            new CategoriaPadrao("Saúde", TipoCategoria.DESPESA, "heart-pulse", "#EC4899"),
            new CategoriaPadrao("Educação", TipoCategoria.DESPESA, "graduation-cap", "#06B6D4"),
            new CategoriaPadrao("Lazer", TipoCategoria.DESPESA, "gamepad-2", "#A855F7"),
            new CategoriaPadrao("Assinaturas", TipoCategoria.DESPESA, "repeat", "#6366F1"),
            new CategoriaPadrao("Compras", TipoCategoria.DESPESA, "shopping-bag", "#14B8A6"),
            new CategoriaPadrao("Outras Despesas", TipoCategoria.DESPESA, "tag", "#6B7280")
    );

    private final CategoriaRepository categoriaRepository;

    public CategoriaOnboardingService(CategoriaRepository categoriaRepository) {
        this.categoriaRepository = categoriaRepository;
    }

    @Transactional
    void criarCategoriasPadrao(Usuario usuario) {
        List<Categoria> categorias = CATEGORIAS_PADRAO.stream()
                .map(padrao -> Categoria.builder()
                        .usuario(usuario)
                        .nome(padrao.nome())
                        .tipo(padrao.tipo())
                        .icone(padrao.icone())
                        .cor(padrao.cor())
                        .build())
                .toList();

        categoriaRepository.saveAll(categorias);
    }
}
