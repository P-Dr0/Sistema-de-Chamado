package br.inatel.chamados.controller;

import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import br.inatel.chamados.config.OpenApiConfig;
import br.inatel.chamados.config.UsuarioAutenticado;
import br.inatel.chamados.dto.AbrirChamadoRequest;
import br.inatel.chamados.dto.ChamadoResponse;
import br.inatel.chamados.model.Prioridade;
import br.inatel.chamados.model.StatusChamado;
import br.inatel.chamados.service.AberturaChamadoService;
import br.inatel.chamados.service.ChamadoConsultaService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Abertura e consulta de chamados. As respostas usam ChamadoResponse (sem e-mail do solicitante). */
@RestController
@Tag(name = "Chamados", description = "Abertura e consulta de chamados")
@RequestMapping("/api/chamados")
public class ChamadoController {

    private final AberturaChamadoService aberturaService;
    private final ChamadoConsultaService consultaService;

    public ChamadoController(AberturaChamadoService aberturaService,
                             ChamadoConsultaService consultaService) {
        this.aberturaService = aberturaService;
        this.consultaService = consultaService;
    }

    /** Abre um chamado em nome do usuário logado e devolve o chamado completo (201). */
    @Operation(summary = "Abre um chamado em nome do usuário logado",
            description = "Local e equipamento são opcionais ({\"id\": N}). Equipamento sem local leva o chamado ao local do equipamento.")
    @ApiResponse(responseCode = "201", description = "Chamado aberto, com os vínculos completos")
    @ApiResponse(responseCode = "400", description = "Dados inválidos (mensagem em texto)")
    @ApiResponse(responseCode = "401", description = "Sem login")
    @SecurityRequirement(name = OpenApiConfig.SESSAO)
    @SecurityRequirement(name = OpenApiConfig.CSRF)
    @PostMapping
    public ResponseEntity<ChamadoResponse> abrir(@Valid @RequestBody AbrirChamadoRequest pedido,
                                                 @AuthenticationPrincipal UsuarioAutenticado usuario) {
        Long solicitanteId = usuario == null ? null : usuario.getId();
        ChamadoResponse criado = ChamadoResponse.de(aberturaService.abrir(pedido, solicitanteId));
        return ResponseEntity.status(HttpStatus.CREATED).body(criado);
    }

    /**
     * Lista os chamados. Filtros opcionais e combináveis:
     * ?status=ABERTO, ?prioridade=ALTA, ?tecnicoId=3. Sem filtros, lista todos.
     */
    @Operation(summary = "Lista os chamados",
            description = "Filtros opcionais e combináveis: status, prioridade e tecnicoId.")
    @ApiResponse(responseCode = "200", description = "Lista, em ordem de número")
    @ApiResponse(responseCode = "400", description = "Valor de filtro inválido")
    @GetMapping
    public List<ChamadoResponse> listar(@RequestParam(required = false) StatusChamado status,
                                        @RequestParam(required = false) Prioridade prioridade,
                                        @RequestParam(required = false) Long tecnicoId) {
        return ChamadoResponse.de(consultaService.filtrar(status, prioridade, tecnicoId));
    }

    @Operation(summary = "Consulta um chamado")
    @ApiResponse(responseCode = "200", description = "Chamado encontrado")
    @ApiResponse(responseCode = "404", description = "Chamado não existe")
    @GetMapping("/{id}")
    public ChamadoResponse buscarPorId(@PathVariable Long id) {
        return ChamadoResponse.de(consultaService.buscarPorId(id));
    }
}
