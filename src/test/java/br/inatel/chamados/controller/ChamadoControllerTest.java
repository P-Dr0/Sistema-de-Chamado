package br.inatel.chamados.controller;

import br.inatel.chamados.model.Chamado;
import br.inatel.chamados.model.Prioridade;
import br.inatel.chamados.model.StatusChamado;
import br.inatel.chamados.service.ChamadoConsultaService;
import br.inatel.chamados.service.ChamadoService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChamadoControllerTest {

    @Mock
    private ChamadoService chamadoService;

    @Mock
    private ChamadoConsultaService consultaService;

    @InjectMocks
    private ChamadoController controller;

    @Test
    void deveRetornar201AoAbrirChamadoValido() {
        Chamado chamado = new Chamado("Ar-condicionado", "Não gela", Prioridade.ALTA);
        when(chamadoService.abrirChamado(chamado)).thenReturn(chamado);

        ResponseEntity<Chamado> resposta = controller.abrir(chamado);

        assertEquals(HttpStatus.CREATED, resposta.getStatusCode());
        assertSame(chamado, resposta.getBody());
    }

    @Test
    void naoDeveAbrirChamadoSemPrioridade() {
        Chamado chamado = new Chamado("Ar-condicionado", "Não gela", null);

        assertThrows(IllegalArgumentException.class, () -> controller.abrir(chamado));
        verify(chamadoService, never()).abrirChamado(any());
    }

    @Test
    void deveListarChamados() {
        List<Chamado> lista = List.of(new Chamado("A", "B", Prioridade.BAIXA));
        when(consultaService.filtrar(null, null, null)).thenReturn(lista);

        assertEquals(1, controller.listar(null, null, null).size());
    }

    @Test
    void deveRepassarOsFiltrosParaAConsulta() {
        List<Chamado> lista = List.of(new Chamado("A", "B", Prioridade.ALTA));
        when(consultaService.filtrar(StatusChamado.ABERTO, Prioridade.ALTA, 3L)).thenReturn(lista);

        assertSame(lista, controller.listar(StatusChamado.ABERTO, Prioridade.ALTA, 3L));
    }

    @Test
    void deveBuscarChamadoPorId() {
        Chamado chamado = new Chamado("A", "B", Prioridade.MEDIA);
        when(consultaService.buscarPorId(1L)).thenReturn(chamado);

        assertSame(chamado, controller.buscarPorId(1L));
    }

    @Test
    void deveRetornar400QuandoVinculoNaoExiste() {
        ResponseEntity<String> resposta =
                controller.tratarVinculoInvalido(new DataIntegrityViolationException("FK violada"));

        assertEquals(HttpStatus.BAD_REQUEST, resposta.getStatusCode());
        assertTrue(resposta.getBody().contains("solicitante"));
    }
}
