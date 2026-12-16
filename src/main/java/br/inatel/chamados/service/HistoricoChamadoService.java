package br.inatel.chamados.service;

import br.inatel.chamados.model.Chamado;
import br.inatel.chamados.model.HistoricoChamado;
import br.inatel.chamados.model.StatusChamado;
import br.inatel.chamados.repository.HistoricoChamadoRepository;
import org.springframework.stereotype.Service;

import br.inatel.chamados.model.Usuario;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class HistoricoChamadoService {

    private final HistoricoChamadoRepository historicoChamadoRepository;

    public HistoricoChamadoService(HistoricoChamadoRepository historicoChamadoRepository) {
        this.historicoChamadoRepository = historicoChamadoRepository;
    }

    public HistoricoChamado registrarHistorico(Chamado chamado,
                                               StatusChamado statusAnterior,
                                               StatusChamado statusNovo) {

        HistoricoChamado historico = new HistoricoChamado(
                chamado,
                statusAnterior,
                statusNovo,
                LocalDateTime.now()
        );

        return historicoChamadoRepository.save(historico);
    }

    /** Registra a mudança de status junto com o usuário que a fez. */
    public HistoricoChamado registrarHistorico(Chamado chamado,
                                               StatusChamado statusAnterior,
                                               StatusChamado statusNovo,
                                               Usuario responsavel) {
        HistoricoChamado historico = new HistoricoChamado(
                chamado,
                statusAnterior,
                statusNovo,
                LocalDateTime.now(),
                responsavel
        );
        return historicoChamadoRepository.save(historico);
    }

    /** Alterações do chamado em ordem cronológica. */
    public List<HistoricoChamado> listarPorChamado(Long chamadoId) {
        return historicoChamadoRepository.findByChamadoIdOrderByDataAscIdAsc(chamadoId);
    }
}