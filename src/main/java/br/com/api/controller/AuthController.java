package br.com.api.controller;

import br.com.api.dto.auth.AuthResponse;
import br.com.api.dto.auth.LoginRequest;
import br.com.api.dto.auth.RegisterRequest;
import br.com.api.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticação", description = "Cadastro de usuários e emissão de tokens JWT")
@SecurityRequirements
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cadastra um novo usuário, cria categorias padrão e retorna o JWT")
    public AuthResponse register(
            @Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    @Operation(summary = "Autentica um usuário existente e retorna o JWT")
    public AuthResponse login(@Valid @RequestBody LoginRequest request){
        return  authService.login(request);
    }
}