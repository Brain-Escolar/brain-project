package br.com.brain.aula.dto;

import java.util.List;

/**
 * A grade semanal de uma turma: os horários do segmento da série dela no turno
 * dela (as linhas) e as aulas já marcadas. {@code segmentoId} nulo quer dizer
 * que a série ainda não tem segmento, e então não há linhas. Aula cujo horário
 * não está nas linhas (horário antigo, sem segmento) vem mesmo assim, para a
 * tela mostrá-la à parte.
 */
public record GradeHorariaTurmaDto(
        Long turmaId,
        String turma,
        int anoLetivo,
        Long serieId,
        String serie,
        String unidade,
        String turno,
        Long segmentoId,
        String segmento,
        List<HorarioDaGrade> horarios,
        List<AulaDaGrade> aulas,
        List<DisciplinaDaSerie> disciplinas) {

    /** As disciplinas que a turma pode ter: as da série dela. */
    public record DisciplinaDaSerie(Long id, String nome) {
    }

    public record HorarioDaGrade(Long id, String nome, String horarioInicio, String horarioFim, String tipo) {
    }

    public record AulaDaGrade(Long id, String diaSemana, Long horarioId, String horario, String horarioInicio,
            String horarioFim, Long disciplinaId, String disciplina, Long professorId, String professor) {
    }
}
