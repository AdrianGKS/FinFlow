package br.com.api.service;

import br.com.api.domain.entities.CartoesCredito;
import br.com.api.domain.entities.Categoria;
import br.com.api.domain.entities.Conta;
import br.com.api.domain.entities.Fatura;
import br.com.api.domain.entities.Transacao;
import br.com.api.domain.entities.Usuario;
import br.com.api.domain.enums.TipoCategoria;
import br.com.api.domain.enums.TipoTransacao;
import br.com.api.dto.transacao.TransacaoRequest;
import br.com.api.dto.transacao.TransacaoResponse;
import br.com.api.exception.RecursoNaoEncontradoException;
import br.com.api.exception.RegraDeNegocioException;
import br.com.api.repository.CartoesCreditoRepository;
import br.com.api.repository.CategoriaRepository;
import br.com.api.repository.ContaRepository;
import br.com.api.repository.TransacaoRepository;
import br.com.api.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class TransacaoService {

    private final TransacaoRepository transacaoRepository;
    private final ContaRepository contaRepository;
    private final CartoesCreditoRepository cartoesCreditoRepository;
    private final CategoriaRepository categoriaRepository;
    private final UsuarioRepository usuarioRepository;
    private final FaturaService faturaService;

    public TransacaoService(
            TransacaoRepository transacaoRepository,
            ContaRepository contaRepository,
            CartoesCreditoRepository cartoesCreditoRepository,
            CategoriaRepository categoriaRepository,
            UsuarioRepository usuarioRepository,
            FaturaService faturaService
    ) {
        this.transacaoRepository = transacaoRepository;
        this.contaRepository = contaRepository;
        this.cartoesCreditoRepository = cartoesCreditoRepository;
        this.categoriaRepository = categoriaRepository;
        this.usuarioRepository = usuarioRepository;
        this.faturaService = faturaService;
    }

    @Transactional
    public List<TransacaoResponse> criar(UUID usuarioId, TransacaoRequest request) {
        if (request.tipo() == TipoTransacao.TRANSFERENCIA) {
            return criarTransferencia(usuarioId, request);
        }

        if (!request.isDestinoExclusivo()) {
            throw new RegraDeNegocioException("Informe exatamente um destino: contaId ou cartaoId.");
        }
        if (request.tipo() != TipoTransacao.RECEITA && request.tipo() != TipoTransacao.DESPESA) {
            throw new RegraDeNegocioException("Somente receitas e despesas podem ser lançadas por este endpoint.");
        }

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
        Conta conta = request.contaId() == null ? null : contaRepository
                .findByIdAndUsuario_IdAndAtivaTrue(request.contaId(), usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Conta não encontrada."));
        CartoesCredito cartao = request.cartaoId() == null ? null : cartoesCreditoRepository
                .findByIdAndUsuario_IdAndAtivoTrue(request.cartaoId(), usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cartão não encontrado."));
        Categoria categoria = buscarCategoria(usuarioId, request);

        int quantidade = request.numeroParcelas() == null ? 1 : request.numeroParcelas();
        if (request.valor().compareTo(BigDecimal.valueOf(quantidade, 2)) < 0) {
            throw new RegraDeNegocioException("O valor deve permitir ao menos R$ 0,01 em cada parcela.");
        }
        UUID parcelamentoId = quantidade > 1 ? UUID.randomUUID() : null;
        BigDecimal valorParcela = request.valor()
                .divide(BigDecimal.valueOf(quantidade), 2, RoundingMode.HALF_UP);
        BigDecimal valorPrimeiraParcela = request.valor()
                .subtract(valorParcela.multiply(BigDecimal.valueOf(quantidade - 1L)));
        List<Transacao> transacoes = new ArrayList<>(quantidade);

        for (int parcela = 1; parcela <= quantidade; parcela++) {
            LocalDate dataParcela = request.dataTransacao().plusMonths(parcela - 1L);
            Fatura fatura = cartao == null ? null : faturaService.buscarOuCriarFatura(cartao, dataParcela);
            transacoes.add(Transacao.builder()
                    .usuario(usuario)
                    .conta(conta)
                    .fatura(fatura)
                    .categoria(categoria)
                    .tipo(request.tipo())
                    .descricao(request.descricao().trim())
                    .valor(parcela == 1 ? valorPrimeiraParcela : valorParcela)
                    .dataTransacao(request.dataTransacao())
                    .dataEfetivacao(dataParcela)
                    .efetivada(request.efetivada() != null && request.efetivada())
                    .parcelamentoId(parcelamentoId)
                    .numeroParcela(quantidade > 1 ? (short) parcela : null)
                    .totalParcelas(quantidade > 1 ? (short) quantidade : null)
                    .build());
        }

        return transacaoRepository.saveAll(transacoes).stream()
                .map(TransacaoResponse::from)
                .toList();
    }

    private List<TransacaoResponse> criarTransferencia(UUID usuarioId, TransacaoRequest request) {
        if (!request.isDestinoExclusivo()) {
            throw new RegraDeNegocioException("Transferência exige conta de origem e conta de destino.");
        }
        if (request.contaId().equals(request.contaDestinoId())) {
            throw new RegraDeNegocioException("A conta de origem e a conta de destino devem ser diferentes.");
        }
        if (request.cartaoId() != null || request.categoriaId() != null) {
            throw new RegraDeNegocioException("Transferência não pode ter cartão ou categoria.");
        }
        if (request.numeroParcelas() != null && request.numeroParcelas() != 1) {
            throw new RegraDeNegocioException("Transferência não pode ser parcelada.");
        }

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
        Conta contaOrigem = contaRepository
                .findByIdAndUsuario_IdAndAtivaTrue(request.contaId(), usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Conta de origem não encontrada."));
        Conta contaDestino = contaRepository
                .findByIdAndUsuario_IdAndAtivaTrue(request.contaDestinoId(), usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Conta de destino não encontrada."));

        Transacao transferencia = Transacao.builder()
                .usuario(usuario)
                .conta(contaOrigem)
                .contaDestino(contaDestino)
                .tipo(TipoTransacao.TRANSFERENCIA)
                .descricao(request.descricao().trim())
                .valor(request.valor())
                .dataTransacao(request.dataTransacao())
                .dataEfetivacao(request.dataTransacao())
                .efetivada(request.efetivada() != null && request.efetivada())
                .build();

        return List.of(TransacaoResponse.from(transacaoRepository.save(transferencia)));
    }

    private Categoria buscarCategoria(UUID usuarioId, TransacaoRequest request) {
        if (request.categoriaId() == null) {
            return null;
        }
        TipoCategoria tipoCategoria = request.tipo() == TipoTransacao.RECEITA
                ? TipoCategoria.RECEITA
                : TipoCategoria.DESPESA;
        Categoria categoria = categoriaRepository.findByIdAndUsuario_IdAndAtivaTrue(request.categoriaId(), usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Categoria não encontrada."));
        if (categoria.getTipo() != tipoCategoria) {
            throw new RegraDeNegocioException("A categoria não corresponde ao tipo da transação.");
        }
        return categoria;
    }
}
