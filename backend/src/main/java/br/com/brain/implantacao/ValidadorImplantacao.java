package br.com.brain.implantacao;

import static br.com.brain.implantacao.PlanilhaImplantacao.ANO_LETIVO;
import static br.com.brain.implantacao.PlanilhaImplantacao.DISCIPLINAS;
import static br.com.brain.implantacao.PlanilhaImplantacao.GRADE;
import static br.com.brain.implantacao.PlanilhaImplantacao.GRUPOS;
import static br.com.brain.implantacao.PlanilhaImplantacao.HORARIOS;
import static br.com.brain.implantacao.PlanilhaImplantacao.PERIODOS;
import static br.com.brain.implantacao.PlanilhaImplantacao.PROFESSORES;
import static br.com.brain.implantacao.PlanilhaImplantacao.SEGMENTOS;
import static br.com.brain.implantacao.PlanilhaImplantacao.SERIES;
import static br.com.brain.implantacao.PlanilhaImplantacao.TURMAS;
import static br.com.brain.implantacao.PlanilhaImplantacao.UNIDADES;

import br.com.brain.configuracaoAcademica.AnoLetivoService;
import br.com.brain.enums.TipoHorario;
import br.com.brain.enums.Turno;
import br.com.brain.configuracaoAcademica.dto.PeriodosLetivosRequest;
import br.com.brain.exception.ErrosSistema;
import br.com.brain.implantacao.DadosImplantacao.AulaLinha;
import br.com.brain.implantacao.PlanilhaImplantacao.Aba;
import br.com.brain.implantacao.dto.ResultadoImplantacaoDto.ResumoAba;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalTime;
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
        var segmentos = nomesSimples(SEGMENTOS, dados.segmentos(), DadosImplantacao.SegmentoLinha::linha,
                DadosImplantacao.SegmentoLinha::nome, atual.segmentos.keySet());
        var segmentoPorSerie = series(segmentos);
        var grupos = nomesSimples(GRUPOS, dados.grupos(), DadosImplantacao.GrupoLinha::linha,
                DadosImplantacao.GrupoLinha::nome, atual.grupos.keySet());
        var disciplinas = disciplinas(segmentoPorSerie.keySet(), grupos);
        var horarios = horarios(segmentos);
        var turmas = turmas(unidades, segmentoPorSerie.keySet());
        professores(grupos);
        grade(turmas, segmentoPorSerie, horarios, disciplinas);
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
     * Unidades, segmentos e grupos: só o nome identifica. Devolve as chaves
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

    // ------------------------------------------------------------------ séries

    /**
     * Devolve, para cada série conhecida (chave do nome), o nome do segmento
     * dela, ou nulo se ela ainda não tem. A planilha vale sobre o cadastro.
     */
    private Map<String, String> series(Set<String> segmentos) {
        var segmentoPorSerie = new HashMap<String, String>();
        atual.series.forEach((chave, serie) -> segmentoPorSerie.put(chave,
                serie.getSegmento() == null ? null : serie.getSegmento().getNome()));
        var vistas = new HashMap<String, Integer>();
        int novos = 0;
        for (var linha : dados.series()) {
            exigirReferencia(SERIES, linha.linha(), linha.segmento(), segmentos, SEGMENTOS.nome());
            var chave = Chave.de(linha.nome());
            if (chave == null || repetida(SERIES, vistas, chave, linha.linha())) {
                continue;
            }
            if (!segmentoPorSerie.containsKey(chave)) {
                novos++;
            }
            segmentoPorSerie.put(chave, linha.segmento());
        }
        resumo.add(new ResumoAba(SERIES.nome(), novos, vistas.size() - novos));
        return segmentoPorSerie;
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

    /** Um horário conhecido: do cadastro ou da planilha ({@code linha} nula = do cadastro). */
    record Tempo(LocalTime inicio, LocalTime fim, TipoHorario tipo, Integer linha, String nome) {
        boolean cruza(Tempo outro) {
            return inicio.isBefore(outro.fim) && outro.inicio.isBefore(fim);
        }
    }

    /**
     * Devolve os horários conhecidos pela chave segmento + turno + nome. No
     * mesmo segmento e turno os horários não podem se sobrepor: cada um é uma
     * linha da grade.
     */
    private Map<String, Tempo> horarios(Set<String> segmentos) {
        var conhecidos = new HashMap<String, Tempo>();
        atual.horarios.forEach((chave, h) -> conhecidos.put(chave,
                new Tempo(h.getHorarioInicio(), h.getHorarioFim(), h.getTipo(), null, h.getNome())));
        var vistas = new HashMap<String, Integer>();
        int novos = 0;
        for (var linha : dados.horarios()) {
            exigirReferencia(HORARIOS, linha.linha(), linha.segmento(), segmentos, SEGMENTOS.nome());
            boolean temHoras = linha.inicio() != null && linha.fim() != null;
            if (temHoras && !linha.fim().isAfter(linha.inicio())) {
                erros.naLinha(HORARIOS, linha.linha(), "O fim precisa ser depois do início.");
                temHoras = false;
            }
            var chave = CadastroAtual.chaveHorario(linha.segmento(), linha.turno(), linha.nome());
            if (chave == null || repetida(HORARIOS, vistas, chave, linha.linha())) {
                continue;
            }
            if (!conhecidos.containsKey(chave)) {
                novos++;
            }
            if (temHoras) {
                conhecidos.put(chave, new Tempo(linha.inicio(), linha.fim(),
                        linha.tipo() == null ? TipoHorario.AULA : linha.tipo(), linha.linha(), linha.nome()));
            } else {
                conhecidos.remove(chave);
            }
        }
        resumo.add(new ResumoAba(HORARIOS.nome(), novos, vistas.size() - novos));
        sobreposicoes(conhecidos);
        return conhecidos;
    }

    /** Aponta, nas linhas da planilha, o horário que cruza outro do mesmo segmento e turno. */
    private void sobreposicoes(Map<String, Tempo> horarios) {
        Map<String, List<Tempo>> porGrade = new HashMap<>();
        horarios.forEach((chave, tempo) -> {
            // chave = segmento|turno|nome: a grade é segmento|turno.
            var grade = chave.substring(0, chave.lastIndexOf('|'));
            porGrade.computeIfAbsent(grade, k -> new ArrayList<>()).add(tempo);
        });
        for (var tempos : porGrade.values()) {
            for (var tempo : tempos) {
                if (tempo.linha() == null) {
                    continue;
                }
                tempos.stream()
                        .filter(outro -> outro != tempo && tempo.cruza(outro))
                        .findFirst()
                        .ifPresent(outro -> erros.naLinha(HORARIOS, tempo.linha(), "Cruza com o horário "
                                + outro.nome() + " (" + outro.inicio() + "–" + outro.fim()
                                + ") do mesmo segmento e turno."));
            }
        }
    }

    // ------------------------------------------------------------------ turmas

    /** Série (chave) e turno de uma turma conhecida. */
    record TurmaConhecida(String serie, Turno turno) {
    }

    /** Devolve, para cada turma conhecida (chave da identificação), a série e o turno dela. */
    private Map<String, TurmaConhecida> turmas(Set<String> unidades, Set<String> series) {
        var turmas = new HashMap<String, TurmaConhecida>();
        atual.turmas.forEach((chave, turma) -> turmas.put(chave,
                new TurmaConhecida(Chave.de(turma.getSerie().getNome()), turma.getTurno())));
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
            if (turmas.put(chave, new TurmaConhecida(Chave.de(linha.serie()), linha.turno())) == null) {
                novos++;
            }
        }
        resumo.add(new ResumoAba(TURMAS.nome(), novos, vistas.size() - novos));
        return turmas;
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

    /** Uma aula da grade, para achar o professor em dois lugares ao mesmo tempo. */
    private record Ocupacao(String cpf, DayOfWeek dia, Tempo tempo) {
    }

    private void grade(Map<String, TurmaConhecida> turmas, Map<String, String> segmentoPorSerie,
            Map<String, Tempo> horarios, Set<String> disciplinas) {
        var professores = new ProfessoresDaPlanilha(dados, atual);
        var vistas = new HashMap<String, Integer>();
        // Ocupação de cada professor: a grade já gravada, com o tempo que a
        // planilha redefine trocado pelo da planilha.
        Map<String, Ocupacao> ocupacaoPorTempo = new HashMap<>();
        atual.aulas.forEach((chave, aula) -> {
            var professor = aula.getProfessor();
            if (professor != null && professor.getDadosPessoais().getCpf() != null) {
                var h = aula.getHorario();
                ocupacaoPorTempo.put(chave, new Ocupacao(professor.getDadosPessoais().getCpf(), aula.getDiaSemana(),
                        new Tempo(h.getHorarioInicio(), h.getHorarioFim(), h.getTipo(), null, h.getNome())));
            }
        });
        Map<String, Integer> linhaPorTempo = new HashMap<>();
        int novos = 0;

        for (AulaLinha linha : dados.aulas()) {
            var turmaChave = Chave.de(linha.turma());
            var turma = turmaChave == null ? null : turmas.get(turmaChave);
            if (turmaChave != null && turma == null) {
                erros.naLinha(GRADE, linha.linha(), "A turma \"" + linha.turma() + "\" não está na aba "
                        + TURMAS.nome() + " nem cadastrada em " + (ano() == null ? "este ano" : ano()) + ".");
            }
            var serie = turma == null ? null : turma.serie();
            var tempo = turma == null ? null : horarioDaTurma(linha, turma, segmentoPorSerie, horarios);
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

            var chaveTempo = CadastroAtual.chaveAula(linha.turma(), linha.dia(), linha.horario());
            if (chaveTempo == null || repetida(GRADE, vistas, chaveTempo, linha.linha())) {
                continue;
            }
            if (!atual.aulas.containsKey(chaveTempo)) {
                novos++;
            }
            if (cpf == null || tempo == null) {
                ocupacaoPorTempo.remove(chaveTempo);
            } else {
                ocupacaoPorTempo.put(chaveTempo, new Ocupacao(cpf, linha.dia(), tempo));
            }
            linhaPorTempo.put(chaveTempo, linha.linha());
        }
        resumo.add(new ResumoAba(GRADE.nome(), novos, vistas.size() - novos));
        conflitosDeProfessor(ocupacaoPorTempo, linhaPorTempo);
    }

    /**
     * O horário da linha entre os do segmento da série da turma, no turno
     * dela. Nulo (com o erro apontado) se a série não tem segmento, se o
     * horário não existe ali ou se é um intervalo.
     */
    private Tempo horarioDaTurma(AulaLinha linha, TurmaConhecida turma, Map<String, String> segmentoPorSerie,
            Map<String, Tempo> horarios) {
        if (linha.horario() == null || turma.turno() == null) {
            return null;
        }
        var segmento = segmentoPorSerie.get(turma.serie());
        if (segmento == null) {
            if (turma.serie() != null && segmentoPorSerie.containsKey(turma.serie())) {
                erros.naLinha(GRADE, linha.linha(), "A série da turma \"" + linha.turma()
                        + "\" não tem segmento. Preencha o segmento dela na aba " + SERIES.nome() + ".");
            }
            return null;
        }
        var tempo = horarios.get(CadastroAtual.chaveHorario(segmento, turma.turno(), linha.horario()));
        if (tempo == null) {
            erros.naLinha(GRADE, linha.linha(), "O horário \"" + linha.horario() + "\" não está na aba "
                    + HORARIOS.nome() + " para " + segmento + " – " + turma.turno().getTipo() + ".");
            return null;
        }
        if (tempo.tipo() == TipoHorario.INTERVALO) {
            erros.naLinha(GRADE, linha.linha(), "O horário \"" + linha.horario() + "\" é um intervalo e não recebe aula.");
            return null;
        }
        return tempo;
    }

    /**
     * Professor em duas turmas ao mesmo tempo: mesmo dia e horários que se
     * cruzam (cada segmento tem os próprios horários, então o nome não basta).
     * Só aponta o conflito em que entra ao menos uma linha da planilha: o que
     * já estava gravado não é problema desta importação.
     */
    private void conflitosDeProfessor(Map<String, Ocupacao> ocupacaoPorTempo, Map<String, Integer> linhaPorTempo) {
        Map<String, List<String>> temposPorDia = new HashMap<>();
        ocupacaoPorTempo.forEach((chave, o) ->
                temposPorDia.computeIfAbsent(o.cpf() + "|" + o.dia(), k -> new ArrayList<>()).add(chave));
        for (var chaves : temposPorDia.values()) {
            if (chaves.size() < 2) {
                continue;
            }
            for (var chave : chaves) {
                var linha = linhaPorTempo.get(chave);
                if (linha == null) {
                    continue;
                }
                var tempo = ocupacaoPorTempo.get(chave).tempo();
                var outras = chaves.stream()
                        .filter(c -> !c.equals(chave) && tempo.cruza(ocupacaoPorTempo.get(c).tempo()))
                        .map(c -> linhaPorTempo.containsKey(c) ? "linha " + linhaPorTempo.get(c)
                                : "uma aula já cadastrada")
                        .toList();
                if (!outras.isEmpty()) {
                    erros.naLinha(GRADE, linha, "O professor já tem aula neste dia e horário ("
                            + String.join(", ", outras) + ").");
                }
            }
        }
    }
}
