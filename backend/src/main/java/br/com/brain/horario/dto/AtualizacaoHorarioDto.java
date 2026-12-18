package br.com.brain.horario.dto;

import br.com.brain.enums.TipoHorario;
import br.com.brain.enums.Turno;
import jakarta.validation.constraints.Pattern;

public record AtualizacaoHorarioDto(String nome,
        @Pattern(regexp = "^([0-1]?[0-9]|2[0-3]):[0-5][0-9]$") String horarioInicio,
        @Pattern(regexp = "^([0-1]?[0-9]|2[0-3]):[0-5][0-9]$") String horarioFim,
        Long segmentoId,
        Turno turno,
        TipoHorario tipo) {
}
