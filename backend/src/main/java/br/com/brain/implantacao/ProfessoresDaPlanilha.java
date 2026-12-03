package br.com.brain.implantacao;

import br.com.brain.implantacao.DadosImplantacao.ProfessorLinha;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Acha o professor que a grade cita, pelo CPF ou pelo nome, entre os da aba
 * Professores e os já cadastrados. A validação e a importação usam a mesma
 * regra, então a aula vai para quem a validação conferiu.
 */
final class ProfessoresDaPlanilha {

    sealed interface Resultado permits Achado, NaoEncontrado, Ambiguo, Inativo {
    }

    record Achado(String cpf) implements Resultado {
    }

    record NaoEncontrado() implements Resultado {
    }

    record Ambiguo() implements Resultado {
    }

    record Inativo(String nome) implements Resultado {
    }

    private final CadastroAtual atual;
    private final Set<String> cpfsDaPlanilha = new LinkedHashSet<>();
    private final Map<String, Set<String>> cpfsPorNome = new HashMap<>();

    ProfessoresDaPlanilha(DadosImplantacao dados, CadastroAtual atual) {
        this.atual = atual;
        for (var professor : atual.professores.values()) {
            indexarNome(professor.getDadosPessoais().getNome(), professor.getDadosPessoais().getCpf());
        }
        for (ProfessorLinha linha : dados.professores()) {
            if (linha.cpf() != null) {
                cpfsDaPlanilha.add(linha.cpf());
                indexarNome(linha.nome(), linha.cpf());
            }
        }
    }

    private void indexarNome(String nome, String cpf) {
        var chave = Chave.de(nome);
        if (chave != null && cpf != null) {
            cpfsPorNome.computeIfAbsent(chave, k -> new LinkedHashSet<>()).add(cpf);
        }
    }

    Resultado achar(String referencia) {
        var digitos = referencia.replaceAll("\\D", "");
        String cpf;
        if (digitos.length() == 11 && referencia.replaceAll("[\\d.\\-\\s]", "").isEmpty()) {
            cpf = digitos;
        } else {
            var cpfs = cpfsPorNome.getOrDefault(Chave.de(referencia), Set.of());
            if (cpfs.size() > 1) {
                return new Ambiguo();
            }
            if (cpfs.isEmpty()) {
                return new NaoEncontrado();
            }
            cpf = cpfs.iterator().next();
        }
        // A planilha manda: quem está na aba Professores é ativado/criado lá.
        if (cpfsDaPlanilha.contains(cpf)) {
            return new Achado(cpf);
        }
        var existente = atual.professores.get(cpf);
        if (existente == null) {
            return new NaoEncontrado();
        }
        if (!Boolean.TRUE.equals(existente.getAtivo())) {
            return new Inativo(existente.getDadosPessoais().getNome());
        }
        return new Achado(cpf);
    }
}
