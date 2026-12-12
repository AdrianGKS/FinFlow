package br.com.api.controller;

import br.com.api.dto.cartao.CartaoRequest;
import br.com.api.dto.cartao.CartaoResponse;
import br.com.api.security.JwtService;
import br.com.api.service.CartaoService;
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
@RequestMapping("/api/cartoes")
@Tag(name = "Cartões de crédito", description = "Gestão de cartões e limites de crédito")
public class CartaoController {

    private final CartaoService cartaoService;
    private final JwtService jwtService;

    public CartaoController(CartaoService cartaoService, JwtService jwtService) {
        this.cartaoService = cartaoService;
        this.jwtService = jwtService;
    }

    @GetMapping
    @Operation(summary = "Lista cartões ativos do usuário autenticado com limites calculados")
    public List<CartaoResponse> listar(@AuthenticationPrincipal Jwt jwt) {
        return cartaoService.listar(usuarioId(jwt));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cria um cartão para o usuário autenticado")
    public CartaoResponse criar(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CartaoRequest request
    ) {
        return cartaoService.criar(usuarioId(jwt), request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza um cartão ativo do usuário autenticado")
    public CartaoResponse atualizar(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody CartaoRequest request
    ) {
        return cartaoService.atualizar(usuarioId(jwt), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Inativa um cartão do usuário autenticado")
    public void inativar(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        cartaoService.inativar(usuarioId(jwt), id);
    }

    private UUID usuarioId(Jwt jwt) {
        return jwtService.extractUserId(jwt);
    }
}
