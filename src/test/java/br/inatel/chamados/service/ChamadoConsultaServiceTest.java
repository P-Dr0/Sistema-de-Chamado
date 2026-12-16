package br.inatel.chamados.service;

import br.inatel.chamados.model.Chamado;
import br.inatel.chamados.model.Prioridade;
import br.inatel.chamados.model.StatusChamado;
import br.inatel.chamados.repository.ChamadoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChamadoConsultaServiceTest {

    @Mock
    private ChamadoRepository chamadoRepository;

    private ChamadoConsultaService service;

    @BeforeEach
    void setUp() {
        service = new ChamadoConsultaService(chamadoRepository);
    }

    @Test
    void deveRetornarChamadoQuandoIdExiste() {
        Chamado chamado = new Chamado("Rede Wi-Fi instável", "Laboratório 3", Prioridade.ALTA);

        when(chamadoRepository.findById(1L)).thenReturn(Optional.of(chamado));

        Chamado resultado = service.buscarPorId(1L);

        assertEquals("Rede Wi-Fi instável", resultado.getTitulo());
    }

    @Test
    void deveLancarExcecaoQuandoIdNaoExiste() {
        when(chamadoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> service.buscarPorId(99L));
    }

    @Test
    void deveListarTodosOsChamadosDoRepositorio() {
        Chamado primeiro = new Chamado("Impressora", "Atolando papel", Prioridade.BAIXA);
        Chamado segundo = new Chamado("Rede", "Sem internet", Prioridade.ALTA);
        when(chamadoRepository.findAll()).thenReturn(List.of(primeiro, segundo));

        List<Chamado> resultado = service.listarTodos();

        assertEquals(List.of(primeiro, segundo), resultado);
    }

    @Test
    void deveRetornarListaVaziaQuandoNaoHaChamados() {
        when(chamadoRepository.findAll()).thenReturn(List.of());

        assertTrue(service.listarTodos().isEmpty());
    }

    @Test
    void semFiltrosDeveListarTodos() {
        Chamado chamado = new Chamado("Impressora", "Atolando papel", Prioridade.BAIXA);
        when(chamadoRepository.findAll()).thenReturn(List.of(chamado));

        assertEquals(List.of(chamado), service.filtrar(null, null, null));
        verify(chamadoRepository, never()).filtrar(null, null, null);
    }

    @Test
    void comFiltrosDeveUsarAConsultaFiltrada() {
        Chamado chamado = new Chamado("Rede", "Sem internet", Prioridade.ALTA);
        when(chamadoRepository.filtrar(StatusChamado.ABERTO, Prioridade.ALTA, null)).thenReturn(List.of(chamado));

        assertEquals(List.of(chamado), service.filtrar(StatusChamado.ABERTO, Prioridade.ALTA, null));
    }
}
