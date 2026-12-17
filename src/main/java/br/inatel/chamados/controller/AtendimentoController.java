package br.inatel.chamados.controller;

import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import br.inatel.chamados.config.OpenApiConfig;
import br.inatel.chamados.config.UsuarioAutenticado;
import br.inatel.chamados.dto.AtribuirTecnicoRequest;
import br.inatel.chamados.dto.AtualizarStatusRequest;
import br.inatel.chamados.dto.ChamadoResponse;
import br.inatel.chamados.service.AtendimentoService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Endpoints do atendimento técnico (US03). As permissões por perfil estão no SecurityConfig. */
@RestController
@Tag(name = "Atendimento", description = "Atribuição de técnico e fluxo de status (ABERTO → EM_ANDAMENTO → RESOLVIDO → FECHADO)")
@RequestMapping("/api/chamados")
public class AtendimentoController {

    private final AtendimentoService atendimentoService;

    public AtendimentoController(AtendimentoService atendimentoService) {
        this.atendimentoService = atendimentoService;
    }

    @Operation(summary = "Chamados atribuídos ao técnico logado",
            description = "Somente TECNICO.")
    @ApiResponse(responseCode = "200", description = "Do mais recente ao mais antigo")
    @ApiResponse(responseCode = "401", description = "Sem login")
    @ApiResponse(responseCode = "403", description = "Perfil sem permissão (mensagem em texto)")
    @SecurityRequirement(name = OpenApiConfig.SESSAO)
    @SecurityRequirement(name = OpenApiConfig.CSRF)
    @GetMapping("/atribuidos")
    public List<ChamadoResponse> listarAtribuidos(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ChamadoResponse.de(atendimentoService.listarAtribuidos(usuario.getId()));
    }

    @Operation(summary = "Atribui um técnico ao chamado",
            description = "Somente ADMIN. Não vale para chamados resolvidos ou fechados.")
    @ApiResponse(responseCode = "200", description = "Técnico atribuído")
    @ApiResponse(responseCode = "400", description = "Usuário não é técnico ou chamado encerrado")
    @ApiResponse(responseCode = "401", description = "Sem login")
    @ApiResponse(responseCode = "403", description = "Perfil sem permissão (mensagem em texto)")
    @ApiResponse(responseCode = "404", description = "Chamado não existe")
    @SecurityRequirement(name = OpenApiConfig.SESSAO)
    @SecurityRequirement(name = OpenApiConfig.CSRF)
    @PatchMapping("/{id}/tecnico")
    public ChamadoResponse atribuirTecnico(@PathVariable Long id, @Valid @RequestBody AtribuirTecnicoRequest corpo) {
        return ChamadoResponse.de(atendimentoService.atribuirTecnico(id, corpo.tecnicoId()));
    }

    @Operation(summary = "Avança o status do chamado",
            description = "TECNICO (só os seus; ao iniciar um chamado sem técnico, assume) e ADMIN (para iniciar, o chamado precisa ter técnico). Só a próxima etapa é aceita.")
    @ApiResponse(responseCode = "200", description = "Status alterado e registrado no histórico")
    @ApiResponse(responseCode = "400", description = "Transição inválida")
    @ApiResponse(responseCode = "401", description = "Sem login")
    @ApiResponse(responseCode = "403", description = "Perfil sem permissão (mensagem em texto)")
    @ApiResponse(responseCode = "404", description = "Chamado não existe")
    @SecurityRequirement(name = OpenApiConfig.SESSAO)
    @SecurityRequirement(name = OpenApiConfig.CSRF)
    @PatchMapping("/{id}/status")
    public ChamadoResponse atualizarStatus(@PathVariable Long id,
                                   @Valid @RequestBody AtualizarStatusRequest corpo,
                                   @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ChamadoResponse.de(atendimentoService.atualizarStatus(id, corpo.status(), usuario.getId()));
    }
}
