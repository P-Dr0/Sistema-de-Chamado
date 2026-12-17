package br.inatel.chamados.controller;

import br.inatel.chamados.config.UsuarioAutenticado;
import br.inatel.chamados.dto.AbrirChamadoRequest;
import br.inatel.chamados.dto.ChamadoResponse;
import br.inatel.chamados.model.Chamado;
import br.inatel.chamados.model.Prioridade;
import br.inatel.chamados.model.StatusChamado;
import br.inatel.chamados.model.Usuario;
import br.inatel.chamados.service.AberturaChamadoService;
import br.inatel.chamados.service.ChamadoConsultaService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChamadoControllerTest {

    @Mock
    private AberturaChamadoService aberturaService;

    @Mock
    private ChamadoConsultaService consultaService;

    @InjectMocks
    private ChamadoController controller;

    private Chamado chamado(Long id) {
        Chamado chamado = new Chamado("Projetor", "Sem imagem", Prioridade.ALTA);
        chamado.setId(id);
        chamado.setStatus(StatusChamado.ABERTO);
        return chamado;
    }

    @Test
    void deveRetornar201EAbrirEmNomeDoUsuarioLogado() {
        AbrirChamadoRequest pedido = new AbrirChamadoRequest("Projetor", "Sem imagem", Prioridade.ALTA, null, null);
        Usuario maria = new Usuario(7L, "Maria", "maria@teste.com", "hash", "SOLICITANTE");
        when(aberturaService.abrir(pedido, 7L)).thenReturn(chamado(1L));

        ResponseEntity<ChamadoResponse> resposta = controller.abrir(pedido, new UsuarioAutenticado(maria));

        assertEquals(HttpStatus.CREATED, resposta.getStatusCode());
        assertEquals(1L, resposta.getBody().id());
    }

    @Test
    void semUsuarioAutenticadoAbreSemSolicitante() {
        AbrirChamadoRequest pedido = new AbrirChamadoRequest("Projetor", "Sem imagem", Prioridade.ALTA, null, null);
        when(aberturaService.abrir(pedido, null)).thenReturn(chamado(1L));

        assertEquals(HttpStatus.CREATED, controller.abrir(pedido, null).getStatusCode());
    }

    @Test
    void deveRepassarOsFiltrosEConverterParaResposta() {
        when(consultaService.filtrar(StatusChamado.ABERTO, Prioridade.ALTA, 3L)).thenReturn(List.of(chamado(1L)));

        List<ChamadoResponse> lista = controller.listar(StatusChamado.ABERTO, Prioridade.ALTA, 3L);

        assertEquals(1, lista.size());
        assertEquals("Projetor", lista.get(0).titulo());
    }

    @Test
    void deveBuscarChamadoPorId() {
        when(consultaService.buscarPorId(1L)).thenReturn(chamado(1L));

        assertEquals(StatusChamado.ABERTO, controller.buscarPorId(1L).status());
    }
}
