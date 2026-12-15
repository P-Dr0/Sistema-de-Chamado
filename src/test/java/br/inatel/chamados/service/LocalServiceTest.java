package br.inatel.chamados.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import org.springframework.data.domain.Sort;

import br.inatel.chamados.model.Local;
import br.inatel.chamados.repository.LocalRepository;

@ExtendWith(MockitoExtension.class)
class LocalServiceTest {

    // TESTE COM MOCK
    @Mock
    private LocalRepository localRepository;

    @InjectMocks
    private LocalService localService;

    @Test
    void deveSalvarLocalERetornarComId() {
        Local entrada = new Local("Sala 101");
        Local salvo = new Local("Sala 101");
        salvo.setId(1L);

        when(localRepository.save(entrada)).thenReturn(salvo);

        Local resultado = localService.criar(entrada);

        assertEquals(1L, resultado.getId());
        assertEquals("Sala 101", resultado.getNome());
        verify(localRepository).save(entrada);
    }

    @Test
    void deveRemoverEspacosDasPontasDoNome() {
        Local entrada = new Local("  Sala 101  ");
        when(localRepository.save(entrada)).thenReturn(entrada);

        Local resultado = localService.criar(entrada);

        assertEquals("Sala 101", resultado.getNome());
        verify(localRepository).existsByNomeIgnoreCase("Sala 101");
    }

    @Test
    void deveIgnorarIdEnviadoParaNaoSobrescreverOutroLocal() {
        Local entrada = new Local("Sala 101");
        entrada.setId(7L);
        when(localRepository.save(entrada)).thenReturn(entrada);

        localService.criar(entrada);

        assertNull(entrada.getId());
    }

    @Test
    void deveRecusarLocalNulo() {
        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> localService.criar(null));

        assertEquals("Os dados do local são obrigatórios.", erro.getMessage());
    }

    @Test
    void deveRecusarNomeNulo() {
        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> localService.criar(new Local(null)));

        assertEquals("Nome do local é obrigatório.", erro.getMessage());
        verify(localRepository, never()).save(any());
    }

    @Test
    void deveRecusarNomeEmBranco() {
        assertThrows(IllegalArgumentException.class, () -> localService.criar(new Local("   ")));

        verify(localRepository, never()).save(any());
    }

    @Test
    void deveRecusarNomeJaCadastrado() {
        when(localRepository.existsByNomeIgnoreCase("sala 101")).thenReturn(true);

        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> localService.criar(new Local("sala 101")));

        assertEquals("Já existe um local com o nome \"sala 101\".", erro.getMessage());
        verify(localRepository, never()).save(any());
    }

    @Test
    void deveListarLocaisOrdenadosPorNome() {
        List<Local> locais = List.of(new Local("Laboratório 3"), new Local("Sala 101"));
        when(localRepository.findAll(Sort.by("nome"))).thenReturn(locais);

        assertEquals(locais, localService.listar());
    }
}
