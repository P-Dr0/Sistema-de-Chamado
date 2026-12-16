package br.inatel.chamados.service;

import br.inatel.chamados.model.Chamado;
import br.inatel.chamados.model.Prioridade;
import br.inatel.chamados.model.StatusChamado;
import br.inatel.chamados.model.Usuario;
import br.inatel.chamados.repository.ChamadoRepository;
import br.inatel.chamados.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AtendimentoServiceTest {

    @Mock
    private ChamadoService chamadoService;

    @Mock
    private ChamadoConsultaService consultaService;

    @Mock
    private ChamadoRepository chamadoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private HistoricoChamadoService historicoService;

    private AtendimentoService service;

    private final Usuario tecnico = new Usuario(10L, "Felipe", "felipe@teste.com", "hash", "TECNICO");
    private final Usuario outroTecnico = new Usuario(11L, "Ana", "ana@teste.com", "hash", "TECNICO");
    private final Usuario admin = new Usuario(1L, "Admin", "admin@teste.com", "hash", "ADMIN");
    private final Usuario solicitante = new Usuario(20L, "Maria", "maria@teste.com", "hash", "SOLICITANTE");

    private Chamado chamado;

    @BeforeEach
    void setUp() {
        service = new AtendimentoService(chamadoService, consultaService, chamadoRepository, usuarioRepository,
                historicoService);
        chamado = new Chamado("Projetor", "Sem imagem", Prioridade.ALTA);
        chamado.setId(5L);
        chamado.setStatus(StatusChamado.ABERTO);
    }

    private void chamadoExiste() {
        when(consultaService.buscarPorId(5L)).thenReturn(chamado);
    }

    private void usuarioExiste(Usuario usuario) {
        when(usuarioRepository.findById(usuario.getId())).thenReturn(Optional.of(usuario));
    }

    // ---------- listar atribuídos ----------

    @Test
    void deveListarChamadosAtribuidosAoTecnico() {
        when(chamadoRepository.findByTecnicoIdOrderByDataAberturaDesc(10L)).thenReturn(List.of(chamado));

        assertEquals(List.of(chamado), service.listarAtribuidos(10L));
    }

    // ---------- atribuir técnico ----------

    @Test
    void deveAtribuirTecnicoDelegandoAsRegrasAoChamadoService() {
        chamadoExiste();
        usuarioExiste(tecnico);
        when(chamadoService.atribuirTecnico(5L, tecnico)).thenReturn(chamado);

        assertSame(chamado, service.atribuirTecnico(5L, 10L));
        verify(chamadoService).atribuirTecnico(5L, tecnico);
    }

    @Test
    void atribuirEmChamadoInexistenteDeveDar404() {
        when(consultaService.buscarPorId(99L)).thenThrow(new NoSuchElementException("Chamado não encontrado com id: 99"));

        assertThrows(NoSuchElementException.class, () -> service.atribuirTecnico(99L, 10L));
    }

    @Test
    void deveExigirTecnicoAoAtribuir() {
        chamadoExiste();

        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> service.atribuirTecnico(5L, null));

        assertEquals("Técnico é obrigatório", erro.getMessage());
    }

    @Test
    void deveRecusarTecnicoInexistente() {
        chamadoExiste();
        when(usuarioRepository.findById(77L)).thenReturn(Optional.empty());

        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> service.atribuirTecnico(5L, 77L));

        assertEquals("Técnico não encontrado com id: 77", erro.getMessage());
    }

    @ParameterizedTest
    @EnumSource(value = StatusChamado.class, names = {"RESOLVIDO", "FECHADO"})
    void naoDeveAtribuirTecnicoAChamadoEncerrado(StatusChamado status) {
        chamado.setStatus(status);
        chamadoExiste();
        usuarioExiste(tecnico);

        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> service.atribuirTecnico(5L, 10L));

        assertEquals("Não é possível atribuir técnico a um chamado " + status, erro.getMessage());
        verify(chamadoService, never()).atribuirTecnico(any(), any());
    }

    // ---------- atualizar status: técnico ----------

    @Test
    void tecnicoAtribuidoPodeAvancarOStatus() {
        chamado.setTecnico(tecnico);
        chamado.setStatus(StatusChamado.EM_ANDAMENTO);
        chamadoExiste();
        usuarioExiste(tecnico);
        when(chamadoService.atualizarStatus(5L, StatusChamado.RESOLVIDO)).thenReturn(chamado);

        assertSame(chamado, service.atualizarStatus(5L, StatusChamado.RESOLVIDO, 10L));
        verify(historicoService).registrarHistorico(
                chamado, StatusChamado.EM_ANDAMENTO, StatusChamado.RESOLVIDO, tecnico);
    }

    @Test
    void deveRegistrarNoHistoricoQuemAlterouOStatus() {
        chamado.setTecnico(tecnico);
        chamadoExiste();
        usuarioExiste(admin);
        when(chamadoService.atualizarStatus(5L, StatusChamado.EM_ANDAMENTO)).thenReturn(chamado);

        service.atualizarStatus(5L, StatusChamado.EM_ANDAMENTO, 1L);

        verify(historicoService).registrarHistorico(
                chamado, StatusChamado.ABERTO, StatusChamado.EM_ANDAMENTO, admin);
    }

    @Test
    void naoDeveRegistrarHistoricoQuandoATransicaoFalha() {
        chamado.setTecnico(tecnico);
        chamadoExiste();
        usuarioExiste(tecnico);
        when(chamadoService.atualizarStatus(5L, StatusChamado.FECHADO))
                .thenThrow(new IllegalArgumentException("Transição de status não permitida: ABERTO → FECHADO"));

        assertThrows(IllegalArgumentException.class,
                () -> service.atualizarStatus(5L, StatusChamado.FECHADO, 10L));
        verify(historicoService, never()).registrarHistorico(any(), any(), any(), any());
    }

    @Test
    void tecnicoAssumeChamadoSemTecnicoAoIniciarOAtendimento() {
        chamadoExiste();
        usuarioExiste(tecnico);

        service.atualizarStatus(5L, StatusChamado.EM_ANDAMENTO, 10L);

        verify(chamadoService).atribuirTecnico(5L, tecnico);
        verify(chamadoService).atualizarStatus(5L, StatusChamado.EM_ANDAMENTO);
    }

    @Test
    void tecnicoNaoPodeAlterarChamadoSemTecnicoSemIniciarOAtendimento() {
        chamadoExiste();
        usuarioExiste(tecnico);

        assertThrows(AcessoNegadoException.class,
                () -> service.atualizarStatus(5L, StatusChamado.RESOLVIDO, 10L));
        verify(chamadoService, never()).atualizarStatus(any(), any());
    }

    @Test
    void tecnicoNaoPodeAlterarChamadoDeOutroTecnico() {
        chamado.setTecnico(outroTecnico);
        chamadoExiste();
        usuarioExiste(tecnico);

        AcessoNegadoException erro = assertThrows(AcessoNegadoException.class,
                () -> service.atualizarStatus(5L, StatusChamado.EM_ANDAMENTO, 10L));

        assertEquals("Este chamado está atribuído a outro técnico.", erro.getMessage());
        verify(chamadoService, never()).atualizarStatus(any(), any());
    }

    // ---------- atualizar status: administrador e outros perfis ----------

    @Test
    void administradorPodeAvancarQualquerChamadoComTecnico() {
        chamado.setTecnico(outroTecnico);
        chamadoExiste();
        usuarioExiste(admin);

        service.atualizarStatus(5L, StatusChamado.EM_ANDAMENTO, 1L);

        verify(chamadoService).atualizarStatus(5L, StatusChamado.EM_ANDAMENTO);
        verify(chamadoService, never()).atribuirTecnico(any(), any());
    }

    @Test
    void administradorNaoIniciaAtendimentoSemTecnico() {
        chamadoExiste();
        usuarioExiste(admin);

        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> service.atualizarStatus(5L, StatusChamado.EM_ANDAMENTO, 1L));

        assertEquals("Atribua um técnico antes de iniciar o atendimento", erro.getMessage());
    }

    @Test
    void solicitanteNaoAlteraStatus() {
        chamadoExiste();
        usuarioExiste(solicitante);

        assertThrows(AcessoNegadoException.class,
                () -> service.atualizarStatus(5L, StatusChamado.EM_ANDAMENTO, 20L));
        verify(historicoService, never()).registrarHistorico(any(), any(), any(), any());
    }

    @Test
    void usuarioLogadoInexistenteNaoAlteraStatus() {
        chamadoExiste();
        when(usuarioRepository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(AcessoNegadoException.class,
                () -> service.atualizarStatus(5L, StatusChamado.EM_ANDAMENTO, 404L));
    }

    @Test
    void alterarStatusDeChamadoInexistenteDeveDar404() {
        when(consultaService.buscarPorId(99L)).thenThrow(new NoSuchElementException("Chamado não encontrado com id: 99"));

        assertThrows(NoSuchElementException.class,
                () -> service.atualizarStatus(99L, StatusChamado.EM_ANDAMENTO, 10L));
    }
}
