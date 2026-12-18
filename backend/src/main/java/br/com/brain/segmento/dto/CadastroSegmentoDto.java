package br.com.brain.segmento.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CadastroSegmentoDto(@NotBlank @Size(max = 100) String nome) {
}
