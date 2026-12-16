package br.inatel.chamados.service;

import br.inatel.chamados.model.Chamado;
import br.inatel.chamados.model.Prioridade;
import br.inatel.chamados.model.StatusChamado;
import br.inatel.chamados.repository.ChamadoRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;

@Service
public class ChamadoConsultaService {

    private final ChamadoRepository chamadoRepository;

    public ChamadoConsultaService(ChamadoRepository chamadoRepository) {
        this.chamadoRepository = chamadoRepository;
    }

    public List<Chamado> listarTodos() {
        return chamadoRepository.findAll();
    }

    /** Lista os chamados aplicando os filtros informados (os nulos são ignorados). */
    public List<Chamado> filtrar(StatusChamado status, Prioridade prioridade, Long tecnicoId) {
        if (status == null && prioridade == null && tecnicoId == null) {
            return listarTodos();
        }
        return chamadoRepository.filtrar(status, prioridade, tecnicoId);
    }

    public Chamado buscarPorId(Long id) {
        return chamadoRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException(
                        "Chamado não encontrado com id: " + id));
    }
}
