package br.com.brain.usuario.gestao.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** O e-mail pessoal, para onde vão os links de senha (D48, D53). 100 é o tamanho da coluna. */
public record AlteracaoEmailPessoalDto(
        @NotBlank(message = "Informe o e-mail.")
        @Email(message = "E-mail inválido.")
        @Size(max = 100, message = "O e-mail pode ter até 100 caracteres.")
        String email) {
}
