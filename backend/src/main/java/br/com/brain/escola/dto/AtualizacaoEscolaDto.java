package br.com.brain.escola.dto;

import br.com.brain.escola.CorEscola;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** O que a tela Escola altera. */
public record AtualizacaoEscolaDto(
        @NotBlank(message = "Informe o nome da escola.")
        @Size(max = 120, message = "O nome da escola deve ter até 120 caracteres.")
        String nome,

        @NotBlank(message = "Escolha a cor do sistema.")
        @Pattern(regexp = CorEscola.FORMATO, message = "A cor deve estar no formato #RRGGBB.")
        String cor
) {}
