package br.inatel.chamados.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import br.inatel.chamados.config.OpenApiConfig;
import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.inatel.chamados.model.Equipamento;
import br.inatel.chamados.service.EquipamentoService;

@RestController
@Tag(name = "Locais e equipamentos", description = "Cadastros de apoio aos chamados")
@RequestMapping("/api/equipamentos")
public class EquipamentoController {

    private final EquipamentoService equipamentoService;

    public EquipamentoController(EquipamentoService equipamentoService) {
        this.equipamentoService = equipamentoService;
    }

    @Operation(summary = "Lista os equipamentos")
    @GetMapping
    public List<Equipamento> listar() {
        return equipamentoService.listar();
    }

    @Operation(summary = "Cadastra um equipamento",
            description = "Somente ADMIN. Nome, número de série e um local existente são obrigatórios.")
    @ApiResponse(responseCode = "200", description = "Equipamento cadastrado")
    @ApiResponse(responseCode = "400", description = "Dados inválidos (mensagem em texto)")
    @ApiResponse(responseCode = "401", description = "Sem login")
    @ApiResponse(responseCode = "403", description = "Perfil sem permissão (mensagem em texto)")
    @SecurityRequirement(name = OpenApiConfig.SESSAO)
    @SecurityRequirement(name = OpenApiConfig.CSRF)
    @PostMapping
    public Equipamento criar(@RequestBody Equipamento equipamento) {
        return equipamentoService.criar(equipamento);
    }
}
