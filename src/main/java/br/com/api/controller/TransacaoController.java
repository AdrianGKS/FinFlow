package br.com.api.controller;

import br.com.api.domain.enums.EscopoExclusaoTransacao;
import br.com.api.dto.transacao.TransacaoRequest;
import br.com.api.dto.transacao.TransacaoResponse;
import br.com.api.security.JwtService;
import br.com.api.service.TransacaoService;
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
@RequestMapping("/api/transacoes")
@Tag(name = "Transações", description = "Lançamento de receitas e despesas")
public class TransacaoController {

    private final TransacaoService transacaoService;
    private final JwtService jwtService;

    public TransacaoController(TransacaoService transacaoService, JwtService jwtService) {
        this.transacaoService = transacaoService;
        this.jwtService = jwtService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cria receita, despesa ou transferência entre contas, com suporte a parcelamento")
    public List<TransacaoResponse> criar(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody TransacaoRequest request
    ) {
        UUID usuarioId = jwtService.extractUserId(jwt);
        return transacaoService.criar(usuarioId, request);
    }

    @PatchMapping("/{id}/efetivar")
    @Operation(summary = "Alterna o status de efetivação de uma transação prevista")
    public TransacaoResponse alternarEfetivada(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id
    ) {
        return transacaoService.alternarEfetivada(jwtService.extractUserId(jwt), id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Exclui uma transação parcelada conforme o escopo informado")
    public void excluir(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @RequestParam EscopoExclusaoTransacao escopo
    ) {
        transacaoService.excluir(jwtService.extractUserId(jwt), id, escopo);
    }
}
