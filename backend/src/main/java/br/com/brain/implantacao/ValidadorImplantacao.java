package br.com.brain.implantacao;

import static br.com.brain.implantacao.PlanilhaImplantacao.ANO_LETIVO;
import static br.com.brain.implantacao.PlanilhaImplantacao.DISCIPLINAS;
import static br.com.brain.implantacao.PlanilhaImplantacao.GRADE;
import static br.com.brain.implantacao.PlanilhaImplantacao.GRUPOS;
import static br.com.brain.implantacao.PlanilhaImplantacao.HORARIOS;
import static br.com.brain.implantacao.PlanilhaImplantacao.PERIODOS;
import static br.com.brain.implantacao.PlanilhaImplantacao.PROFESSORES;
import static br.com.brain.implantacao.PlanilhaImplantacao.SERIES;
import static br.com.brain.implantacao.PlanilhaImplantacao.TURMAS;
import static br.com.brain.implantacao.PlanilhaImplantacao.UNIDADES;

import br.com.brain.configuracaoAcademica.AnoLetivoService;
import br.com.brain.configuracaoAcademica.dto.PeriodosLetivosRequest;
import br.com.brain.exception.ErrosSistema;
import br.com.brain.implantacao.DadosImplantacao.AulaLinha;
import br.com.brain.implantacao.PlanilhaImplantacao.Aba;
import br.com.brain.implantacao.dto.ResultadoImplantacaoDto.ResumoAba;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * Confere a planilha lida contra ela mesma e contra o que a escola já tem:
 * repetições, referências entre abas (a turma aponta para uma série que
 * existe?), calendário, escala e conflitos de grade. Não toca no banco: recebe
 * o {@link CadastroAtual} pronto.
 *
 * Só depois de passar aqui sem erro a importação grava.
 */
final class ValidadorImplantacao {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    record Validacao(ErrosImplantacao erros, List<ResumoAba> resumo) {
    }

    private final DadosImplantacao dados;
    private final CadastroAtual atual;
    private final ErrosImplantacao erros;
    private final List<ResumoAba> resumo = new ArrayList<>();

    private ValidadorImplantacao(DadosImplantacao dados, CadastroAtual atual, ErrosImplantacao erros) {
        this.dados = dados;
        this.atual = atual;
        this.erros = erros;
    }

    /** Acrescenta aos erros da leitura os da validação. */
    static Validacao validar(DadosImplantacao dados, CadastroAtual atual, ErrosImplantacao erros) {
        var validador = new ValidadorImplantacao(dados, atual, erros);
        validador.validar();
        return new Validacao(erros, List.copyOf(validador.resumo));
    }

    private void validar() {
        anoLetivo();
        periodos();
        var unidades = nomesSimples(UNIDADES, dados.unidades(), DadosImplantacao.UnidadeLinha::linha,
                DadosImplantacao.UnidadeLinha::nome, atual.unidades.keySet());
        var series = nomesSimples(SERIES, dados.series(), DadosImplantacao.SerieLinha::linha,
                DadosImplantacao.SerieLinha::nome, atual.series.keySet());
        var grupos = nomesSimples(GRUPOS, dados.grupos(), DadosImplantacao.GrupoLinha::linha,
                DadosImplantacao.GrupoLinha::nome, atual.grupos.keySet());
        var disciplinas = disciplinas(series, grupos);
        var horarios = horarios();
        var seriePorTurma = turmas(unidades, series);
        professores(grupos);
        grade(seriePorTurma, horarios, disciplinas);
    }

    // -------------------------------------------------------------- ano letivo

