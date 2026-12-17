package br.inatel.chamados.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import br.inatel.chamados.config.OpenApiConfig;
import br.inatel.chamados.dto.UsuarioResumo;
import br.inatel.chamados.service.UsuarioService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Técnicos disponíveis para atribuição (somente ADMIN; só id e nome). */
@RestController
@Tag(name = "Atendimento", description = "Atribuição de técnico e fluxo de status (ABERTO → EM_ANDAMENTO → RESOLVIDO → FECHADO)")
public class TecnicoController {

    private final UsuarioService usuarioService;

    public TecnicoController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @Operation(summary = "Técnicos disponíveis para atribuição",
            description = "Somente ADMIN. Só id e nome.")
    @ApiResponse(responseCode = "200", description = "Em ordem alfabética")
    @ApiResponse(responseCode = "401", description = "Sem login")
    @ApiResponse(responseCode = "403", description = "Perfil sem permissão (mensagem em texto)")
    @SecurityRequirement(name = OpenApiConfig.SESSAO)
    @SecurityRequirement(name = OpenApiConfig.CSRF)
    @GetMapping("/api/tecnicos")
    public List<UsuarioResumo> listar() {
        return usuarioService.listarTecnicos().stream().map(UsuarioResumo::de).toList();
    }
}
