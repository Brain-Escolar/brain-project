package br.com.brain.implantacao;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Chave de comparação de nomes digitados na planilha: sem acento, sem
 * diferença de maiúsculas e com os espaços normalizados. "Matemática",
 * " matematica " e "MATEMÁTICA" são o mesmo registro — sem isso a importação
 * criaria quase-duplicatas que a escola só descobre depois.
 */
final class Chave {

    private Chave() {
    }

    static String de(String texto) {
        if (texto == null) {
            return null;
        }
        var semAcento = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        var limpa = semAcento.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
        return limpa.isEmpty() ? null : limpa;
    }

    /** Chave composta (ex.: série + disciplina). */
    static String de(String... partes) {
        var chave = new StringBuilder();
        for (var parte : partes) {
            var p = de(parte);
            if (p == null) {
                return null;
            }
            if (!chave.isEmpty()) {
                chave.append('|');
            }
            chave.append(p);
        }
        return chave.toString();
    }
}
