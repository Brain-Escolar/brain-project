package br.com.brain.gradeCurricular.dto;

import java.util.List;

public record DetalheGradeCurricularDto(
        Long id,
        String nome,
        String versao,
        Boolean ativo,
        List<DisciplinaDto> disciplinas) {

    public record DisciplinaDto(
            Long id,
            String nome,
            int cargaHorariaSemanal,
            Boolean obrigatoria) {
    }
}
