package br.inatel.chamados.dto;

import br.inatel.chamados.model.Prioridade;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Corpo do POST /api/chamados. Local e equipamento são opcionais e vêm como {"id": N},
 * a mesma forma usada antes. O solicitante não vem no corpo: é o usuário logado.
 *
 * <p>As anotações são validadas pelo {@code @Valid} do controller (400 com a mensagem);
 * os limites são os mesmos das colunas na migração V1. O {@code AberturaChamadoService}
 * mantém as mesmas regras para quem o chama sem passar pelo controller.</p>
 */
public record AbrirChamadoRequest(
        @NotBlank(message = "Título é obrigatório")
        @Size(max = 255, message = "Título deve ter no máximo 255 caracteres")
        String titulo,

        @NotBlank(message = "Descrição é obrigatória")
        @Size(max = 1000, message = "Descrição deve ter no máximo 1000 caracteres")
        String descricao,

        @NotNull(message = "Prioridade é obrigatória")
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
