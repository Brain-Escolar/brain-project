package br.com.brain.implantacao;

import br.com.brain.enums.TipoHorario;
import br.com.brain.enums.Turno;
import java.time.DayOfWeek;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Formato da planilha de implantação: abas, colunas e listas suspensas. O
 * gerador do template e o leitor usam só estas definições, então mudar uma
 * coluna aqui muda os dois lados juntos.
 *
 * As abas estão na ordem de dependência: cada uma só referencia as anteriores
 * (turma aponta para unidade e série, a grade para turma, horário, disciplina
 * e professor). É também a ordem em que a importação grava.
 */
final class PlanilhaImplantacao {

    private PlanilhaImplantacao() {
    }

    /** Linhas de dados aceitas por aba (as listas suspensas cobrem até aqui). */
    static final int MAX_LINHAS = 1000;

    record Coluna(String titulo, boolean obrigatoria, String ajuda) {
        String cabecalho() {
            return obrigatoria ? titulo + " *" : titulo;
        }
    }

    record Aba(String nome, String descricao, List<Coluna> colunas) {
        int indice(String titulo) {
            for (int i = 0; i < colunas.size(); i++) {
                if (colunas.get(i).titulo().equals(titulo)) {
                    return i;
                }
            }
            throw new IllegalArgumentException("Coluna inexistente em " + nome + ": " + titulo);
        }
    }

    private static Coluna obrigatoria(String titulo, String ajuda) {
        return new Coluna(titulo, true, ajuda);
    }

    private static Coluna opcional(String titulo, String ajuda) {
        return new Coluna(titulo, false, ajuda);
    }

    static final Aba ANO_LETIVO = new Aba("Ano letivo",
            "O ano que está sendo implantado e a escala de notas da escola. Preencha só a linha 2.",
            List.of(
                    obrigatoria("Ano", "Ex.: 2027. Turmas, períodos e grade são deste ano."),
                    opcional("Nota mínima", "Ex.: 0. Deixe a escala em branco para manter a atual."),
                    opcional("Nota máxima", "Ex.: 10"),
                    opcional("Média para aprovação", "Ex.: 6"),
                    opcional("Casas decimais", "De 0 a 2. Ex.: 1 (notas como 7,5)")));

    static final Aba PERIODOS = new Aba("Períodos",
            "Bimestres, trimestres ou semestres do ano, em ordem. Substituem o calendário atual do ano.",
            List.of(
                    obrigatoria("Nome", "Ex.: 1º Bimestre (até 40 caracteres)"),
                    obrigatoria("Início", "Data no formato dd/mm/aaaa"),
                    obrigatoria("Fim", "Data no formato dd/mm/aaaa")));

    static final Aba UNIDADES = new Aba("Unidades",
            "As unidades (sedes) da escola. Com uma sede só, uma linha basta.",
            List.of(obrigatoria("Nome", "Ex.: Unidade Centro")));

    static final Aba SEGMENTOS = new Aba("Segmentos",
            "Os segmentos de ensino: Educação Infantil, Ensino Fundamental I, Ensino Médio...",
            List.of(obrigatoria("Nome", "Ex.: Ensino Fundamental II")));

    static final Aba SERIES = new Aba("Séries",
            "As séries/anos oferecidos, cada uma no seu segmento.",
            List.of(
                    obrigatoria("Nome", "Ex.: 6º Ano"),
                    obrigatoria("Segmento", "Escolha na lista (vem da aba Segmentos)")));

    static final Aba GRUPOS = new Aba("Grupos de disciplinas",
            "Agrupam disciplinas e professores (áreas do conhecimento).",
            List.of(
                    obrigatoria("Nome", "Ex.: Ciências da Natureza"),
                    opcional("Área", "Ex.: Exatas")));

    static final Aba DISCIPLINAS = new Aba("Disciplinas",
            "Uma linha por disciplina em cada série: Matemática do 6º e do 7º ano são duas linhas.",
            List.of(
                    obrigatoria("Série", "Escolha na lista (vem da aba Séries)"),
                    obrigatoria("Disciplina", "Ex.: Matemática"),
                    obrigatoria("Carga horária", "Horas no ano. Ex.: 160"),
                    obrigatoria("Grupo", "Escolha na lista (vem da aba Grupos de disciplinas)")));

    static final Aba HORARIOS = new Aba("Horários",
            "Os tempos do dia de cada segmento em cada turno: são as linhas da grade das turmas.",
            List.of(
                    obrigatoria("Segmento", "Escolha na lista (vem da aba Segmentos)"),
                    obrigatoria("Turno", "Escolha na lista"),
                    obrigatoria("Nome", "Ex.: 1º tempo. Não repita o nome no mesmo segmento e turno."),
                    obrigatoria("Início", "Hora no formato hh:mm. Ex.: 07:00"),
                    obrigatoria("Fim", "Hora no formato hh:mm. Ex.: 07:50"),
                    opcional("Tipo", "Aula ou Intervalo (recreio). Em branco: Aula.")));

