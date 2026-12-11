package br.com.api.controller;

import br.com.api.domain.enums.TipoCategoria;
import br.com.api.dto.categoria.CategoriaRequest;
import br.com.api.dto.categoria.CategoriaResponse;
import br.com.api.security.JwtService;
import br.com.api.service.CategoriaService;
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
@RequestMapping("/api/categorias")
@Tag(name = "Categorias", description = "Gestão de categorias pessoais de receitas e despesas")
public class CategoriaController {

    private final CategoriaService categoriaService;
    private final JwtService jwtService;

    public CategoriaController(CategoriaService categoriaService, JwtService jwtService) {
        this.categoriaService = categoriaService;
        this.jwtService = jwtService;
    }

    @GetMapping
    @Operation(summary = "Lista categorias ativas do usuário autenticado, opcionalmente filtradas por tipo")
    public List<CategoriaResponse> listar(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) TipoCategoria tipo
    ) {
        return categoriaService.listar(usuarioId(jwt), tipo);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cria uma categoria para o usuário autenticado")
    public CategoriaResponse criar(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CategoriaRequest request
    ) {
        return categoriaService.criar(usuarioId(jwt), request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza uma categoria ativa pertencente ao usuário autenticado")
    public CategoriaResponse atualizar(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody CategoriaRequest request
    ) {
        return categoriaService.atualizar(usuarioId(jwt), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Desativa uma categoria pertencente ao usuário autenticado")
    public void excluir(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        categoriaService.excluir(usuarioId(jwt), id);
    }

    private UUID usuarioId(Jwt jwt) {
        return jwtService.extractUserId(jwt);
    }
}
