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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ContaDemonstracaoTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private ContaDemonstracao conta(boolean habilitada) {
        return new ContaDemonstracao(usuarioRepository, passwordEncoder, habilitada,
                " Visitante@Chamados.com ", "visitante");
    }

    @Test
    void deveCriarVisitanteComPerfilSolicitante() {
        when(usuarioRepository.findByEmail("visitante@chamados.com")).thenReturn(null);
        when(passwordEncoder.encode("visitante")).thenReturn("hash");

        conta(true).run(null);

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        Usuario visitante = captor.getValue();
        assertEquals("visitante@chamados.com", visitante.getEmail());
        assertEquals("SOLICITANTE", visitante.getPerfil());
        assertEquals("hash", visitante.getSenha());
    }

    @Test
    void naoDeveRecriarVisitanteExistente() {
        when(usuarioRepository.findByEmail("visitante@chamados.com")).thenReturn(new Usuario());

        conta(true).run(null);

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void naoDeveCriarNadaQuandoDesabilitada() {
        ContaDemonstracao conta = conta(false);

        conta.run(null);

        assertFalse(conta.isHabilitada());
        verifyNoInteractions(usuarioRepository, passwordEncoder);
    }
}
