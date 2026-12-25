package br.com.api.dto.cartao;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record PagarFaturaRequest(
        @NotNull(message = "Conta é obrigatória")
        UUID contaId
) {
}
