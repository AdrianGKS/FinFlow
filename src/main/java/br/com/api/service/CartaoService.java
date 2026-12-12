package br.com.api.service;

import br.com.api.domain.entities.CartoesCredito;
import br.com.api.domain.entities.Usuario;
import br.com.api.dto.cartao.CartaoRequest;
import br.com.api.dto.cartao.CartaoResponse;
import br.com.api.exception.RecursoNaoEncontradoException;
import br.com.api.repository.CartoesCreditoRepository;
import br.com.api.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class CartaoService {

    private final CartoesCreditoRepository cartoesCreditoRepository;
    private final UsuarioRepository usuarioRepository;

    public CartaoService(CartoesCreditoRepository cartoesCreditoRepository, UsuarioRepository usuarioRepository) {
        this.cartoesCreditoRepository = cartoesCreditoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public List<CartaoResponse> listar(UUID usuarioId) {
        return cartoesCreditoRepository.listarAtivosComLimite(usuarioId).stream()
                .map(CartaoResponse::from)
                .toList();
    }

    @Transactional
    public CartaoResponse criar(UUID usuarioId, CartaoRequest request) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));

        CartoesCredito cartao = CartoesCredito.builder()
                .usuario(usuario)
                .nome(normalizarNome(request.nome()))
                .limite(request.limite())
                .diaFechamento(request.diaFechamento())
                .diaVencimento(request.diaVencimento())
                .build();

        CartoesCredito salvo = cartoesCreditoRepository.save(cartao);
        return buscarRespostaAtiva(usuarioId, salvo.getId());
    }

    @Transactional
    public CartaoResponse atualizar(UUID usuarioId, UUID cartaoId, CartaoRequest request) {
        CartoesCredito cartao = buscarAtivoDoUsuario(usuarioId, cartaoId);
        cartao.setNome(normalizarNome(request.nome()));
        cartao.setLimite(request.limite());
        cartao.setDiaFechamento(request.diaFechamento());
        cartao.setDiaVencimento(request.diaVencimento());

        cartoesCreditoRepository.save(cartao);
        return buscarRespostaAtiva(usuarioId, cartaoId);
    }

    @Transactional
    public void inativar(UUID usuarioId, UUID cartaoId) {
        CartoesCredito cartao = buscarAtivoDoUsuario(usuarioId, cartaoId);
        cartao.setAtivo(false);
        cartoesCreditoRepository.save(cartao);
    }

    private CartoesCredito buscarAtivoDoUsuario(UUID usuarioId, UUID cartaoId) {
        return cartoesCreditoRepository.findByIdAndUsuario_IdAndAtivoTrue(cartaoId, usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cartão não encontrado."));
    }

    private CartaoResponse buscarRespostaAtiva(UUID usuarioId, UUID cartaoId) {
        return cartoesCreditoRepository.buscarAtivoComLimite(usuarioId, cartaoId)
                .map(CartaoResponse::from)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cartão não encontrado."));
    }

    private String normalizarNome(String nome) {
        return nome.trim();
    }
}
