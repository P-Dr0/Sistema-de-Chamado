package br.inatel.chamados.controller;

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
    @PostMapping
    public ResponseEntity<ChamadoResponse> abrir(@RequestBody AbrirChamadoRequest pedido,
                                                 @AuthenticationPrincipal UsuarioAutenticado usuario) {
        Long solicitanteId = usuario == null ? null : usuario.getId();
        ChamadoResponse criado = ChamadoResponse.de(aberturaService.abrir(pedido, solicitanteId));
        return ResponseEntity.status(HttpStatus.CREATED).body(criado);
    }

    /**
     * Lista os chamados. Filtros opcionais e combináveis:
     * ?status=ABERTO, ?prioridade=ALTA, ?tecnicoId=3. Sem filtros, lista todos.
     */
    @GetMapping
    public List<ChamadoResponse> listar(@RequestParam(required = false) StatusChamado status,
                                        @RequestParam(required = false) Prioridade prioridade,
                                        @RequestParam(required = false) Long tecnicoId) {
        return ChamadoResponse.de(consultaService.filtrar(status, prioridade, tecnicoId));
    }

    @GetMapping("/{id}")
    public ChamadoResponse buscarPorId(@PathVariable Long id) {
        return ChamadoResponse.de(consultaService.buscarPorId(id));
    }
}
