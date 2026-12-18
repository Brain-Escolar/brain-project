package br.com.brain.serie.dto;

import jakarta.validation.constraints.NotBlank;

/** {@code segmentoId} é opcional só por compatibilidade; a tela exige. */
public record CadastroSerieDto(
        @NotBlank String nome,
        Long segmentoId) {
}
