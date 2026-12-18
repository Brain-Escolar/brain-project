package br.com.brain.enums;

import lombok.Getter;

/**
 * Tempo de aula ou intervalo (recreio, almoço). O intervalo aparece na grade da
 * turma para ela ficar fiel ao dia, mas não recebe aula.
 */
@Getter
public enum TipoHorario {
    AULA("Aula"),
    INTERVALO("Intervalo");

    private final String descricao;

    TipoHorario(String descricao) {
        this.descricao = descricao;
    }
}
