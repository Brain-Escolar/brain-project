package br.com.brain.escola;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Cor do sistema escolhida pela escola, em #RRGGBB.
 *
 * O backend só guarda e valida. Os outros tons (hover, fundo claro, modo
 * escuro) e o ajuste de contraste para o texto branco dos botões são feitos no
 * frontend, ao exibir (styles/coresEscola.ts), então a escola vê de volta a cor
 * que escolheu.
 */
public final class CorEscola {

    public static final String PADRAO = "#1E4BC8";
    public static final String FORMATO = "^#[0-9A-Fa-f]{6}$";

    private static final Pattern HEX = Pattern.compile(FORMATO);

    private CorEscola() {
    }

    /** Maiúsculas, para a mesma cor não aparecer escrita de dois jeitos. */
    public static String normalizar(String hex) {
        return hex.toUpperCase(Locale.ROOT);
    }

    /**
     * Valor da coluna public.escolas.cor. Um valor fora do formato, gravado à
     * mão, vira o padrão em vez de derrubar o login.
     */
    public static String deBanco(String valor) {
        return valor != null && HEX.matcher(valor).matches() ? normalizar(valor) : PADRAO;
    }
}
