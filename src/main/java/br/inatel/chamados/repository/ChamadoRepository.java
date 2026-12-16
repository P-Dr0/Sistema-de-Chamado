package br.inatel.chamados.repository;

import br.inatel.chamados.model.Chamado;
import java.util.List;

import br.inatel.chamados.model.Prioridade;
import br.inatel.chamados.model.StatusChamado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ChamadoRepository extends JpaRepository<Chamado, Long> {

    List<Chamado> findByTecnicoIdOrderByDataAberturaDesc(Long tecnicoId);

    /**
     * Filtros opcionais: parâmetro nulo não filtra. O left join mantém os chamados
     * sem técnico quando o filtro de técnico não é usado.
     */
    @Query("""
            select c from Chamado c left join c.tecnico t
            where (:status is null or c.status = :status)
              and (:prioridade is null or c.prioridade = :prioridade)
              and (:tecnicoId is null or t.id = :tecnicoId)
            order by c.id
            """)
    List<Chamado> filtrar(@Param("status") StatusChamado status,
                          @Param("prioridade") Prioridade prioridade,
                          @Param("tecnicoId") Long tecnicoId);
}