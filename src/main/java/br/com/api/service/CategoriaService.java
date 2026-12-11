package br.com.api.service;

import br.com.api.domain.entities.Categoria;
import br.com.api.domain.entities.Usuario;
import br.com.api.domain.enums.TipoCategoria;
import br.com.api.dto.categoria.CategoriaRequest;
import br.com.api.dto.categoria.CategoriaResponse;
import br.com.api.exception.ConflitoException;
import br.com.api.exception.RecursoNaoEncontradoException;
import br.com.api.repository.CategoriaRepository;
import br.com.api.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final UsuarioRepository usuarioRepository;

    public CategoriaService(CategoriaRepository categoriaRepository, UsuarioRepository usuarioRepository) {
        this.categoriaRepository = categoriaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoriaResponse> listar(UUID usuarioId, TipoCategoria tipo) {
        List<Categoria> categorias = categoriaRepository.listarAtivasDoUsuario(usuarioId, tipo);
        return categorias.stream().map(CategoriaResponse::from).toList();
    }

    @Transactional
    public CategoriaResponse criar(UUID usuarioId, CategoriaRequest request) {
        String nome = normalizarNome(request.nome());
        validarNomeDisponivel(usuarioId, request.tipo(), nome);

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));

        Categoria categoria = Categoria.builder()
                .usuario(usuario)
                .nome(nome)
                .tipo(request.tipo())
                .icone(request.icone())
                .cor(request.cor())
                .build();

        return CategoriaResponse.from(categoriaRepository.save(categoria));
    }

    @Transactional
    public CategoriaResponse atualizar(UUID usuarioId, UUID categoriaId, CategoriaRequest request) {
        Categoria categoria = buscarAtivaDoUsuario(usuarioId, categoriaId);
        String nome = normalizarNome(request.nome());

        if (categoriaRepository.existsByUsuario_IdAndTipoAndNomeAndIdNot(
                usuarioId, request.tipo(), nome, categoriaId)) {
            throw conflitoNome();
        }

        categoria.setNome(nome);
        categoria.setTipo(request.tipo());
        categoria.setIcone(request.icone());
        categoria.setCor(request.cor());

        return CategoriaResponse.from(categoriaRepository.save(categoria));
    }

    @Transactional
    public void excluir(UUID usuarioId, UUID categoriaId) {
        Categoria categoria = buscarAtivaDoUsuario(usuarioId, categoriaId);
        categoria.setAtiva(false);
        categoriaRepository.save(categoria);
    }

    private Categoria buscarAtivaDoUsuario(UUID usuarioId, UUID categoriaId) {
        return categoriaRepository.findByIdAndUsuario_IdAndAtivaTrue(categoriaId, usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Categoria não encontrada."));
    }

    private void validarNomeDisponivel(UUID usuarioId, TipoCategoria tipo, String nome) {
        if (categoriaRepository.existsByUsuario_IdAndTipoAndNome(usuarioId, tipo, nome)) {
            throw conflitoNome();
        }
    }

    private String normalizarNome(String nome) {
        return nome.trim();
    }

    private ConflitoException conflitoNome() {
        return new ConflitoException("Já existe uma categoria com este nome e tipo para este usuário.");
    }
}
