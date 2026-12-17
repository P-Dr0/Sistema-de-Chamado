package br.inatel.chamados.dto;

import jakarta.validation.constraints.NotNull;

/** Corpo de PATCH /api/chamados/{id}/tecnico. */
public record AtribuirTecnicoRequest(
        @NotNull(message = "Técnico é obrigatório")
        Long tecnicoId
) {
}
