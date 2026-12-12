package br.com.api.service;

import br.com.api.domain.entities.Conta;
import br.com.api.domain.entities.Usuario;
import br.com.api.domain.enums.TipoConta;
import br.com.api.dto.conta.ContaRequest;
import br.com.api.exception.RecursoNaoEncontradoException;
import br.com.api.repository.ContaRepository;
import br.com.api.repository.ContaSaldoProjection;
import br.com.api.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ContaServiceTest {

    @Mock
    private ContaRepository contaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private ContaService contaService;

    @Test
    void deveListarContasComSaldoCalculadoDoUsuario() {
        UUID usuarioId = UUID.randomUUID();
        ContaSaldoProjection conta = projection(UUID.randomUUID(), "Carteira", "DINHEIRO", "125.50");
        when(contaRepository.listarAtivasComSaldo(usuarioId)).thenReturn(List.of(conta));

        var resposta = contaService.listar(usuarioId);

        assertThat(resposta).hasSize(1);
        assertThat(resposta.getFirst().saldoAtual()).isEqualByComparingTo("125.50");
        verify(contaRepository).listarAtivasComSaldo(usuarioId);
    }

    @Test
    void deveCriarContaAssociadaAoUsuarioEDevolverSaldoAtual() {
        UUID usuarioId = UUID.randomUUID();
        UUID contaId = UUID.randomUUID();
        Usuario usuario = Usuario.builder().id(usuarioId).build();
        ContaSaldoProjection projection = projection(contaId, "Carteira", "DINHEIRO", "100.00");
        when(usuarioRepository.findById(usuarioId)).thenReturn(Optional.of(usuario));
        when(contaRepository.save(any(Conta.class))).thenAnswer(invocation -> {
            Conta conta = invocation.getArgument(0);
            conta.setId(contaId);
            return conta;
        });
        when(contaRepository.buscarAtivaComSaldo(usuarioId, contaId)).thenReturn(Optional.of(projection));

        var resposta = contaService.criar(
                usuarioId,
                new ContaRequest(" Carteira ", TipoConta.DINHEIRO, new BigDecimal("100.00"))
        );

        assertThat(resposta.nome()).isEqualTo("Carteira");
        assertThat(resposta.saldoAtual()).isEqualByComparingTo("100.00");
        assertThat(resposta.criadoEm()).isEqualTo(OffsetDateTime.parse("2026-01-01T00:00:00Z"));
        verify(contaRepository).save(argThat(conta ->
                conta.getUsuario().getId().equals(usuarioId) && conta.getNome().equals("Carteira")));
    }

    @Test
    void deveAtualizarSomenteContaAtivaDoUsuario() {
        UUID usuarioId = UUID.randomUUID();
        UUID contaId = UUID.randomUUID();
        Conta conta = Conta.builder()
                .id(contaId)
                .usuario(Usuario.builder().id(usuarioId).build())
                .nome("Conta")
                .tipo(TipoConta.CONTA_CORRENTE)
                .saldoInicial(BigDecimal.ZERO)
                .build();
        when(contaRepository.findByIdAndUsuario_IdAndAtivaTrue(contaId, usuarioId))
                .thenReturn(Optional.of(conta));
        ContaSaldoProjection respostaProjetada = projection(contaId, "Nova", "INVESTIMENTO", "25.00");
        when(contaRepository.buscarAtivaComSaldo(usuarioId, contaId))
                .thenReturn(Optional.of(respostaProjetada));

        var resposta = contaService.atualizar(
                usuarioId,
                contaId,
                new ContaRequest("Nova", TipoConta.INVESTIMENTO, new BigDecimal("20.00"))
        );

        assertThat(resposta.saldoAtual()).isEqualByComparingTo("25.00");
        assertThat(conta.getSaldoInicial()).isEqualByComparingTo("20.00");
        verify(contaRepository).save(conta);
    }

    @Test
    void deveInativarContaERecusarContaDeOutroUsuario() {
        UUID usuarioId = UUID.randomUUID();
        UUID contaId = UUID.randomUUID();
        when(contaRepository.findByIdAndUsuario_IdAndAtivaTrue(contaId, usuarioId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> contaService.inativar(usuarioId, contaId))
                .isInstanceOf(RecursoNaoEncontradoException.class);

        verify(contaRepository, never()).save(any(Conta.class));
    }

    @Test
    void deveMarcarContaDoUsuarioComoInativa() {
        UUID usuarioId = UUID.randomUUID();
        UUID contaId = UUID.randomUUID();
        Conta conta = Conta.builder()
                .id(contaId)
                .usuario(Usuario.builder().id(usuarioId).build())
                .nome("Conta")
                .tipo(TipoConta.CONTA_CORRENTE)
                .saldoInicial(BigDecimal.ZERO)
                .build();
        when(contaRepository.findByIdAndUsuario_IdAndAtivaTrue(contaId, usuarioId))
                .thenReturn(Optional.of(conta));

        contaService.inativar(usuarioId, contaId);

        assertThat(conta.getAtiva()).isFalse();
        verify(contaRepository).save(conta);
    }

    private ContaSaldoProjection projection(UUID id, String nome, String tipo, String saldoAtual) {
        ContaSaldoProjection projection = mock(ContaSaldoProjection.class);
        when(projection.getId()).thenReturn(id);
        when(projection.getNome()).thenReturn(nome);
        when(projection.getTipo()).thenReturn(tipo);
        when(projection.getSaldoInicial()).thenReturn(BigDecimal.ZERO);
        when(projection.getSaldoAtual()).thenReturn(new BigDecimal(saldoAtual));
        when(projection.getAtiva()).thenReturn(true);
        when(projection.getCriadoEm()).thenReturn(Instant.parse("2026-01-01T00:00:00Z"));
        return projection;
    }
}
