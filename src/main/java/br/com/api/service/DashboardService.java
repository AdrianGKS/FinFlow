package br.com.api.service;

import br.com.api.domain.entities.Usuario;
import br.com.api.dto.dashboard.ResumoDashboardResponse;
import br.com.api.exception.RecursoNaoEncontradoException;
import br.com.api.exception.RegraDeNegocioException;
import br.com.api.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;

@Service
public class DashboardService {

    private final ContaRepository contaRepository;
    private final FaturaRepository faturaRepository;
    private final TransacaoRepository transacaoRepository;
    private final UsuarioRepository usuarioRepository;

    public DashboardService(
            ContaRepository contaRepository,
            FaturaRepository faturaRepository,
            TransacaoRepository transacaoRepository,
            UsuarioRepository usuarioRepository
    ) {
        this.contaRepository = contaRepository;
        this.faturaRepository = faturaRepository;
        this.transacaoRepository = transacaoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public ResumoDashboardResponse resumo(UUID usuarioId, int mes, int ano) {
        if (mes < 1 || mes > 12 || ano < 2000 || ano > Short.MAX_VALUE) {
            throw new RegraDeNegocioException("A competência informada é inválida.");
        }

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
        LocalDate dataInicio = inicioDoCiclo(YearMonth.of(ano, mes), usuario.getDiaInicioCiclo());
        LocalDate proximoInicio = inicioDoCiclo(YearMonth.of(ano, mes).plusMonths(1), usuario.getDiaInicioCiclo());
        LocalDate dataFim = proximoInicio.minusDays(1);

        BigDecimal saldoAtualTotal = contaRepository.listarAtivasComSaldo(usuarioId).stream()
                .map(ContaSaldoProjection::getSaldoAtual)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        TransacaoResumoProjection transacoes = transacaoRepository.somarReceitasEDespesasNoPeriodo(
                usuarioId, dataInicio, dataFim);
        BigDecimal receitasCiclo = transacoes.getReceitasCiclo();
        BigDecimal despesasCiclo = transacoes.getDespesasCiclo();
        BigDecimal faturasEmAberto = faturaRepository.somarFaturasEmAberto(usuarioId);
        BigDecimal previsaoFechamento = saldoAtualTotal.add(receitasCiclo).subtract(despesasCiclo);

        return new ResumoDashboardResponse(
                dataInicio,
                dataFim,
                saldoAtualTotal,
                receitasCiclo,
                despesasCiclo,
                faturasEmAberto,
                previsaoFechamento
        );
    }

    private LocalDate inicioDoCiclo(YearMonth mes, Short diaInicioCiclo) {
        return mes.atDay(Math.min(diaInicioCiclo, mes.lengthOfMonth()));
    }
}
