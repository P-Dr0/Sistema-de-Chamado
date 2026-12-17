package br.inatel.chamados.dto;

import br.inatel.chamados.model.Local;

public record LocalResumo(Long id, String nome) {

    public static LocalResumo de(Local local) {
        return local == null ? null : new LocalResumo(local.getId(), local.getNome());
    }
}
