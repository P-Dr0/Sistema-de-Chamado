package br.inatel.chamados.service;

import br.inatel.chamados.model.Chamado;
import br.inatel.chamados.model.StatusChamado;
import br.inatel.chamados.model.Usuario;
import br.inatel.chamados.repository.ChamadoRepository;
import br.inatel.chamados.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Atendimento técnico (US03): decide quem pode agir sobre cada chamado e
 * delega as regras de estado (perfil do técnico e fluxo de status) ao ChamadoService.
 *
 * <ul>
 *   <li>O técnico só altera chamados atribuídos a ele. Ao iniciar o atendimento de
 *       um chamado sem técnico, ele assume o chamado.</li>
 *   <li>O administrador altera qualquer chamado, mas só inicia o atendimento se
 *       houver técnico atribuído.</li>
 *   <li>Chamados resolvidos ou fechados não podem receber outro técnico.</li>
 *   <li>Toda mudança de status é registrada no histórico com o usuário responsável.</li>
 * </ul>
 */
@Service
public class AtendimentoService {

    private static final String PERFIL_TECNICO = "TECNICO";
    private static final String PERFIL_ADMIN = "ADMIN";

    private final ChamadoService chamadoService;
    private final ChamadoConsultaService consultaService;
    private final ChamadoRepository chamadoRepository;
    private final UsuarioRepository usuarioRepository;
    private final HistoricoChamadoService historicoService;

    public AtendimentoService(ChamadoService chamadoService,
                              ChamadoConsultaService consultaService,
                              ChamadoRepository chamadoRepository,
                              UsuarioRepository usuarioRepository,
                              HistoricoChamadoService historicoService) {
        this.chamadoService = chamadoService;
        this.consultaService = consultaService;
        this.chamadoRepository = chamadoRepository;
        this.usuarioRepository = usuarioRepository;
        this.historicoService = historicoService;
    }

    /** Chamados atribuídos ao técnico, dos mais recentes para os mais antigos. */
    public List<Chamado> listarAtribuidos(Long tecnicoId) {
        return chamadoRepository.findByTecnicoIdOrderByDataAberturaDesc(tecnicoId);
    }

    @Transactional
    public Chamado atribuirTecnico(Long chamadoId, Long tecnicoId) {
        Chamado chamado = consultaService.buscarPorId(chamadoId);
        if (tecnicoId == null) {
            throw new IllegalArgumentException("Técnico é obrigatório");
        }
        Usuario tecnico = usuarioRepository.findById(tecnicoId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Técnico não encontrado com id: " + tecnicoId));
        if (chamado.getStatus() == StatusChamado.RESOLVIDO || chamado.getStatus() == StatusChamado.FECHADO) {
            throw new IllegalArgumentException(
                    "Não é possível atribuir técnico a um chamado " + chamado.getStatus());
        }
        return chamadoService.atribuirTecnico(chamadoId, tecnico);
    }

    @Transactional
    public Chamado atualizarStatus(Long chamadoId, StatusChamado novoStatus, Long responsavelId) {
        Chamado chamado = consultaService.buscarPorId(chamadoId);
        StatusChamado statusAnterior = chamado.getStatus();
        Usuario responsavel = usuarioRepository.findById(responsavelId)
                .orElseThrow(() -> new AcessoNegadoException("Usuário logado não encontrado."));

        if (PERFIL_TECNICO.equals(responsavel.getPerfil())) {
            validarTecnicoResponsavel(chamado, novoStatus, responsavel);
        } else if (PERFIL_ADMIN.equals(responsavel.getPerfil())) {
            if (novoStatus == StatusChamado.EM_ANDAMENTO && chamado.getTecnico() == null) {
                throw new IllegalArgumentException("Atribua um técnico antes de iniciar o atendimento");
            }
        } else {
            throw new AcessoNegadoException("Seu perfil não pode alterar o status de chamados.");
        }

        Chamado atualizado = chamadoService.atualizarStatus(chamadoId, novoStatus);
        historicoService.registrarHistorico(atualizado, statusAnterior, novoStatus, responsavel);
        return atualizado;
    }

    private void validarTecnicoResponsavel(Chamado chamado, StatusChamado novoStatus, Usuario tecnico) {
        Usuario atribuido = chamado.getTecnico();
        if (atribuido == null) {
            if (novoStatus != StatusChamado.EM_ANDAMENTO) {
                throw new AcessoNegadoException("Inicie o atendimento para assumir este chamado.");
            }
            // O técnico assume o chamado ao iniciar o atendimento. Se a transição
            // for inválida, a transação desfaz a atribuição.
            chamadoService.atribuirTecnico(chamado.getId(), tecnico);
            return;
        }
        if (!atribuido.getId().equals(tecnico.getId())) {
            throw new AcessoNegadoException("Este chamado está atribuído a outro técnico.");
        }
    }
}
