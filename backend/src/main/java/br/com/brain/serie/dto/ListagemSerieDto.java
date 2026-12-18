package br.com.brain.serie.dto;

import br.com.brain.serie.Serie;

public record ListagemSerieDto(
        Long id,
        String nome,
        Long segmentoId,
        String segmento) {

    public ListagemSerieDto(Serie serie) {
        this(
                serie.getId(),
                serie.getNome(),
                serie.getSegmento() == null ? null : serie.getSegmento().getId(),
                serie.getSegmento() == null ? null : serie.getSegmento().getNome());
    }
}
