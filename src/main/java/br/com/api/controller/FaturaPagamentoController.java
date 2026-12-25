package br.com.api.controller;

import br.com.api.dto.cartao.PagarFaturaRequest;
import br.com.api.security.JwtService;
import br.com.api.service.FaturaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/faturas")
@Tag(name = "Faturas", description = "Pagamento e estorno de faturas")
public class FaturaPagamentoController {

    private final FaturaService faturaService;
    private final JwtService jwtService;

    public FaturaPagamentoController(FaturaService faturaService, JwtService jwtService) {
        this.faturaService = faturaService;
        this.jwtService = jwtService;
    }

    @PostMapping("/{id}/pagar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Paga uma fatura debitando uma conta")
    public void pagar(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody PagarFaturaRequest request
    ) {
        faturaService.pagar(jwtService.extractUserId(jwt), id, request.contaId());
    }

    @PostMapping("/{id}/estornar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Estorna o pagamento e reabre a fatura")
    public void estornar(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        faturaService.estornarPagamento(jwtService.extractUserId(jwt), id);
    }
}
