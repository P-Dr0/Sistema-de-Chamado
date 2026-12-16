package br.inatel.chamados.repository;

import br.inatel.chamados.model.Chamado;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ChamadoRepository extends JpaRepository<Chamado, Long> {

    List<Chamado> findByTecnicoIdOrderByDataAberturaDesc(Long tecnicoId);
}