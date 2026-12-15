package br.inatel.chamados.service;

import br.inatel.chamados.model.Equipamento;
import br.inatel.chamados.model.Local;
import br.inatel.chamados.repository.EquipamentoRepository;
import br.inatel.chamados.repository.LocalRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EquipamentoService {

    private final EquipamentoRepository equipamentoRepository;
    private final LocalRepository localRepository;

    public EquipamentoService(EquipamentoRepository equipamentoRepository,
                              LocalRepository localRepository) {
        this.equipamentoRepository = equipamentoRepository;
        this.localRepository = localRepository;
    }

    public List<Equipamento> listar() {
        return equipamentoRepository.findAll();
    }

    /**
     * Cadastra um equipamento. Nome e número de série são obrigatórios, e o
     * equipamento precisa estar associado a um local já cadastrado.
     */
    public Equipamento criar(Equipamento equipamento) {
        if (equipamento == null) {
            throw new IllegalArgumentException("Os dados do equipamento são obrigatórios.");
        }

        String nome = textoAparado(equipamento.getNome());
        if (nome == null) {
            throw new IllegalArgumentException("Nome do equipamento é obrigatório.");
        }
        String numeroSerie = textoAparado(equipamento.getNumeroSerie());
        if (numeroSerie == null) {
            throw new IllegalArgumentException("Número de série do equipamento é obrigatório.");
        }
        if (equipamento.getLocal() == null || equipamento.getLocal().getId() == null) {
            throw new IllegalArgumentException("Local do equipamento é obrigatório.");
        }

        Long localId = equipamento.getLocal().getId();
        Local local = localRepository.findById(localId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Local não encontrado com id: " + localId));

        equipamento.setId(null);
        equipamento.setNome(nome);
        equipamento.setNumeroSerie(numeroSerie);
        equipamento.setMarca(textoAparado(equipamento.getMarca()));
        equipamento.setLocal(local);
        return equipamentoRepository.save(equipamento);
    }

    private static String textoAparado(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        return texto.trim();
    }
}
