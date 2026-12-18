package br.com.brain.horario;

import br.com.brain.enums.Turno;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface HorarioRepository extends JpaRepository<Horario, Long> {

    /** Filtros opcionais: nulo não filtra. */
    @Query(value = """
            SELECT h FROM Horario h LEFT JOIN h.segmento s
            WHERE (:segmentoId IS NULL OR s.id = :segmentoId)
            AND (:turno IS NULL OR h.turno = :turno)
            """, countQuery = """
            SELECT COUNT(h) FROM Horario h LEFT JOIN h.segmento s
            WHERE (:segmentoId IS NULL OR s.id = :segmentoId)
            AND (:turno IS NULL OR h.turno = :turno)
            """)
    Page<Horario> buscar(@Param("segmentoId") Long segmentoId, @Param("turno") Turno turno, Pageable paginacao);

    /** A grade de um segmento num turno, na ordem do dia. */
    List<Horario> findBySegmentoIdAndTurnoOrderByHorarioInicioAsc(Long segmentoId, Turno turno);

    @Query("SELECT COUNT(a) FROM Aula a WHERE a.horario.id = :id")
    long contarAulas(@Param("id") Long id);

    @Query("SELECT COUNT(d) FROM DisponibilidadeProfessor d WHERE d.horario.id = :id")
    long contarDisponibilidades(@Param("id") Long id);
}