    private void anoLetivo() {
        var linha = dados.anoLetivo();
        if (linha == null) {
            erros.naAba(ANO_LETIVO.nome(), "Preencha o ano letivo na linha 2.");
            return;
        }
        if (linha.ano() != null) {
            if (linha.ano() < 2000 || linha.ano() > 2100) {
                erros.naLinha(ANO_LETIVO, linha.linha(), "O ano " + linha.ano() + " não parece um ano letivo.");
            } else if (atual.anoLetivo != null && atual.anoLetivo.isEncerrado()) {
                erros.naLinha(ANO_LETIVO, linha.linha(), "O ano letivo " + linha.ano()
                        + " está encerrado e não aceita alterações.");
            }
        }
        resumo.add(new ResumoAba(ANO_LETIVO.nome(), atual.anoLetivo == null ? 1 : 0, atual.anoLetivo == null ? 0 : 1));

        if (!linha.temEscala()) {
            return;
        }
        var min = linha.notaMinima();
        var max = linha.notaMaxima();
        var aprovacao = linha.mediaAprovacao();
        var casas = linha.casasDecimais();
        if (min == null || max == null || aprovacao == null || casas == null) {
            erros.naLinha(ANO_LETIVO, linha.linha(), "Para mudar a escala de notas, preencha nota mínima, "
                    + "nota máxima, média para aprovação e casas decimais (ou deixe as quatro em branco).");
            return;
        }
        if (min.compareTo(max) >= 0) {
            erros.naLinha(ANO_LETIVO, linha.linha(), "A nota mínima precisa ser menor que a máxima.");
        } else if (aprovacao.compareTo(min) < 0 || aprovacao.compareTo(max) > 0) {
            erros.naLinha(ANO_LETIVO, linha.linha(), "A média para aprovação precisa estar entre a nota mínima e a máxima.");
        }
        if (min.compareTo(BigDecimal.ZERO) < 0) {
            erros.naLinha(ANO_LETIVO, linha.linha(), "A nota mínima não pode ser negativa.");
        }
        if (casas < 0 || casas > 2) {
            erros.naLinha(ANO_LETIVO, linha.linha(), "Casas decimais vai de 0 a 2.");
        }
    }

    private Integer ano() {
        return dados.anoLetivo() == null ? null : dados.anoLetivo().ano();
    }

    // ---------------------------------------------------------------- períodos

    private void periodos() {
        var linhas = dados.periodos();
        if (linhas.isEmpty()) {
            return;
        }
        boolean completos = true;
        for (var linha : linhas) {
            if (linha.nome() != null && linha.nome().length() > 40) {
                erros.naLinha(PERIODOS, linha.linha(), "O nome do período tem no máximo 40 caracteres.");
            }
            completos &= linha.nome() != null && linha.inicio() != null && linha.fim() != null;
        }
        int existentes = Math.min(linhas.size(), atual.periodos.size());
        resumo.add(new ResumoAba(PERIODOS.nome(), linhas.size() - existentes, existentes));
        if (!completos || ano() == null) {
            return;
        }
        var pedido = linhas.stream()
                .map(l -> new PeriodosLetivosRequest.Periodo(l.nome(), l.inicio(), l.fim()))
                .toList();
        // As mesmas regras da tela de ano letivo, com a mesma mensagem.
        try {
            AnoLetivoService.validarCalendario(ano(), pedido);
            AnoLetivoService.exigirFechadosIntactos(atual.periodos, pedido);
        } catch (ErrosSistema.OperacaoInvalidaException e) {
            erros.naAba(PERIODOS.nome(), e.getMessage());
        }
    }

    // ----------------------------------------------------- abas de nome simples

    /**
     * Unidades, séries e grupos: só o nome identifica. Devolve as chaves
     * conhecidas (as já cadastradas mais as da planilha), que as abas
     * seguintes usam como lista de referências válidas.
     */
    private <T> Set<String> nomesSimples(Aba aba, List<T> linhas, Function<T, Integer> numero,
            Function<T, String> nome, Set<String> existentes) {
        var conhecidas = new HashSet<>(existentes);
        var vistas = new HashMap<String, Integer>();
        int novos = 0;
        for (var linha : linhas) {
            var chave = Chave.de(nome.apply(linha));
            if (chave == null || repetida(aba, vistas, chave, numero.apply(linha))) {
                continue;
            }
            if (conhecidas.add(chave)) {
                novos++;
            }
        }
        resumo.add(new ResumoAba(aba.nome(), novos, vistas.size() - novos));
        return conhecidas;
    }

    private boolean repetida(Aba aba, Map<String, Integer> vistas, String chave, int linha) {
        var anterior = vistas.putIfAbsent(chave, linha);
        if (anterior != null) {
            erros.naLinha(aba, linha, "Repete a linha " + anterior + ".");
            return true;
        }
        return false;
    }

    private void exigirReferencia(Aba aba, int linha, String valor, Set<String> conhecidas, String abaReferida) {
        if (valor != null && !conhecidas.contains(Chave.de(valor))) {
            erros.naLinha(aba, linha, "\"" + valor + "\" não está na aba " + abaReferida + " nem cadastrado no sistema.");
        }
    }

    // ------------------------------------------------------------- disciplinas

