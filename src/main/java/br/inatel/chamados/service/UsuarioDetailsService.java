package br.inatel.chamados.service;

import br.inatel.chamados.config.UsuarioAutenticado;
import br.inatel.chamados.model.Usuario;
import br.inatel.chamados.repository.UsuarioRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Locale;

/** Carrega o usuário pelo e-mail para o login do Spring Security. */
@Service
public class UsuarioDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    public UsuarioDetailsService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) {
        if (email == null || email.isBlank()) {
            throw new UsernameNotFoundException("E-mail não informado.");
        }
        Usuario usuario = usuarioRepository.findByEmail(email.trim().toLowerCase(Locale.ROOT));
        if (usuario == null) {
            throw new UsernameNotFoundException("Usuário não encontrado.");
        }
        return new UsuarioAutenticado(usuario);
    }
}
