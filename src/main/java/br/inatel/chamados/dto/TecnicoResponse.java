package br.inatel.chamados.dto;

import br.inatel.chamados.model.Usuario;

/** Técnico disponível para atribuição (sem e-mail nem dados de acesso). */
public record TecnicoResponse(Long id, String nome) {

    public static TecnicoResponse de(Usuario usuario) {
        return new TecnicoResponse(usuario.getId(), usuario.getNome());
    }
}
