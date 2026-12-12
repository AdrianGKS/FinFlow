package br.com.api.controller;

import br.com.api.dto.conta.ContaRequest;
import br.com.api.dto.conta.ContaResponse;
import br.com.api.security.JwtService;
import br.com.api.service.ContaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/contas")
@Tag(name = "Contas", description = "Gestão de contas e carteiras com saldo calculado")
public class ContaController {

    private final ContaService contaService;
    private final JwtService jwtService;

    public ContaController(ContaService contaService, JwtService jwtService) {
        this.contaService = contaService;
        this.jwtService = jwtService;
    }

    @GetMapping
    @Operation(summary = "Lista contas ativas do usuário autenticado com saldo atual")
    public List<ContaResponse> listar(@AuthenticationPrincipal Jwt jwt) {
        return contaService.listar(usuarioId(jwt));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cria uma conta para o usuário autenticado")
    public ContaResponse criar(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ContaRequest request
    ) {
        return contaService.criar(usuarioId(jwt), request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza uma conta ativa do usuário autenticado")
    public ContaResponse atualizar(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody ContaRequest request
    ) {
        return contaService.atualizar(usuarioId(jwt), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Inativa uma conta do usuário autenticado")
    public void inativar(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        contaService.inativar(usuarioId(jwt), id);
    }

    private UUID usuarioId(Jwt jwt) {
        return jwtService.extractUserId(jwt);
    }
}
