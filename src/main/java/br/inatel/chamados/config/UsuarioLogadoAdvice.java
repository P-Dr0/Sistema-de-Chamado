package br.inatel.chamados.config;

import br.inatel.chamados.controller.PaginaController;
import br.inatel.chamados.controller.UsuarioController;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Disponibiliza o usuário logado ("usuarioLogado") para as páginas Thymeleaf. */
@ControllerAdvice(assignableTypes = {PaginaController.class, UsuarioController.class})
public class UsuarioLogadoAdvice {

    public record UsuarioLogado(String nome, String perfil) {

        public boolean isAdmin() {
            return "ADMIN".equals(perfil);
        }
    }

    @ModelAttribute("usuarioLogado")
    public UsuarioLogado usuarioLogado(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        if (authentication.getPrincipal() instanceof UsuarioAutenticado usuario) {
            return new UsuarioLogado(usuario.getNome(), usuario.getPerfil());
        }
        String perfil = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(papel -> papel.startsWith("ROLE_"))
                .map(papel -> papel.substring("ROLE_".length()))
                .findFirst()
                .orElse("");
        return new UsuarioLogado(authentication.getName(), perfil);
    }
}
