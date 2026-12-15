package br.inatel.chamados.controller;

import br.inatel.chamados.config.ContaDemonstracao;
import br.inatel.chamados.model.Usuario;
import br.inatel.chamados.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final ContaDemonstracao contaDemonstracao;

    public UsuarioController(UsuarioService usuarioService, ContaDemonstracao contaDemonstracao) {
        this.usuarioService = usuarioService;
        this.contaDemonstracao = contaDemonstracao;
    }

    @GetMapping
    public ModelAndView listar() {
        return new ModelAndView("usuarios")
                .addObject("usuarios", usuarioService.listarTodos());
    }

    @GetMapping("/novo")
    public String novoUsuario(Model model) {
        model.addAttribute("usuario", new Usuario());
        model.addAttribute("perfis", java.util.List.of("SOLICITANTE", "TECNICO", "ADMIN"));
        return "usuario-form";
    }

    @PostMapping
    public String cadastrar(@Valid @ModelAttribute("usuario") Usuario usuario,
                            BindingResult resultado, Model model) {
        if (resultado.hasErrors()) {
            model.addAttribute("perfis", java.util.List.of("SOLICITANTE", "TECNICO", "ADMIN"));
            return "usuario-form";
        }

        try {
            usuarioService.cadastrar(usuario);
            return "redirect:/usuarios";
        } catch (IllegalArgumentException exception) {
            model.addAttribute("erro", exception.getMessage());
            model.addAttribute("perfis", java.util.List.of("SOLICITANTE", "TECNICO", "ADMIN"));
            return "usuario-form";
        }
    }

    /**
     * Tela de login. O POST de /usuarios/login e o de /usuarios/logout são
     * tratados pelo Spring Security (ver SecurityConfig).
     */
    @GetMapping("/login")
    public String telaLogin(@RequestParam(value = "cadastro", required = false) String cadastro,
                            @RequestParam(value = "erro", required = false) String erro,
                            @RequestParam(value = "saiu", required = false) String saiu,
                            Model model) {
        if ("sucesso".equals(cadastro)) {
            model.addAttribute("mensagem", "Cadastro realizado! Faça login para continuar.");
        }
        if (saiu != null) {
            model.addAttribute("mensagem", "Você saiu do sistema.");
        }
        if (erro != null) {
            model.addAttribute("erro", "E-mail ou senha inválidos.");
        }
        if (contaDemonstracao.isHabilitada()) {
            model.addAttribute("demo", contaDemonstracao);
        }
        return "login";
    }
}
