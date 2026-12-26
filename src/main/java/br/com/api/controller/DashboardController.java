package br.com.api.controller;

import br.com.api.dto.dashboard.ResumoDashboardResponse;
import br.com.api.dto.dashboard.GastoPorCategoriaResponse;
import br.com.api.security.JwtService;
import br.com.api.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/dashboard")
@Tag(name = "Dashboard", description = "Métricas consolidadas do ciclo financeiro")
public class DashboardController {

    private final DashboardService dashboardService;
    private final JwtService jwtService;

    public DashboardController(DashboardService dashboardService, JwtService jwtService) {
        this.dashboardService = dashboardService;
        this.jwtService = jwtService;
    }

    @GetMapping("/resumo")
    @Operation(summary = "Retorna o resumo financeiro do ciclo solicitado")
    public ResumoDashboardResponse resumo(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam int mes,
            @RequestParam int ano
    ) {
        return dashboardService.resumo(jwtService.extractUserId(jwt), mes, ano);
    }

    @GetMapping("/gastos-por-categoria")
    @Operation(summary = "Retorna os gastos por categoria no ciclo solicitado")
    public List<GastoPorCategoriaResponse> gastosPorCategoria(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam int mes,
            @RequestParam int ano
    ) {
        return dashboardService.gastosPorCategoria(jwtService.extractUserId(jwt), mes, ano);
    }
}
