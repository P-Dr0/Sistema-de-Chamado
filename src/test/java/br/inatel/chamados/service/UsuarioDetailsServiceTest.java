package br.inatel.chamados.service;

import br.inatel.chamados.config.UsuarioAutenticado;
import br.inatel.chamados.model.Usuario;
import br.inatel.chamados.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioDetailsServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private UsuarioDetailsService service;

    @Test
    void deveCarregarUsuarioComPerfilComoPapel() {
        Usuario usuario = new Usuario(5L, "Felipe", "felipe@teste.com", "$2a$10$hash", "TECNICO");
        when(usuarioRepository.findByEmail("felipe@teste.com")).thenReturn(usuario);

        UserDetails detalhes = service.loadUserByUsername("  Felipe@Teste.com ");

        assertEquals("felipe@teste.com", detalhes.getUsername());
        assertEquals("$2a$10$hash", detalhes.getPassword());
        assertEquals("ROLE_TECNICO", detalhes.getAuthorities().iterator().next().getAuthority());
        UsuarioAutenticado autenticado = (UsuarioAutenticado) detalhes;
        assertEquals(5L, autenticado.getId());
        assertEquals("Felipe", autenticado.getNome());
        assertEquals("TECNICO", autenticado.getPerfil());
    }

    @Test
    void deveApagarOHashDaSenhaDepoisDoLogin() {
        UsuarioAutenticado autenticado = new UsuarioAutenticado(
                new Usuario(1L, "Ana", "ana@teste.com", "$2a$10$hash", "ADMIN"));

        autenticado.eraseCredentials();

        assertNull(autenticado.getPassword());
    }

    @Test
    void deveFalharQuandoUsuarioNaoExiste() {
        when(usuarioRepository.findByEmail("nao@existe.com")).thenReturn(null);

        assertThrows(UsernameNotFoundException.class, () -> service.loadUserByUsername("nao@existe.com"));
    }

    @Test
    void deveFalharQuandoEmailVazio() {
        assertThrows(UsernameNotFoundException.class, () -> service.loadUserByUsername(" "));
        assertThrows(UsernameNotFoundException.class, () -> service.loadUserByUsername(null));
    }
}
