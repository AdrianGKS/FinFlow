package br.com.api.dto.transacao;

import br.com.api.domain.enums.TipoTransacao;
import jakarta.validation.Valid;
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

        @Valid
        Origem origem,

        @Valid
        Destino destino,

        UUID categoriaId,

        @Valid
        Parcelamento parcelamento,

        Boolean efetivada
) {
    @AssertTrue(message = "Origem e destino devem corresponder ao tipo da transação")
    public boolean isCombinacaoOrigemDestinoValida() {
        if (tipo == null) {
            return true;
        }
        boolean origemValida = origem != null && origem.tipo() != null && origem.id() != null;
        boolean destinoValido = destino != null && destino.contaId() != null;
        return switch (tipo) {
            case RECEITA -> origem == null && destinoValido;
            case DESPESA -> origemValida && destino == null;
            case TRANSFERENCIA -> origemValida
                    && origem.tipo() == Origem.Tipo.CONTA
                    && destinoValido;
            case PAGAMENTO_FATURA -> false;
        };
    }

    public record Origem(
            @NotNull Tipo tipo,
            @NotNull UUID id
    ) {
        public enum Tipo {
            CONTA,
            CARTAO
        }
    }

    public record Destino(
            @NotNull UUID contaId
    ) {
    }

    public record Parcelamento(
            @NotNull
            @Min(value = 1, message = "Número de parcelas deve ser no mínimo 1")
            @Max(value = Short.MAX_VALUE, message = "Número de parcelas excede o limite permitido")
            Short numeroParcelas
    ) {
    }
}
