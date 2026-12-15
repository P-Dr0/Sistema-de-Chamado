package br.inatel.chamados.controller;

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
@RequestMapping("/locais")
public class LocalController {

    private final LocalService localService;

    public LocalController(LocalService localService) {
        this.localService = localService;
    }

    @GetMapping
    public List<Local> listar() {
        return localService.listar();
    }

    @PostMapping
    public Local criar(@RequestBody Local local) {
        return localService.criar(local);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> tratarRequisicaoInvalida(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(e.getMessage());
    }

    /** Último recurso: dois cadastros simultâneos com o mesmo nome barrados pelo banco. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<String> tratarNomeDuplicado(DataIntegrityViolationException e) {
        return ResponseEntity.badRequest().body("Já existe um local com esse nome.");
    }
}
