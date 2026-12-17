package br.inatel.chamados.service;

import br.inatel.chamados.dto.AbrirChamadoRequest;
import br.inatel.chamados.model.Chamado;
import br.inatel.chamados.model.Equipamento;
import br.inatel.chamados.model.Local;
import br.inatel.chamados.repository.EquipamentoRepository;
import br.inatel.chamados.repository.LocalRepository;
import br.inatel.chamados.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Monta o chamado a partir do pedido e delega a abertura ao ChamadoService.
 *
 * <ul>
 *   <li>O solicitante é o usuário logado (não vem do corpo da requisição).</li>
 *   <li>Local e equipamento precisam existir (400 com mensagem clara, em vez do erro de chave estrangeira).</li>
 *   <li>Equipamento informado sem local: o chamado fica no local do equipamento.</li>
 *   <li>Equipamento e local informados: o equipamento precisa ser daquele local.</li>
 * </ul>
 */
@Service
public class AberturaChamadoService {

    /** Mesmos limites das colunas na migração V1. */
    static final int TAMANHO_MAXIMO_TITULO = 255;
    static final int TAMANHO_MAXIMO_DESCRICAO = 1000;

    private final ChamadoService chamadoService;
    private final UsuarioRepository usuarioRepository;
    private final LocalRepository localRepository;
    private final EquipamentoRepository equipamentoRepository;

    public AberturaChamadoService(ChamadoService chamadoService,
                                  UsuarioRepository usuarioRepository,
                                  LocalRepository localRepository,
                                  EquipamentoRepository equipamentoRepository) {
        this.chamadoService = chamadoService;
        this.usuarioRepository = usuarioRepository;
        this.localRepository = localRepository;
        this.equipamentoRepository = equipamentoRepository;
    }

    @Transactional
    public Chamado abrir(AbrirChamadoRequest pedido, Long solicitanteId) {
        if (pedido == null) {
            throw new IllegalArgumentException("Dados do chamado são obrigatórios");
        }
        if (pedido.prioridade() == null) {
            throw new IllegalArgumentException("Prioridade é obrigatória");
        }
        validarTamanho(pedido.titulo(), TAMANHO_MAXIMO_TITULO, "Título");
        validarTamanho(pedido.descricao(), TAMANHO_MAXIMO_DESCRICAO, "Descrição");

        Chamado chamado = new Chamado(pedido.titulo(), pedido.descricao(), pedido.prioridade());

        if (solicitanteId != null) {
            chamado.setSolicitante(usuarioRepository.findById(solicitanteId).orElse(null));
        }

        Local local = null;
        if (pedido.localId() != null) {
            local = localRepository.findById(pedido.localId())
                    .orElseThrow(() -> new IllegalArgumentException("Local não encontrado: " + pedido.localId()));
        }

        if (pedido.equipamentoId() != null) {
            Equipamento equipamento = equipamentoRepository.findById(pedido.equipamentoId())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Equipamento não encontrado: " + pedido.equipamentoId()));
            if (local == null) {
                local = equipamento.getLocal();
            } else if (equipamento.getLocal() == null || !local.getId().equals(equipamento.getLocal().getId())) {
                throw new IllegalArgumentException("O equipamento informado não pertence ao local escolhido");
            }
            chamado.setEquipamento(equipamento);
        }
        chamado.setLocal(local);

        return chamadoService.abrirChamado(chamado);
    }

    private static void validarTamanho(String texto, int maximo, String campo) {
        if (texto != null && texto.trim().length() > maximo) {
            throw new IllegalArgumentException(campo + " deve ter no máximo " + maximo + " caracteres");
        }
    }
}
