package br.inatel.chamados.dto;

import br.inatel.chamados.model.Chamado;
import br.inatel.chamados.model.Prioridade;
import br.inatel.chamados.model.StatusChamado;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Chamado como a API devolve: vínculos resumidos e sem dados pessoais além do nome.
 * O JSON tem a mesma forma de antes (solicitante.nome, local.nome...), mas sem e-mail e perfil.
 */
public record ChamadoResponse(
        Long id,
        String titulo,
        String descricao,
        Prioridade prioridade,
        StatusChamado status,
        LocalDateTime dataAbertura,
        UsuarioResumo solicitante,
        UsuarioResumo tecnico,
        LocalResumo local,
        EquipamentoResumo equipamento
) {

    public static ChamadoResponse de(Chamado chamado) {
        return new ChamadoResponse(
                chamado.getId(),
                chamado.getTitulo(),
                chamado.getDescricao(),
                chamado.getPrioridade(),
                chamado.getStatus(),
                chamado.getDataAbertura(),
                UsuarioResumo.de(chamado.getSolicitante()),
                UsuarioResumo.de(chamado.getTecnico()),
                LocalResumo.de(chamado.getLocal()),
                EquipamentoResumo.de(chamado.getEquipamento()));
    }

    public static List<ChamadoResponse> de(List<Chamado> chamados) {
        return chamados.stream().map(ChamadoResponse::de).toList();
    }
}
