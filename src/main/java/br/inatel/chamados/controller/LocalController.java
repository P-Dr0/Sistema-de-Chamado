package br.inatel.chamados.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import br.inatel.chamados.config.OpenApiConfig;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.inatel.chamados.model.Local;
import br.inatel.chamados.service.LocalService;

@RestController
@Tag(name = "Locais e equipamentos", description = "Cadastros de apoio aos chamados")
@RequestMapping("/api/locais")
public class LocalController {

    private final LocalService localService;

    public LocalController(LocalService localService) {
        this.localService = localService;
    }

    @Operation(summary = "Lista os locais em ordem alfabética")
    @GetMapping
    public List<Local> listar() {
        return localService.listar();
    }

    @Operation(summary = "Cadastra um local",
            description = "Somente ADMIN. Nome obrigatório e único, sem diferenciar maiúsculas.")
    @ApiResponse(responseCode = "200", description = "Local cadastrado")
    @ApiResponse(responseCode = "400", description = "Nome vazio ou já existente")
    @ApiResponse(responseCode = "401", description = "Sem login")
    @ApiResponse(responseCode = "403", description = "Perfil sem permissão (mensagem em texto)")
    @SecurityRequirement(name = OpenApiConfig.SESSAO)
    @SecurityRequirement(name = OpenApiConfig.CSRF)
    @PostMapping
    public Local criar(@RequestBody Local local) {
        return localService.criar(local);
    }

    /** Último recurso: dois cadastros simultâneos com o mesmo nome barrados pelo banco. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<String> tratarNomeDuplicado(DataIntegrityViolationException e) {
        return ResponseEntity.badRequest().body("Já existe um local com esse nome.");
    }
}
