package br.com.brain.segmento;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SegmentoRepository extends JpaRepository<Segmento, Long> {

    @Query("SELECT COUNT(s) > 0 FROM Segmento s WHERE LOWER(TRIM(s.nome)) = LOWER(TRIM(:nome)) AND s.id <> :ignorarId")
    boolean existeComNome(@Param("nome") String nome, @Param("ignorarId") Long ignorarId);

    @Query("SELECT COUNT(s) FROM Serie s WHERE s.segmento.id = :id")
    long contarSeries(@Param("id") Long id);

    @Query("SELECT COUNT(h) FROM Horario h WHERE h.segmento.id = :id")
    long contarHorarios(@Param("id") Long id);
}
