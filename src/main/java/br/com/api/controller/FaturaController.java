package br.com.api.controller;

import br.com.api.dto.cartao.FaturaResponse;
import br.com.api.security.JwtService;
import br.com.api.service.FaturaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/cartoes/{id}/faturas")
@Tag(name = "Faturas", description = "Consulta de faturas de cartões de crédito")
public class FaturaController {

    private final FaturaService faturaService;
    private final JwtService jwtService;

    public FaturaController(FaturaService faturaService, JwtService jwtService) {
        this.faturaService = faturaService;
        this.jwtService = jwtService;
    }

    @GetMapping
    @Operation(summary = "Consulta uma fatura por cartão e competência, incluindo total e itens")
    public FaturaResponse buscar(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("id") UUID cartaoId,
            @RequestParam int mes,
            @RequestParam int ano
    ) {
        return faturaService.buscarPorCartaoECompetencia(jwtService.extractUserId(jwt), cartaoId, mes, ano);
    }
}
