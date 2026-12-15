package br.inatel.chamados.config;

import br.inatel.chamados.model.Usuario;
import br.inatel.chamados.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdministradorInicializadorTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private AdministradorInicializador criar(String senha) {
        return new AdministradorInicializador(
                usuarioRepository, passwordEncoder, " Admin@Chamados.com ", senha, "Administrador");
    }

    @Test
    void deveUsarSenhaConfiguradaQuandoInformada() {
        when(usuarioRepository.findByEmail("admin@chamados.com")).thenReturn(null);
        when(passwordEncoder.encode("SenhaForte#2026")).thenReturn("hash");

        criar("SenhaForte#2026").run(null);

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        Usuario salvo = captor.getValue();
        assertEquals("admin@chamados.com", salvo.getEmail());
        assertEquals("hash", salvo.getSenha());
        assertEquals("ADMIN", salvo.getPerfil());
    }

    @Test
    void deveGerarSenhaAleatoriaQuandoNaoConfigurada() {
        when(usuarioRepository.findByEmail("admin@chamados.com")).thenReturn(null);
        when(passwordEncoder.encode(anyString())).thenReturn("hash");

        criar("").run(null);

        ArgumentCaptor<String> senhaCaptor = ArgumentCaptor.forClass(String.class);
        verify(passwordEncoder).encode(senhaCaptor.capture());
        String senhaGerada = senhaCaptor.getValue();
        assertTrue(senhaGerada.length() >= 20);
        assertNotEquals("Admin@123", senhaGerada);
        verify(usuarioRepository).save(any(Usuario.class));
    }

    @Test
    void naoDeveCriarAdministradorQuandoJaExiste() {
        when(usuarioRepository.findByEmail("admin@chamados.com")).thenReturn(new Usuario());

        criar("SenhaForte#2026").run(null);

        verify(usuarioRepository, never()).save(any(Usuario.class));
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    void senhasGeradasDevemSerDiferentes() {
        assertNotEquals(
                AdministradorInicializador.gerarSenhaAleatoria(),
                AdministradorInicializador.gerarSenhaAleatoria());
    }
}
