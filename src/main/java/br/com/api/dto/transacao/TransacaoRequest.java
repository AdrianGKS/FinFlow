package br.com.api.dto.transacao;

import br.com.api.domain.enums.TipoTransacao;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record TransacaoRequest(
        UUID contaId,
        UUID contaDestinoId,
        UUID cartaoId,
        UUID categoriaId,

        @NotNull(message = "Tipo é obrigatório")
        TipoTransacao tipo,

        @NotBlank(message = "Descrição é obrigatória")
        @Size(max = 255, message = "Descrição deve ter no máximo 255 caracteres")
        String descricao,

        @NotNull(message = "Valor é obrigatório")
        @DecimalMin(value = "0.01", message = "Valor deve ser maior que zero")
        @Digits(integer = 13, fraction = 2, message = "Valor deve ter no máximo 13 dígitos inteiros e 2 decimais")
        BigDecimal valor,

        @NotNull(message = "Data da transação é obrigatória")
        LocalDate dataTransacao,

        @Min(value = 1, message = "Número de parcelas deve ser no mínimo 1")
        @Max(value = Short.MAX_VALUE, message = "Número de parcelas excede o limite permitido")
        Short numeroParcelas,

        Boolean efetivada
) {
    // Mantido para compatibilidade com chamadas Java existentes que não usam contaDestinoId.
    public TransacaoRequest(
            UUID contaId,
            UUID cartaoId,
            UUID categoriaId,
            TipoTransacao tipo,
            String descricao,
            BigDecimal valor,
            LocalDate dataTransacao,
            Short numeroParcelas,
            Boolean efetivada
    ) {
        this(contaId, null, cartaoId, categoriaId, tipo, descricao, valor, dataTransacao, numeroParcelas, efetivada);
    }

    @AssertTrue(message = "Informe exatamente um destino válido")
    public boolean isDestinoExclusivo() {
        if (tipo == TipoTransacao.TRANSFERENCIA) {
            return contaId != null && contaDestinoId != null && cartaoId == null;
        }
        return contaDestinoId == null && (contaId == null) != (cartaoId == null);
    }
}
