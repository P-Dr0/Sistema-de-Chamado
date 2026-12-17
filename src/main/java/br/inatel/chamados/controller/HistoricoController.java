package br.inatel.chamados.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import br.inatel.chamados.config.OpenApiConfig;
import br.inatel.chamados.dto.HistoricoResponse;
import br.inatel.chamados.service.ChamadoConsultaService;
import br.inatel.chamados.service.HistoricoChamadoService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Histórico de alterações de um chamado (US05). Consulta pública, como as demais. */
@RestController
@Tag(name = "Chamados", description = "Abertura e consulta de chamados")
public class HistoricoController {

    private final HistoricoChamadoService historicoService;
    private final ChamadoConsultaService consultaService;

    public HistoricoController(HistoricoChamadoService historicoService,
                               ChamadoConsultaService consultaService) {
        this.historicoService = historicoService;
        this.consultaService = consultaService;
    }

    @Operation(summary = "Histórico de mudanças de status do chamado",
            description = "Em ordem cronológica, com nome e perfil de quem fez a mudança.")
    @ApiResponse(responseCode = "200", description = "Histórico (pode ser vazio)")
    @ApiResponse(responseCode = "404", description = "Chamado não existe")
    @GetMapping("/api/chamados/{id}/historico")
    public List<HistoricoResponse> listar(@PathVariable Long id) {
        consultaService.buscarPorId(id); // 404 se o chamado não existir
        return historicoService.listarPorChamado(id).stream()
                .map(HistoricoResponse::de)
                .toList();
    }
}
