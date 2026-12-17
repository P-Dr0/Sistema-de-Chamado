package br.inatel.chamados.dto;

import br.inatel.chamados.model.Prioridade;

/**
 * Corpo do POST /api/chamados. Local e equipamento são opcionais e vêm como {"id": N},
 * a mesma forma usada antes. O solicitante não vem no corpo: é o usuário logado.
 */
public record AbrirChamadoRequest(
        String titulo,
        String descricao,
        Prioridade prioridade,
        Referencia local,
        Referencia equipamento
) {

    public record Referencia(Long id) {
    }

    public Long localId() {
        return local == null ? null : local.id();
    }

    public Long equipamentoId() {
        return equipamento == null ? null : equipamento.id();
    }
}
