package br.com.brain.disciplinaGrade;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DisciplinaGradeRepository extends JpaRepository<DisciplinaGrade, DisciplinaGradeId> {

    @Query("""
            select dg from DisciplinaGrade dg
            join fetch dg.disciplina
            where dg.gradeCurricular.id = :gradeCurricularId
            order by dg.disciplina.nome
            """)
    List<DisciplinaGrade> findDetalhesByGradeCurricularId(
            @Param("gradeCurricularId") Long gradeCurricularId);
}
