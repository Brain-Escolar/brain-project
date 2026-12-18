package br.com.brain.horario.dto;

import br.com.brain.horario.Horario;

public record ListagemHorarioDto(
        Long id,
        String nome,
        String horarioInicio,
        String horarioFim,
        Long segmentoId,
        String segmento,
        String turno,
        String tipo) {

    public ListagemHorarioDto(Horario horario) {
        this(
                horario.getId(),
                horario.getNome(),
                horario.getHorarioInicio().toString(),
                horario.getHorarioFim().toString(),
                horario.getSegmento() == null ? null : horario.getSegmento().getId(),
                horario.getSegmento() == null ? null : horario.getSegmento().getNome(),
                horario.getTurno() == null ? null : horario.getTurno().name(),
                horario.getTipo() == null ? null : horario.getTipo().name());
    }
}
