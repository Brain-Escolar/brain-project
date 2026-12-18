package br.com.brain.aula.dto;

import java.time.DayOfWeek;

/**
 * Campos nulos ficam como estão. Para tirar o professor da aula (o campo nulo
 * não basta, porque significa "não mexer"), mande {@code semProfessor: true}.
 */
public record AtualizacaoAulaDto(
        Long disciplinaId,
        Long turmaId,
        Long professorId,
        Long horarioId,
        DayOfWeek diaSemana,
        Boolean semProfessor) {
}