    private Set<String> disciplinas(Set<String> series, Set<String> grupos) {
        var conhecidas = new HashSet<>(atual.disciplinas.keySet());
        var vistas = new HashMap<String, Integer>();
        int novos = 0;
        for (var linha : dados.disciplinas()) {
            exigirReferencia(DISCIPLINAS, linha.linha(), linha.serie(), series, SERIES.nome());
            exigirReferencia(DISCIPLINAS, linha.linha(), linha.grupo(), grupos, GRUPOS.nome());
            if (linha.cargaHoraria() != null && linha.cargaHoraria() <= 0) {
                erros.naLinha(DISCIPLINAS, linha.linha(), "A carga horária precisa ser maior que zero.");
            }
            var chave = CadastroAtual.chaveDisciplina(linha.serie(), linha.nome());
            if (chave == null || repetida(DISCIPLINAS, vistas, chave, linha.linha())) {
                continue;
            }
            if (conhecidas.add(chave)) {
                novos++;
            }
        }
        resumo.add(new ResumoAba(DISCIPLINAS.nome(), novos, vistas.size() - novos));
        return conhecidas;
    }

    // ---------------------------------------------------------------- horários

    private Set<String> horarios() {
        var conhecidas = new HashSet<>(atual.horarios.keySet());
        var vistas = new HashMap<String, Integer>();
        int novos = 0;
        for (var linha : dados.horarios()) {
            if (linha.inicio() != null && linha.fim() != null && !linha.fim().isAfter(linha.inicio())) {
                erros.naLinha(HORARIOS, linha.linha(), "O fim precisa ser depois do início.");
            }
            var chave = Chave.de(linha.nome());
            if (chave == null || repetida(HORARIOS, vistas, chave, linha.linha())) {
                continue;
            }
            if (conhecidas.add(chave)) {
                novos++;
            }
        }
        resumo.add(new ResumoAba(HORARIOS.nome(), novos, vistas.size() - novos));
        return conhecidas;
    }

    // ------------------------------------------------------------------ turmas

    /** Devolve, para cada turma conhecida (chave da identificação), a chave da série dela. */
    private Map<String, String> turmas(Set<String> unidades, Set<String> series) {
        var seriePorTurma = new HashMap<String, String>();
        atual.turmas.forEach((chave, turma) -> seriePorTurma.put(chave, Chave.de(turma.getSerie().getNome())));
        var vistas = new HashMap<String, Integer>();
        int novos = 0;
        for (var linha : dados.turmas()) {
            exigirReferencia(TURMAS, linha.linha(), linha.unidade(), unidades, UNIDADES.nome());
            exigirReferencia(TURMAS, linha.linha(), linha.serie(), series, SERIES.nome());
            if (linha.vagas() != null && linha.vagas() <= 0) {
                erros.naLinha(TURMAS, linha.linha(), "O número de vagas precisa ser maior que zero.");
            }
            var chave = Chave.de(linha.identificacao());
            if (chave == null || repetida(TURMAS, vistas, chave, linha.linha())) {
                continue;
            }
            if (seriePorTurma.put(chave, Chave.de(linha.serie())) == null) {
                novos++;
            }
        }
        resumo.add(new ResumoAba(TURMAS.nome(), novos, vistas.size() - novos));
        return seriePorTurma;
    }

    // ------------------------------------------------------------- professores

    private void professores(Set<String> grupos) {
        var cpfs = new HashMap<String, Integer>();
        var emails = new HashMap<String, Integer>();
        int novos = 0;
        for (var linha : dados.professores()) {
            exigirReferencia(PROFESSORES, linha.linha(), linha.grupo(), grupos, GRUPOS.nome());
            if (linha.email() != null && !EMAIL.matcher(linha.email()).matches()) {
                erros.naLinha(PROFESSORES, linha.linha(), "\"" + linha.email() + "\" não é um e-mail válido.");
            } else if (linha.email() != null) {
                repetida(PROFESSORES, emails, Chave.de(linha.email()), linha.linha());
            }
            if (linha.cpf() == null || repetida(PROFESSORES, cpfs, linha.cpf(), linha.linha())) {
                continue;
            }
            var existente = atual.professores.get(linha.cpf());
            if (existente == null) {
                novos++;
            } else if (!Boolean.TRUE.equals(existente.getAtivo())) {
                erros.naLinha(PROFESSORES, linha.linha(), existente.getDadosPessoais().getNome()
                        + " já foi professor(a) e está inativo(a). Reative o cadastro na lista de professores "
                        + "ou tire a linha da planilha.");
            }
        }
        resumo.add(new ResumoAba(PROFESSORES.nome(), novos, cpfs.size() - novos));
    }

    // ------------------------------------------------------------------- grade

