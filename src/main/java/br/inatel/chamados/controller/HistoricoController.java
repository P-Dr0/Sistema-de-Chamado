package br.inatel.chamados.controller;

import br.inatel.chamados.dto.HistoricoResponse;
import br.inatel.chamados.service.ChamadoConsultaService;
import br.inatel.chamados.service.HistoricoChamadoService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Histórico de alterações de um chamado (US05). Consulta pública, como as demais. */
@RestController
public class HistoricoController {

    private final HistoricoChamadoService historicoService;
    private final ChamadoConsultaService consultaService;

    public HistoricoController(HistoricoChamadoService historicoService,
                               ChamadoConsultaService consultaService) {
        this.historicoService = historicoService;
        this.consultaService = consultaService;
    }

    @GetMapping("/api/chamados/{id}/historico")
    public List<HistoricoResponse> listar(@PathVariable Long id) {
        consultaService.buscarPorId(id); // 404 se o chamado não existir
        return historicoService.listarPorChamado(id).stream()
                .map(HistoricoResponse::de)
                .toList();
    }
}
