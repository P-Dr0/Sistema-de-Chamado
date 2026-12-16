package br.inatel.chamados.controller;

import br.inatel.chamados.service.ChamadoConsultaService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;

import java.util.NoSuchElementException;

/**
 * Páginas do sistema. Cada uma é um template Thymeleaf com o layout comum
 * (menu lateral) e um script próprio que busca os dados na API (/api/...).
 * A página inicial continua no PaginaController.
 */
@Controller
public class TelasController {

    private final ChamadoConsultaService consultaService;

    public TelasController(ChamadoConsultaService consultaService) {
        this.consultaService = consultaService;
    }

    @GetMapping("/chamados")
    public String chamados() {
        return "chamados";
    }

    @GetMapping("/chamados/novo")
    public String novoChamado() {
        return "chamado-novo";
    }

    @GetMapping("/chamados/{id}")
    public String chamado(@PathVariable Long id, Model model) {
        try {
            consultaService.buscarPorId(id);
        } catch (NoSuchElementException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage());
        }
        model.addAttribute("chamadoId", id);
        return "chamado-detalhe";
    }

    @GetMapping("/atendimentos")
    public String atendimentos() {
        return "atendimentos";
    }

    @GetMapping("/locais")
    public String locais() {
        return "locais";
    }

    @GetMapping("/equipamentos")
    public String equipamentos() {
        return "equipamentos";
    }
}
