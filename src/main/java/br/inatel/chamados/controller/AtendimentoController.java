package br.inatel.chamados.controller;

import br.inatel.chamados.config.UsuarioAutenticado;
import br.inatel.chamados.dto.AtribuirTecnicoRequest;
import br.inatel.chamados.dto.AtualizarStatusRequest;
import br.inatel.chamados.model.Chamado;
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
@RequestMapping("/api/chamados")
public class AtendimentoController {

    private final AtendimentoService atendimentoService;

    public AtendimentoController(AtendimentoService atendimentoService) {
        this.atendimentoService = atendimentoService;
    }

    @GetMapping("/atribuidos")
    public List<Chamado> listarAtribuidos(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return atendimentoService.listarAtribuidos(usuario.getId());
    }

    @PatchMapping("/{id}/tecnico")
    public Chamado atribuirTecnico(@PathVariable Long id, @RequestBody AtribuirTecnicoRequest corpo) {
        return atendimentoService.atribuirTecnico(id, corpo.tecnicoId());
    }

    @PatchMapping("/{id}/status")
    public Chamado atualizarStatus(@PathVariable Long id,
                                   @RequestBody AtualizarStatusRequest corpo,
                                   @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return atendimentoService.atualizarStatus(id, corpo.status(), usuario.getId());
    }
}
