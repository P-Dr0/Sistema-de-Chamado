package br.inatel.chamados.dto;

import br.inatel.chamados.model.Usuario;

/** Usuário como aparece nas respostas públicas: só id e nome (sem e-mail nem perfil). */
public record UsuarioResumo(Long id, String nome) {

    public static UsuarioResumo de(Usuario usuario) {
        return usuario == null ? null : new UsuarioResumo(usuario.getId(), usuario.getNome());
    }
}
