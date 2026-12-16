package br.inatel.chamados.controller;

import br.inatel.chamados.model.Chamado;
import br.inatel.chamados.model.Prioridade;
import br.inatel.chamados.model.StatusChamado;
import br.inatel.chamados.service.ChamadoConsultaService;
import br.inatel.chamados.service.ChamadoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;

@RestController
@RequestMapping("/api/chamados")
public class ChamadoController {

    private final ChamadoService chamadoService;
    private final ChamadoConsultaService consultaService;

    public ChamadoController(ChamadoService chamadoService,
                             ChamadoConsultaService consultaService) {
        this.chamadoService = chamadoService;
        this.consultaService = consultaService;
    }

    @PostMapping
    public ResponseEntity<Chamado> abrir(@RequestBody Chamado chamado) {
        if (chamado.getPrioridade() == null) {
            throw new IllegalArgumentException("Prioridade é obrigatória");
        }
        Chamado criado = chamadoService.abrirChamado(chamado);
        return ResponseEntity.status(HttpStatus.CREATED).body(criado);
    }

    /**
     * Lista os chamados. Filtros opcionais e combináveis:
     * ?status=ABERTO, ?prioridade=ALTA, ?tecnicoId=3. Sem filtros, lista todos.
     */
    @GetMapping
    public List<Chamado> listar(@RequestParam(required = false) StatusChamado status,
                                @RequestParam(required = false) Prioridade prioridade,
                                @RequestParam(required = false) Long tecnicoId) {
        return consultaService.filtrar(status, prioridade, tecnicoId);
    }

    @GetMapping("/{id}")
    public Chamado buscarPorId(@PathVariable Long id) {
        return consultaService.buscarPorId(id);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<String> tratarVinculoInvalido(DataIntegrityViolationException e) {
        return ResponseEntity.badRequest()
                .body("Dados inválidos: verifique se o solicitante, o local e o equipamento informados existem");
    }
}
