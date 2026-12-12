package br.com.api.dto.conta;

import br.com.api.domain.enums.TipoConta;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ContaRequest(
        @NotBlank(message = "Nome é obrigatório")
        @Size(max = 100, message = "Nome deve ter no máximo 100 caracteres")
        String nome,

        @NotNull(message = "Tipo é obrigatório")
        TipoConta tipo,

        @NotNull(message = "Saldo inicial é obrigatório")
        @Digits(integer = 13, fraction = 2, message = "Saldo inicial deve ter no máximo 13 dígitos inteiros e 2 decimais")
        BigDecimal saldoInicial
) {
}
