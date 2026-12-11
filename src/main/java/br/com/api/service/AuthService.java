package br.com.api.service;

import br.com.api.domain.entities.Usuario;
import br.com.api.dto.auth.AuthResponse;
import br.com.api.dto.auth.LoginRequest;
import br.com.api.dto.auth.RegisterRequest;
import br.com.api.dto.auth.UserSummaryResponse;
import br.com.api.exception.ConflitoException;
import br.com.api.repository.UsuarioRepository;
import br.com.api.security.JwtService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {

    private static final short DIA_INICIO_CICLO_PADRAO = 1;
    private static final String CREDENCIAIS_INVALIDAS = "E-mail ou senha inválidos.";

    private final UsuarioRepository usuarioRepository;
    private final CategoriaOnboardingService categoriaOnboardingService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UsuarioRepository usuarioRepository, CategoriaOnboardingService categoriaOnboardingService, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.usuarioRepository = usuarioRepository;
        this.categoriaOnboardingService = categoriaOnboardingService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String emailNormalizado = normalizarEmail(request.email());

        if (usuarioRepository.existsByEmail(emailNormalizado)) {
            throw new ConflitoException("Já existe um usuário cadastrado com este e-mail.");
        }

        short diaCiclo = request.diaInicioCiclo() != null
                ? request.diaInicioCiclo()
                : DIA_INICIO_CICLO_PADRAO;

        Usuario novoUsuario = Usuario.builder()
                .nome(request.nome().trim())
                .email(emailNormalizado)
                .senhaHash(passwordEncoder.encode(request.senha()))
                .diaInicioCiclo(diaCiclo)
                .build();

        Usuario usuarioSalvo = usuarioRepository.save(novoUsuario);
        categoriaOnboardingService.criarCategoriasPadrao(usuarioSalvo);

        return gerarRespostaAutenticacao(usuarioSalvo);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String emailNormalizado = normalizarEmail(request.email());

        Usuario usuario = usuarioRepository.findByEmail(emailNormalizado)
                .orElseThrow(() -> new BadCredentialsException(CREDENCIAIS_INVALIDAS));

        if (!passwordEncoder.matches(request.senha(), usuario.getSenhaHash())) {
            throw new BadCredentialsException(CREDENCIAIS_INVALIDAS);
        }

        return gerarRespostaAutenticacao(usuario);
    }

    private AuthResponse gerarRespostaAutenticacao(Usuario usuario) {
        String token = jwtService.generateToken(
                usuario.getId(),
                usuario.getEmail(),
                usuario.getNome()
        );
        return AuthResponse.bearer(
                token,
                jwtService.getExpirationSeconds(),
                UserSummaryResponse.from(usuario)
        );
    }

    private String normalizarEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
