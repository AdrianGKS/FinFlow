package br.com.api.service;

import br.com.api.domain.entities.Categoria;
import br.com.api.domain.entities.Usuario;
import br.com.api.domain.enums.TipoCategoria;
import br.com.api.dto.categoria.CategoriaRequest;
import br.com.api.exception.ConflitoException;
import br.com.api.repository.CategoriaRepository;
import br.com.api.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoriaServiceTest {

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private CategoriaService categoriaService;

    @Test
    void deveCriarCategoriaAssociadaAoUsuarioAutenticado() {
        UUID usuarioId = UUID.randomUUID();
        Usuario usuario = Usuario.builder().id(usuarioId).build();
        when(categoriaRepository.existsByUsuario_IdAndTipoAndNome(
                usuarioId, TipoCategoria.RECEITA, "Bônus")).thenReturn(false);
        when(usuarioRepository.findById(usuarioId)).thenReturn(Optional.of(usuario));
        when(categoriaRepository.save(any(Categoria.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var resposta = categoriaService.criar(
                usuarioId,
                new CategoriaRequest(" Bônus ", TipoCategoria.RECEITA, null, null)
        );

        assertThat(resposta.nome()).isEqualTo("Bônus");
        assertThat(resposta.tipo()).isEqualTo(TipoCategoria.RECEITA);
        verify(categoriaRepository).save(any(Categoria.class));
    }

    @Test
    void deveRetornar409QuandoNomeETipoJaExistiremParaMesmoUsuario() {
        UUID usuarioId = UUID.randomUUID();
        when(categoriaRepository.existsByUsuario_IdAndTipoAndNome(
                usuarioId, TipoCategoria.DESPESA, "Moradia")).thenReturn(true);

        assertThatThrownBy(() -> categoriaService.criar(
                usuarioId,
                new CategoriaRequest("Moradia", TipoCategoria.DESPESA, null, null)
        )).isInstanceOf(ConflitoException.class);

        verify(usuarioRepository, never()).findById(any());
        verify(categoriaRepository, never()).save(any(Categoria.class));
    }

    @Test
    void deveBuscarCategoriasComFiltroLimitadoAoUsuarioEAtivas() {
        UUID usuarioId = UUID.randomUUID();

        categoriaService.listar(usuarioId, TipoCategoria.DESPESA);

        verify(categoriaRepository).listarAtivasDoUsuario(usuarioId, TipoCategoria.DESPESA);
        verifyNoInteractions(usuarioRepository);
    }

    @Test
    void deveMarcarCategoriaDoUsuarioComoInativaAoExcluir() {
        UUID usuarioId = UUID.randomUUID();
        UUID categoriaId = UUID.randomUUID();
        Categoria categoria = Categoria.builder()
                .id(categoriaId)
                .usuario(Usuario.builder().id(usuarioId).build())
                .nome("Lazer")
                .tipo(TipoCategoria.DESPESA)
                .build();
        when(categoriaRepository.findByIdAndUsuario_IdAndAtivaTrue(categoriaId, usuarioId))
                .thenReturn(Optional.of(categoria));

        categoriaService.excluir(usuarioId, categoriaId);

        assertThat(categoria.getAtiva()).isFalse();
        verify(categoriaRepository).save(categoria);
    }
}
