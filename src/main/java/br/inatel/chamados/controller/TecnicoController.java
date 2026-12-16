package br.inatel.chamados.controller;

import br.inatel.chamados.dto.TecnicoResponse;
import br.inatel.chamados.service.UsuarioService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Técnicos disponíveis para atribuição (somente ADMIN; só id e nome). */
@RestController
public class TecnicoController {

    private final UsuarioService usuarioService;

    public TecnicoController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping("/api/tecnicos")
    public List<TecnicoResponse> listar() {
        return usuarioService.listarTecnicos().stream().map(TecnicoResponse::de).toList();
    }
}
