package br.com.api.service;

import br.com.api.domain.entities.CartoesCredito;
import br.com.api.domain.entities.Usuario;
import br.com.api.dto.cartao.CartaoRequest;
import br.com.api.exception.RecursoNaoEncontradoException;
import br.com.api.repository.CartaoLimiteProjection;
import br.com.api.repository.CartoesCreditoRepository;
import br.com.api.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CartaoServiceTest {

    @Mock
    private CartoesCreditoRepository cartoesCreditoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private CartaoService cartaoService;

    @Test
    void deveListarCartoesComLimitesCalculadosDoUsuario() {
        UUID usuarioId = UUID.randomUUID();
        CartaoLimiteProjection cartao = projection(UUID.randomUUID());
        when(cartoesCreditoRepository.listarAtivosComLimite(usuarioId)).thenReturn(List.of(cartao));

        var resposta = cartaoService.listar(usuarioId);

        assertThat(resposta).hasSize(1);
        assertThat(resposta.getFirst().limiteTotal()).isEqualByComparingTo("1000.00");
        assertThat(resposta.getFirst().limiteUtilizado()).isEqualByComparingTo("250.00");
        assertThat(resposta.getFirst().limiteDisponivel()).isEqualByComparingTo("750.00");
        verify(cartoesCreditoRepository).listarAtivosComLimite(usuarioId);
    }

    @Test
    void deveCriarCartaoAssociadoAoUsuarioAutenticado() {
        UUID usuarioId = UUID.randomUUID();
        UUID cartaoId = UUID.randomUUID();
        Usuario usuario = Usuario.builder().id(usuarioId).build();
        when(usuarioRepository.findById(usuarioId)).thenReturn(Optional.of(usuario));
        when(cartoesCreditoRepository.save(any(CartoesCredito.class))).thenAnswer(invocation -> {
            CartoesCredito cartao = invocation.getArgument(0);
            cartao.setId(cartaoId);
            return cartao;
        });
        CartaoLimiteProjection respostaProjetada = projection(cartaoId);
        when(cartoesCreditoRepository.buscarAtivoComLimite(usuarioId, cartaoId))
                .thenReturn(Optional.of(respostaProjetada));

        var resposta = cartaoService.criar(
                usuarioId,
                new CartaoRequest(" Cartão principal ", new BigDecimal("1000.00"), (short) 10, (short) 20)
        );

        assertThat(resposta.id()).isEqualTo(cartaoId);
        assertThat(resposta.limiteDisponivel()).isEqualByComparingTo("750.00");
        verify(cartoesCreditoRepository).save(argThat(cartao ->
                cartao.getUsuario().getId().equals(usuarioId)
                        && cartao.getNome().equals("Cartão principal")
                        && cartao.getLimite().compareTo(new BigDecimal("1000.00")) == 0));
    }

    @Test
    void deveAtualizarSomenteCartaoAtivoDoUsuario() {
        UUID usuarioId = UUID.randomUUID();
        UUID cartaoId = UUID.randomUUID();
        CartoesCredito cartao = CartoesCredito.builder()
                .id(cartaoId)
                .usuario(Usuario.builder().id(usuarioId).build())
                .nome("Cartão")
                .limite(new BigDecimal("1000.00"))
                .diaFechamento((short) 10)
                .diaVencimento((short) 20)
                .build();
        when(cartoesCreditoRepository.findByIdAndUsuario_IdAndAtivoTrue(cartaoId, usuarioId))
                .thenReturn(Optional.of(cartao));
        CartaoLimiteProjection respostaProjetada = projection(cartaoId);
        when(cartoesCreditoRepository.buscarAtivoComLimite(usuarioId, cartaoId))
                .thenReturn(Optional.of(respostaProjetada));

        cartaoService.atualizar(
                usuarioId,
                cartaoId,
                new CartaoRequest("Novo cartão", new BigDecimal("2000.00"), (short) 5, (short) 15)
        );

        assertThat(cartao.getNome()).isEqualTo("Novo cartão");
        assertThat(cartao.getLimite()).isEqualByComparingTo("2000.00");
        assertThat(cartao.getDiaFechamento()).isEqualTo((short) 5);
        assertThat(cartao.getDiaVencimento()).isEqualTo((short) 15);
        verify(cartoesCreditoRepository).save(cartao);
    }

    @Test
    void deveInativarCartaoDoUsuarioERecusarCartaoDeOutroUsuario() {
        UUID usuarioId = UUID.randomUUID();
        UUID cartaoId = UUID.randomUUID();
        when(cartoesCreditoRepository.findByIdAndUsuario_IdAndAtivoTrue(cartaoId, usuarioId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> cartaoService.inativar(usuarioId, cartaoId))
                .isInstanceOf(RecursoNaoEncontradoException.class);

        verify(cartoesCreditoRepository, never()).save(any(CartoesCredito.class));
    }

    @Test
    void deveMarcarCartaoDoUsuarioComoInativo() {
        UUID usuarioId = UUID.randomUUID();
        UUID cartaoId = UUID.randomUUID();
        CartoesCredito cartao = CartoesCredito.builder()
                .id(cartaoId)
                .usuario(Usuario.builder().id(usuarioId).build())
                .nome("Cartão")
                .limite(new BigDecimal("1000.00"))
                .diaFechamento((short) 10)
                .diaVencimento((short) 20)
                .build();
        when(cartoesCreditoRepository.findByIdAndUsuario_IdAndAtivoTrue(cartaoId, usuarioId))
                .thenReturn(Optional.of(cartao));

        cartaoService.inativar(usuarioId, cartaoId);

        assertThat(cartao.getAtivo()).isFalse();
        verify(cartoesCreditoRepository).save(cartao);
    }

    private CartaoLimiteProjection projection(UUID id) {
        CartaoLimiteProjection projection = mock(CartaoLimiteProjection.class);
        when(projection.getId()).thenReturn(id);
        when(projection.getNome()).thenReturn("Cartão principal");
        when(projection.getLimiteTotal()).thenReturn(new BigDecimal("1000.00"));
        when(projection.getLimiteUtilizado()).thenReturn(new BigDecimal("250.00"));
        when(projection.getLimiteDisponivel()).thenReturn(new BigDecimal("750.00"));
        when(projection.getDiaFechamento()).thenReturn((short) 10);
        when(projection.getDiaVencimento()).thenReturn((short) 20);
        when(projection.getAtivo()).thenReturn(true);
        when(projection.getCriadoEm()).thenReturn(Instant.parse("2026-01-01T00:00:00Z"));
        return projection;
    }
}
