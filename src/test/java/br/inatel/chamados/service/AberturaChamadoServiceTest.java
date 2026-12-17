package br.inatel.chamados.service;

import br.inatel.chamados.dto.AbrirChamadoRequest;
import br.inatel.chamados.dto.AbrirChamadoRequest.Referencia;
import br.inatel.chamados.model.Chamado;
import br.inatel.chamados.model.Equipamento;
import br.inatel.chamados.model.Local;
import br.inatel.chamados.model.Prioridade;
import br.inatel.chamados.model.Usuario;
import br.inatel.chamados.repository.EquipamentoRepository;
import br.inatel.chamados.repository.LocalRepository;
import br.inatel.chamados.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AberturaChamadoServiceTest {

    @Mock
    private ChamadoService chamadoService;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private LocalRepository localRepository;
    @Mock
    private EquipamentoRepository equipamentoRepository;

    private AberturaChamadoService service;

    @BeforeEach
    void setUp() {
        service = new AberturaChamadoService(chamadoService, usuarioRepository, localRepository, equipamentoRepository);
    }

    private static Local local(long id, String nome) {
        Local local = new Local(nome);
        local.setId(id);
        return local;
    }

    private static Equipamento equipamento(long id, Local local) {
        Equipamento equipamento = new Equipamento();
        equipamento.setId(id);
        equipamento.setNome("Projetor");
        equipamento.setNumeroSerie("EP-1");
        equipamento.setLocal(local);
        return equipamento;
    }

    private static AbrirChamadoRequest pedido(Long localId, Long equipamentoId) {
        return new AbrirChamadoRequest("Projetor", "Sem imagem", Prioridade.ALTA,
                localId == null ? null : new Referencia(localId),
                equipamentoId == null ? null : new Referencia(equipamentoId));
    }

    private Chamado abertoComSucesso(AbrirChamadoRequest pedido, Long solicitanteId) {
        when(chamadoService.abrirChamado(any())).thenAnswer(invocacao -> invocacao.getArgument(0));
        service.abrir(pedido, solicitanteId);
        ArgumentCaptor<Chamado> captor = ArgumentCaptor.forClass(Chamado.class);
        verify(chamadoService).abrirChamado(captor.capture());
        return captor.getValue();
    }

    @Test
    void preencheSolicitanteComUsuarioLogado() {
        Usuario maria = new Usuario(7L, "Maria", "maria@teste.com", "hash", "SOLICITANTE");
        when(usuarioRepository.findById(7L)).thenReturn(Optional.of(maria));

        Chamado chamado = abertoComSucesso(pedido(null, null), 7L);

        assertSame(maria, chamado.getSolicitante());
        assertEquals("Projetor", chamado.getTitulo());
        assertEquals(Prioridade.ALTA, chamado.getPrioridade());
    }

    @Test
    void semUsuarioLogadoNaoTemSolicitante() {
        Chamado chamado = abertoComSucesso(pedido(null, null), null);

        assertNull(chamado.getSolicitante());
        verifyNoInteractions(usuarioRepository);
    }

    @Test
    void vinculaLocalEEquipamentoDoMesmoLocal() {
        Local lab = local(1, "Lab");
        Equipamento projetor = equipamento(5, lab);
        when(localRepository.findById(1L)).thenReturn(Optional.of(lab));
        when(equipamentoRepository.findById(5L)).thenReturn(Optional.of(projetor));

        Chamado chamado = abertoComSucesso(pedido(1L, 5L), null);

        assertSame(lab, chamado.getLocal());
        assertSame(projetor, chamado.getEquipamento());
    }

    @Test
    void equipamentoSemLocalUsaOLocalDoEquipamento() {
        Local lab = local(1, "Lab");
        when(equipamentoRepository.findById(5L)).thenReturn(Optional.of(equipamento(5, lab)));

        assertSame(lab, abertoComSucesso(pedido(null, 5L), null).getLocal());
    }

    @Test
    void recusaLocalInexistente() {
        when(localRepository.findById(9L)).thenReturn(Optional.empty());

        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> service.abrir(pedido(9L, null), null));
        assertEquals("Local não encontrado: 9", erro.getMessage());
        verifyNoInteractions(chamadoService);
    }

    @Test
    void recusaEquipamentoInexistente() {
        when(equipamentoRepository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> service.abrir(pedido(null, 9L), null));
        verifyNoInteractions(chamadoService);
    }

    @Test
    void recusaEquipamentoDeOutroLocal() {
        when(localRepository.findById(1L)).thenReturn(Optional.of(local(1, "Lab")));
        when(equipamentoRepository.findById(5L)).thenReturn(Optional.of(equipamento(5, local(2, "Sala"))));

        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> service.abrir(pedido(1L, 5L), null));
        assertEquals("O equipamento informado não pertence ao local escolhido", erro.getMessage());
    }

    @Test
    void recusaEquipamentoSemLocalQuandoLocalFoiInformado() {
        when(localRepository.findById(1L)).thenReturn(Optional.of(local(1, "Lab")));
        when(equipamentoRepository.findById(5L)).thenReturn(Optional.of(equipamento(5, null)));

        assertThrows(IllegalArgumentException.class, () -> service.abrir(pedido(1L, 5L), null));
    }

    @Test
    void exigePrioridadeEDados() {
        assertThrows(IllegalArgumentException.class, () -> service.abrir(null, null));
        assertThrows(IllegalArgumentException.class, () -> service.abrir(
                new AbrirChamadoRequest("Projetor", "Sem imagem", null, null, null), null));
        verifyNoInteractions(chamadoService);
    }

    @Test
    void recusaTextosMaioresQueAsColunas() {
        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class, () -> service.abrir(
                new AbrirChamadoRequest("Projetor", "x".repeat(1001), Prioridade.ALTA, null, null), null));
        assertEquals("Descrição deve ter no máximo 1000 caracteres", erro.getMessage());
        assertThrows(IllegalArgumentException.class, () -> service.abrir(
                new AbrirChamadoRequest("x".repeat(256), "Sem imagem", Prioridade.ALTA, null, null), null));
        verifyNoInteractions(chamadoService);
    }

    @Test
    void aceitaTextosNoLimite() {
        Chamado chamado = abertoComSucesso(
                new AbrirChamadoRequest("x".repeat(255), "x".repeat(1000), Prioridade.ALTA, null, null), null);

        assertEquals(1000, chamado.getDescricao().length());
    }
}
