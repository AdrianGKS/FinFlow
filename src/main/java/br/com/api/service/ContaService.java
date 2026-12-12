package br.com.api.service;

import br.com.api.domain.entities.Conta;
import br.com.api.domain.entities.Usuario;
import br.com.api.dto.conta.ContaRequest;
import br.com.api.dto.conta.ContaResponse;
import br.com.api.exception.RecursoNaoEncontradoException;
import br.com.api.repository.ContaRepository;
import br.com.api.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class ContaService {

    private final ContaRepository contaRepository;
    private final UsuarioRepository usuarioRepository;

    public ContaService(ContaRepository contaRepository, UsuarioRepository usuarioRepository) {
        this.contaRepository = contaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public List<ContaResponse> listar(UUID usuarioId) {
        return contaRepository.listarAtivasComSaldo(usuarioId).stream()
                .map(ContaResponse::from)
                .toList();
    }

    @Transactional
    public ContaResponse criar(UUID usuarioId, ContaRequest request) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));

        Conta conta = Conta.builder()
                .usuario(usuario)
                .nome(normalizarNome(request.nome()))
                .tipo(request.tipo())
                .saldoInicial(request.saldoInicial())
                .build();

        Conta salva = contaRepository.save(conta);
        return buscarRespostaAtiva(usuarioId, salva.getId());
    }

    @Transactional
    public ContaResponse atualizar(UUID usuarioId, UUID contaId, ContaRequest request) {
        Conta conta = buscarAtivaDoUsuario(usuarioId, contaId);
        conta.setNome(normalizarNome(request.nome()));
        conta.setTipo(request.tipo());
        conta.setSaldoInicial(request.saldoInicial());

        contaRepository.save(conta);
        return buscarRespostaAtiva(usuarioId, contaId);
    }

    @Transactional
    public void inativar(UUID usuarioId, UUID contaId) {
        Conta conta = buscarAtivaDoUsuario(usuarioId, contaId);
        conta.setAtiva(false);
        contaRepository.save(conta);
    }

    private Conta buscarAtivaDoUsuario(UUID usuarioId, UUID contaId) {
        return contaRepository.findByIdAndUsuario_IdAndAtivaTrue(contaId, usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Conta não encontrada."));
    }

    private ContaResponse buscarRespostaAtiva(UUID usuarioId, UUID contaId) {
        return contaRepository.buscarAtivaComSaldo(usuarioId, contaId)
                .map(ContaResponse::from)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Conta não encontrada."));
    }

    private String normalizarNome(String nome) {
        return nome.trim();
    }
}
