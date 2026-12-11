package br.com.api.service;

import br.com.api.domain.entities.Usuario;
import br.com.api.dto.auth.AuthResponse;
import br.com.api.dto.auth.LoginRequest;
import br.com.api.dto.auth.RegisterRequest;
import br.com.api.exception.ConflitoException;
import br.com.api.repository.UsuarioRepository;
import br.com.api.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private CategoriaOnboardingService categoriaOnboardingService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    @Test
    void deveCadastrarUsuarioNormalizandoEmailEDisparandoOnboarding() {
        UUID userId = UUID.randomUUID();
        RegisterRequest request = new RegisterRequest("  Adrian Keller  ", "  ADRIAN@FinFlow.com ", "senhaForte123", null);

        when(usuarioRepository.existsByEmail("adrian@finflow.com")).thenReturn(false);
        when(passwordEncoder.encode("senhaForte123")).thenReturn("$2a$10$hashed");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setId(userId);
            return u;
        });
        when(jwtService.generateToken(userId, "adrian@finflow.com", "Adrian Keller")).thenReturn("jwt-token");
        when(jwtService.getExpirationSeconds()).thenReturn(86400L);

        AuthResponse response = authService.register(request);

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        Usuario salvo = captor.getValue();

        assertThat(salvo.getNome()).isEqualTo("Adrian Keller");
        assertThat(salvo.getEmail()).isEqualTo("adrian@finflow.com");
        assertThat(salvo.getSenhaHash()).isEqualTo("$2a$10$hashed");
        assertThat(salvo.getDiaInicioCiclo()).isEqualTo((short) 1);

        verify(categoriaOnboardingService).criarCategoriasPadrao(salvo);

        assertThat(response.accessToken()).isEqualTo("jwt-token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(86400L);
        assertThat(response.usuario().id()).isEqualTo(userId);
    }

    @Test
    void deveRespeitarDiaInicioCicloInformadoNoCadastro() {
        UUID userId = UUID.randomUUID();
        RegisterRequest request = new RegisterRequest("Adrian", "adrian@finflow.com", "senhaForte123", (short) 5);

        when(usuarioRepository.existsByEmail("adrian@finflow.com")).thenReturn(false);
        when(passwordEncoder.encode("senhaForte123")).thenReturn("$2a$10$hashed");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setId(userId);
            return u;
        });
        when(jwtService.generateToken(userId, "adrian@finflow.com", "Adrian")).thenReturn("jwt-token");
        when(jwtService.getExpirationSeconds()).thenReturn(86400L);

        AuthResponse response = authService.register(request);

        assertThat(response.usuario().diaInicioCiclo()).isEqualTo((short) 5);
    }

    @Test
    void deveLancarConflictQuandoEmailJaEstiverCadastrado() {
        RegisterRequest request = new RegisterRequest("Adrian", "adrian@finflow.com", "senhaForte123", null);
        when(usuarioRepository.existsByEmail("adrian@finflow.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(ConflitoException.class);

        verify(usuarioRepository, never()).save(any());
        verify(categoriaOnboardingService, never()).criarCategoriasPadrao(any());
    }

    @Test
    void deveAutenticarUsuarioComCredenciaisValidas() {
        UUID userId = UUID.randomUUID();
        Usuario usuario = Usuario.builder()
                .id(userId)
                .nome("Adrian")
                .email("adrian@finflow.com")
                .senhaHash("$2a$10$hashed")
                .diaInicioCiclo((short) 1)
                .build();

        when(usuarioRepository.findByEmail("adrian@finflow.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("senhaForte123", "$2a$10$hashed")).thenReturn(true);
        when(jwtService.generateToken(userId, "adrian@finflow.com", "Adrian")).thenReturn("jwt-token");
        when(jwtService.getExpirationSeconds()).thenReturn(86400L);

        AuthResponse response = authService.login(new LoginRequest("ADRIAN@finflow.com", "senhaForte123"));

        assertThat(response.accessToken()).isEqualTo("jwt-token");
        assertThat(response.usuario().email()).isEqualTo("adrian@finflow.com");
    }

    @Test
    void deveLancarBadCredentialsQuandoEmailNaoEncontrado() {
        when(usuarioRepository.findByEmail("naoexiste@finflow.com")).thenReturn(Optional.empty());

        LoginRequest request = new LoginRequest("naoexiste@finflow.com", "senhaForte123");

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void deveLancarBadCredentialsQuandoSenhaIncorreta() {
        Usuario usuario = Usuario.builder()
                .id(UUID.randomUUID())
                .nome("Adrian")
                .email("adrian@finflow.com")
                .senhaHash("$2a$10$hashed")
                .build();

        when(usuarioRepository.findByEmail("adrian@finflow.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("senhaErrada", "$2a$10$hashed")).thenReturn(false);

        LoginRequest request = new LoginRequest("adrian@finflow.com", "senhaErrada");

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BadCredentialsException.class);
    }
}