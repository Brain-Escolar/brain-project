package br.com.brain.horario.dto;

import br.com.brain.enums.TipoHorario;
import br.com.brain.enums.Turno;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** {@code tipo} em branco vale AULA. */
public record CadastroHorarioDto(
        @NotBlank String nome,
        @NotNull @Pattern(regexp = "^([0-1]?[0-9]|2[0-3]):[0-5][0-9]$") String horarioInicio,
        @NotNull @Pattern(regexp = "^([0-1]?[0-9]|2[0-3]):[0-5][0-9]$") String horarioFim,
        @NotNull Long segmentoId,
        @NotNull Turno turno,
        TipoHorario tipo) {
}
