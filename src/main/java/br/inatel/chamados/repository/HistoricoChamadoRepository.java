package br.inatel.chamados.repository;

import br.inatel.chamados.model.HistoricoChamado;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HistoricoChamadoRepository extends JpaRepository<HistoricoChamado, Long> {

    List<HistoricoChamado> findByChamadoIdOrderByDataAscIdAsc(Long chamadoId);

}