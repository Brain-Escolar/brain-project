package br.com.brain.segmento.dto;

import br.com.brain.segmento.Segmento;

public record ListagemSegmentoDto(Long id, String nome) {

    public ListagemSegmentoDto(Segmento segmento) {
        this(segmento.getId(), segmento.getNome());
    }
}
