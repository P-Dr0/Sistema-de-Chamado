package br.inatel.chamados.dto;

import br.inatel.chamados.model.StatusChamado;
import jakarta.validation.constraints.NotNull;

/** Corpo de PATCH /api/chamados/{id}/status. */
public record AtualizarStatusRequest(
        @NotNull(message = "Novo status é obrigatório")
        StatusChamado status
) {
}
