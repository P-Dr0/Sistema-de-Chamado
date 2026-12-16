package br.inatel.chamados.config;

import br.inatel.chamados.controller.PaginaController;
import br.inatel.chamados.controller.TelasController;
import br.inatel.chamados.controller.UsuarioController;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Disponibiliza o usuário logado ("usuarioLogado") para as páginas Thymeleaf. */
@ControllerAdvice(assignableTypes = {PaginaController.class, TelasController.class, UsuarioController.class})
public class UsuarioLogadoAdvice {

    public record UsuarioLogado(Long id, String nome, String perfil) {

        public boolean isAdmin() {
            return "ADMIN".equals(perfil);
        }

        public boolean isTecnico() {
            return "TECNICO".equals(perfil);
        }

        /** Nome do perfil para as telas ("Administrador", "Técnico", "Solicitante"). */
        public String getPerfilRotulo() {
            return switch (perfil == null ? "" : perfil) {
                case "ADMIN" -> "Administrador";
                case "TECNICO" -> "Técnico";
                case "SOLICITANTE" -> "Solicitante";
                default -> perfil;
            };
        }

        public String getInicial() {
            return nome == null || nome.isBlank() ? "?" : nome.substring(0, 1).toUpperCase();
        }
    }

    @ModelAttribute("usuarioLogado")
    public UsuarioLogado usuarioLogado(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        if (authentication.getPrincipal() instanceof UsuarioAutenticado usuario) {
            return new UsuarioLogado(usuario.getId(), usuario.getNome(), usuario.getPerfil());
        }
        String perfil = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(papel -> papel.startsWith("ROLE_"))
                .map(papel -> papel.substring("ROLE_".length()))
                .findFirst()
                .orElse("");
        return new UsuarioLogado(null, authentication.getName(), perfil);
    }
}