    static final Aba TURMAS = new Aba("Turmas",
            "As turmas do ano. A coluna Identificação é calculada e é o que a aba Grade usa.",
            List.of(
                    obrigatoria("Unidade", "Escolha na lista (vem da aba Unidades)"),
                    obrigatoria("Série", "Escolha na lista (vem da aba Séries)"),
                    obrigatoria("Turma", "Ex.: A"),
                    obrigatoria("Turno", "Escolha na lista"),
                    opcional("Sala", "Ex.: Sala 12"),
                    obrigatoria("Vagas", "Ex.: 30"),
                    opcional("Identificação", "Calculada. Não preencha.")));

    static final Aba PROFESSORES = new Aba("Professores",
            "Cada professor recebe um e-mail para acessar o sistema (login: o e-mail; senha inicial: o CPF).",
            List.of(
                    obrigatoria("Nome", "Nome completo"),
                    obrigatoria("CPF", "Só os 11 números ou no formato 000.000.000-00"),
                    obrigatoria("E-mail", "Vira o login do professor"),
                    opcional("Data de nascimento", "dd/mm/aaaa"),
                    opcional("Telefone", "Ex.: (11) 91234-5678"),
                    opcional("Grupo de disciplinas", "Escolha na lista (vem da aba Grupos de disciplinas)")));

    static final Aba GRADE = new Aba("Grade horária",
            "Uma linha por aula semanal: a turma, o dia, o horário, a disciplina e quem dá.",
            List.of(
                    obrigatoria("Turma", "Escolha na lista (vem da coluna Identificação da aba Turmas)"),
                    obrigatoria("Dia da semana", "Escolha na lista"),
                    obrigatoria("Horário", "Nome do horário na aba Horários, do segmento e turno da turma"),
                    obrigatoria("Disciplina", "Precisa existir para a série da turma"),
                    opcional("Professor", "Nome ou CPF. Escolha na lista (vem da aba Professores)")));

    static final List<Aba> ABAS = List.of(
            ANO_LETIVO, PERIODOS, UNIDADES, SEGMENTOS, SERIES, GRUPOS, DISCIPLINAS, HORARIOS, TURMAS, PROFESSORES, GRADE);

    static final String ABA_INSTRUCOES = "Instruções";

    // ------------------------------------------------------------------ listas

    static final Map<DayOfWeek, String> DIAS = Map.of(
            DayOfWeek.MONDAY, "Segunda-feira",
            DayOfWeek.TUESDAY, "Terça-feira",
            DayOfWeek.WEDNESDAY, "Quarta-feira",
            DayOfWeek.THURSDAY, "Quinta-feira",
            DayOfWeek.FRIDAY, "Sexta-feira",
            DayOfWeek.SATURDAY, "Sábado",
            DayOfWeek.SUNDAY, "Domingo");

    static List<String> rotulosDias() {
        return Arrays.stream(DayOfWeek.values()).map(DIAS::get).toList();
    }

    static List<String> rotulosTurnos() {
        return Arrays.stream(Turno.values()).map(Turno::getTipo).toList();
    }

    /** Aceita "Segunda-feira", "segunda", "SEG", "Terca"... — as três primeiras letras decidem. */
    static DayOfWeek diaDe(String texto) {
        var chave = Chave.de(texto);
        if (chave == null || chave.length() < 3) {
            return null;
        }
        var prefixo = chave.substring(0, 3);
        for (var entrada : DIAS.entrySet()) {
            if (Chave.de(entrada.getValue()).startsWith(prefixo)) {
                return entrada.getKey();
            }
        }
        return null;
    }

    static List<String> rotulosTiposHorario() {
        return Arrays.stream(TipoHorario.values()).map(TipoHorario::getDescricao).toList();
    }

    static TipoHorario tipoHorarioDe(String texto) {
        var chave = Chave.de(texto);
        for (var tipo : TipoHorario.values()) {
            if (Chave.de(tipo.getDescricao()).equals(chave) || Chave.de(tipo.name()).equals(chave)) {
                return tipo;
            }
        }
        return null;
    }

    static Turno turnoDe(String texto) {
        var chave = Chave.de(texto);
        for (var turno : Turno.values()) {
            if (Chave.de(turno.getTipo()).equals(chave) || Chave.de(turno.name()).equals(chave)) {
                return turno;
            }
        }
        return null;
    }

    /**
     * Como a grade se refere a uma turma: "6º Ano A - Unidade Centro". Nome
     * sozinho não basta, porque toda série costuma ter uma turma "A". A aba
     * Turmas calcula o mesmo texto por fórmula (ver o gerador).
     */
    static String identificacaoTurma(String serie, String turma, String unidade) {
        return serie.trim() + " " + turma.trim() + " - " + unidade.trim();
    }
}
