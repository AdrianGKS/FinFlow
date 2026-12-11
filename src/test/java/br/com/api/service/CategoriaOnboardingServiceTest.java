package br.com.api.service;

import br.com.api.domain.entities.Categoria;
import br.com.api.domain.entities.Usuario;
import br.com.api.domain.enums.TipoCategoria;
import br.com.api.repository.CategoriaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class CategoriaOnboardingServiceTest {

    @Mock
    private CategoriaRepository categoriaRepository;

    @InjectMocks
    private CategoriaOnboardingService onboardingService;

    @Test
    @SuppressWarnings("unchecked")
    void deveCriarCategoriasPadraoDeReceitaEDespesaParaNovoUsuario() {
        Usuario usuario = Usuario.builder()
                .id(UUID.randomUUID())
                .nome("Adrian")
                .email("adrian@finflow.com")
                .senhaHash("hash")
                .build();

        onboardingService.criarCategoriasPadrao(usuario);

        ArgumentCaptor<List<Categoria>> captor = ArgumentCaptor.forClass(List.class);
        verify(categoriaRepository).saveAll(captor.capture());

        List<Categoria> salvas = captor.getValue();
        assertThat(salvas)
                .hasSize(13)
                .allSatisfy(categoria -> {
                    assertThat(categoria.getUsuario()).isSameAs(usuario);
                    assertThat(categoria.getAtiva()).isTrue();
                    assertThat(categoria.getNome()).isNotBlank();
                    assertThat(categoria.getIcone()).isNotBlank();
                    assertThat(categoria.getCor()).startsWith("#");
                });

        assertThat(salvas).filteredOn(c -> c.getTipo() == TipoCategoria.RECEITA).hasSize(4);
        assertThat(salvas).filteredOn(c -> c.getTipo() == TipoCategoria.DESPESA).hasSize(9);
    }
}