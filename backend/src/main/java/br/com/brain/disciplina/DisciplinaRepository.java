package br.com.brain.disciplina;

import java.util.List;
import org.springframework.data.jpa.repository.Query;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DisciplinaRepository extends JpaRepository<Disciplina, Long> {

    List<Disciplina> findBySerieIdOrderByNomeAsc(Long serieId);

    /** Todas, com série e grupo carregados (planilha de implantação). */
    @Query("SELECT d FROM Disciplina d JOIN FETCH d.serie LEFT JOIN FETCH d.grupo")
    List<Disciplina> findAllComSerieEGrupo();
}
