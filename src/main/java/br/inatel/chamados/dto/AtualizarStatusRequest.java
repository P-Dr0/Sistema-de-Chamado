package br.inatel.chamados.dto;

import br.inatel.chamados.model.StatusChamado;

/** Corpo de PATCH /chamados/{id}/status. */
public record AtualizarStatusRequest(StatusChamado status) {
}