    private void grade(Map<String, String> seriePorTurma, Set<String> horarios, Set<String> disciplinas) {
        var professores = new ProfessoresDaPlanilha(dados, atual);
        var vistas = new HashMap<String, Integer>();
        // Ocupação de cada professor: a grade já gravada, com o tempo que a
        // planilha redefine trocado pelo da planilha.
        Map<String, String> professorPorTempo = new HashMap<>();
        atual.aulas.forEach((chave, aula) -> {
            if (aula.getProfessor() != null && aula.getProfessor().getDadosPessoais().getCpf() != null) {
                professorPorTempo.put(chave, aula.getProfessor().getDadosPessoais().getCpf());
            }
        });
        Map<String, Integer> linhaPorTempo = new HashMap<>();
        int novos = 0;

        for (AulaLinha linha : dados.aulas()) {
            var turma = Chave.de(linha.turma());
            var serie = turma == null ? null : seriePorTurma.get(turma);
            if (turma != null && serie == null) {
                erros.naLinha(GRADE, linha.linha(), "A turma \"" + linha.turma() + "\" não está na aba "
                        + TURMAS.nome() + " nem cadastrada em " + (ano() == null ? "este ano" : ano()) + ".");
            }
            exigirReferencia(GRADE, linha.linha(), linha.horario(), horarios, HORARIOS.nome());
            if (serie != null && linha.disciplina() != null
                    && !disciplinas.contains(Chave.de(serie, linha.disciplina()))) {
                erros.naLinha(GRADE, linha.linha(), "A disciplina \"" + linha.disciplina()
                        + "\" não existe para a série da turma. Inclua-a na aba " + DISCIPLINAS.nome() + ".");
            }
            String cpf = null;
            if (linha.professor() != null) {
                switch (professores.achar(linha.professor())) {
                    case ProfessoresDaPlanilha.Achado achado -> cpf = achado.cpf();
                    case ProfessoresDaPlanilha.NaoEncontrado _ -> erros.naLinha(GRADE, linha.linha(),
                            "O professor \"" + linha.professor() + "\" não está na aba " + PROFESSORES.nome()
                                    + " nem cadastrado no sistema.");
                    case ProfessoresDaPlanilha.Ambiguo _ -> erros.naLinha(GRADE, linha.linha(),
                            "Há mais de um professor chamado \"" + linha.professor() + "\". Use o CPF.");
                    case ProfessoresDaPlanilha.Inativo i -> erros.naLinha(GRADE, linha.linha(),
                            i.nome() + " está inativo(a) e não pode receber aulas.");
                }
            }

            var tempo = CadastroAtual.chaveAula(linha.turma(), linha.dia(), linha.horario());
            if (tempo == null || repetida(GRADE, vistas, tempo, linha.linha())) {
                continue;
            }
            if (!atual.aulas.containsKey(tempo)) {
                novos++;
            }
            if (cpf == null) {
                professorPorTempo.remove(tempo);
            } else {
                professorPorTempo.put(tempo, cpf);
            }
            linhaPorTempo.put(tempo, linha.linha());
        }
        resumo.add(new ResumoAba(GRADE.nome(), novos, vistas.size() - novos));
        conflitosDeProfessor(professorPorTempo, linhaPorTempo);
    }

    /**
     * Professor em duas turmas no mesmo dia e horário. Só aponta o conflito em
     * que entra ao menos uma linha da planilha: o que já estava gravado não é
     * problema desta importação.
     */
    private void conflitosDeProfessor(Map<String, String> professorPorTempo, Map<String, Integer> linhaPorTempo) {
        Map<String, List<String>> temposPorOcupacao = new HashMap<>();
        professorPorTempo.forEach((tempo, cpf) -> {
            // tempo = turma|dia|horário: a ocupação do professor é cpf|dia|horário.
            var partes = tempo.split("\\|", 2);
            temposPorOcupacao.computeIfAbsent(cpf + "|" + partes[1], k -> new ArrayList<>()).add(tempo);
        });
        for (var tempos : temposPorOcupacao.values()) {
            if (tempos.size() < 2) {
                continue;
            }
            for (var tempo : tempos) {
                var linha = linhaPorTempo.get(tempo);
                if (linha == null) {
                    continue;
                }
                var outras = tempos.stream().filter(t -> !t.equals(tempo))
                        .map(t -> linhaPorTempo.containsKey(t) ? "linha " + linhaPorTempo.get(t)
                                : "uma aula já cadastrada")
                        .toList();
                erros.naLinha(GRADE, linha, "O professor já tem aula neste dia e horário ("
                        + String.join(", ", outras) + ").");
            }
        }
    }
}
