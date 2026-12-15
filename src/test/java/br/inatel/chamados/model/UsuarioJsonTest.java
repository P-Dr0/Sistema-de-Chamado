package br.inatel.chamados.model;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UsuarioJsonTest {

    private final JsonMapper mapper = JsonMapper.builder().findAndAddModules().build();

    @Test
    void naoDeveExporSenhaAoSerializarUsuario() {
        Usuario usuario = new Usuario(1L, "Maria", "maria@inatel.br", "$2a$10$hashSecreto", "SOLICITANTE");

        String json = mapper.writeValueAsString(usuario);

        assertFalse(json.contains("senha"));
        assertFalse(json.contains("hashSecreto"));
        assertTrue(json.contains("maria@inatel.br"));
    }

    @Test
    void naoDeveExporSenhaDoSolicitanteNemDoTecnicoNoChamado() {
        Chamado chamado = new Chamado("Projetor não liga", "Sem imagem", Prioridade.ALTA);
        chamado.setSolicitante(new Usuario(1L, "Maria", "maria@inatel.br", "$2a$10$hashSolicitante", "SOLICITANTE"));
        chamado.setTecnico(new Usuario(2L, "João", "joao@inatel.br", "$2a$10$hashTecnico", "TECNICO"));

        String json = mapper.writeValueAsString(chamado);

        assertFalse(json.contains("senha"));
        assertFalse(json.contains("hashSolicitante"));
        assertFalse(json.contains("hashTecnico"));
        assertTrue(json.contains("Projetor não liga"));
    }
}
