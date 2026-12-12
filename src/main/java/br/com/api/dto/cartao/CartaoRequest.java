package br.com.api.dto.cartao;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CartaoRequest(
        @NotBlank(message = "Nome é obrigatório")
        @Size(max = 100, message = "Nome deve ter no máximo 100 caracteres")
        String nome,

        @NotNull(message = "Limite é obrigatório")
        @DecimalMin(value = "0.0", inclusive = false, message = "Limite deve ser maior que zero")
        @Digits(integer = 13, fraction = 2, message = "Limite deve ter no máximo 13 dígitos inteiros e 2 decimais")
        BigDecimal limite,

        @NotNull(message = "Dia de fechamento é obrigatório")
        @Min(value = 1, message = "Dia de fechamento deve estar entre 1 e 31")
        @Max(value = 31, message = "Dia de fechamento deve estar entre 1 e 31")
        Short diaFechamento,

        @NotNull(message = "Dia de vencimento é obrigatório")
        @Min(value = 1, message = "Dia de vencimento deve estar entre 1 e 31")
        @Max(value = 31, message = "Dia de vencimento deve estar entre 1 e 31")
        Short diaVencimento
) {
}
