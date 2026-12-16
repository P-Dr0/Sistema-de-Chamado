package br.inatel.chamados.dto;

import br.inatel.chamados.model.HistoricoChamado;
import br.inatel.chamados.model.StatusChamado;

import java.time.LocalDateTime;

/**
 * Item do histórico exposto na API. Mostra só o nome e o perfil de quem fez a
 * alteração (sem e-mail) e não repete os dados do chamado.
 */
public record HistoricoResponse(
        Long id,
        StatusChamado statusAnterior,
        StatusChamado statusNovo,
        LocalDateTime data,
        String responsavel,
        String perfilResponsavel) {

    public static HistoricoResponse de(HistoricoChamado historico) {
        var usuario = historico.getUsuario();
        return new HistoricoResponse(
                historico.getId(),
                historico.getStatusAnterior(),
                historico.getStatusNovo(),
                historico.getData(),
                usuario == null ? null : usuario.getNome(),
                usuario == null ? null : usuario.getPerfil());
    }
}
