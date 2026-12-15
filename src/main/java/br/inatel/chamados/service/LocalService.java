package br.inatel.chamados.service;

import br.inatel.chamados.model.Local;
import br.inatel.chamados.repository.LocalRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LocalService {

    private final LocalRepository localRepository;

    public LocalService(LocalRepository localRepository) {
        this.localRepository = localRepository;
    }

    /** Lista os locais em ordem alfabética, como aparecem no dashboard. */
    public List<Local> listar() {
        return localRepository.findAll(Sort.by("nome"));
    }

    /**
     * Cadastra um local. O nome é obrigatório e não pode repetir o de outro local
     * (sem diferenciar maiúsculas de minúsculas e ignorando espaços nas pontas).
     */
    public Local criar(Local local) {
        if (local == null) {
            throw new IllegalArgumentException("Os dados do local são obrigatórios.");
        }

        String nome = local.getNome() == null ? "" : local.getNome().trim();
        if (nome.isEmpty()) {
            throw new IllegalArgumentException("Nome do local é obrigatório.");
        }
        if (localRepository.existsByNomeIgnoreCase(nome)) {
            throw new IllegalArgumentException("Já existe um local com o nome \"" + nome + "\".");
        }

        local.setId(null);
        local.setNome(nome);
        return localRepository.save(local);
    }
}
