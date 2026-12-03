package br.com.brain.implantacao;

import br.com.brain.implantacao.dto.ResultadoImplantacaoDto.Erro;
import java.util.ArrayList;
import java.util.List;

/** Erros acumulados da leitura e da validação, na ordem em que apareceram. */
final class ErrosImplantacao {

    private final List<Erro> erros = new ArrayList<>();

    void naLinha(PlanilhaImplantacao.Aba aba, int linha, String mensagem) {
        erros.add(new Erro(aba.nome(), linha, mensagem));
    }

    void naAba(String aba, String mensagem) {
        erros.add(new Erro(aba, null, mensagem));
    }

    boolean vazio() {
        return erros.isEmpty();
    }

    List<Erro> lista() {
        return List.copyOf(erros);
    }
}
