package br.com.brain.implantacao;

import static br.com.brain.implantacao.PlanilhaImplantacao.ANO_LETIVO;
import static br.com.brain.implantacao.PlanilhaImplantacao.DISCIPLINAS;
import static br.com.brain.implantacao.PlanilhaImplantacao.GRADE;
import static br.com.brain.implantacao.PlanilhaImplantacao.GRUPOS;
import static br.com.brain.implantacao.PlanilhaImplantacao.HORARIOS;
import static br.com.brain.implantacao.PlanilhaImplantacao.MAX_LINHAS;
import static br.com.brain.implantacao.PlanilhaImplantacao.PERIODOS;
import static br.com.brain.implantacao.PlanilhaImplantacao.PROFESSORES;
import static br.com.brain.implantacao.PlanilhaImplantacao.SEGMENTOS;
import static br.com.brain.implantacao.PlanilhaImplantacao.SERIES;
import static br.com.brain.implantacao.PlanilhaImplantacao.TURMAS;
import static br.com.brain.implantacao.PlanilhaImplantacao.UNIDADES;

import br.com.brain.aula.Aula;
import br.com.brain.horario.Horario;
import br.com.brain.implantacao.PlanilhaImplantacao.Aba;
import br.com.brain.professor.Professor;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataValidation;
import org.apache.poi.ss.usermodel.DataValidationConstraint;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddressList;
import org.apache.poi.xssf.usermodel.XSSFFormulaEvaluator;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/**
 * Gera o template da planilha de implantação já preenchido com o que a escola
 * tem cadastrado. Assim o mesmo arquivo serve para a primeira carga (abas
 * vazias) e para completar depois: baixa, acrescenta linhas, envia de novo — o
 * que já existe é reconhecido e não duplica.
 */
final class GeradorTemplateImplantacao {

    private final XSSFWorkbook planilha = new XSSFWorkbook();
    private final CellStyle estiloCabecalho;
    private final CellStyle estiloTexto;
    private final CellStyle estiloData;
    private final CellStyle estiloHora;
    private final CellStyle estiloCalculado;
    private final CellStyle estiloTitulo;
    private final CellStyle estiloParagrafo;

    private GeradorTemplateImplantacao() {
        var formato = planilha.createDataFormat();

        var negrito = planilha.createFont();
        negrito.setBold(true);
        negrito.setColor(IndexedColors.WHITE.getIndex());
        estiloCabecalho = planilha.createCellStyle();
        estiloCabecalho.setFont(negrito);
        estiloCabecalho.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        estiloCabecalho.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        estiloCabecalho.setBorderBottom(BorderStyle.THIN);

        estiloTexto = planilha.createCellStyle();
        estiloTexto.setDataFormat(formato.getFormat("@"));

        estiloData = planilha.createCellStyle();
        estiloData.setDataFormat(formato.getFormat("dd/mm/yyyy"));

        estiloHora = planilha.createCellStyle();
        estiloHora.setDataFormat(formato.getFormat("hh:mm"));

        estiloCalculado = planilha.createCellStyle();
        estiloCalculado.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        estiloCalculado.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        var grande = planilha.createFont();
        grande.setBold(true);
        grande.setFontHeightInPoints((short) 14);
        estiloTitulo = planilha.createCellStyle();
        estiloTitulo.setFont(grande);

        estiloParagrafo = planilha.createCellStyle();
        estiloParagrafo.setWrapText(true);
    }

    static byte[] gerar(CadastroAtual atual) {
        var gerador = new GeradorTemplateImplantacao();
        try (var saida = new ByteArrayOutputStream(); var planilha = gerador.planilha) {
            gerador.montar(atual);
            planilha.write(saida);
            return saida.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void montar(CadastroAtual atual) {
        instrucoes(atual.ano);
        anoLetivo(atual);
        periodos(atual);
        nomesSimples(UNIDADES, atual.unidades.values().stream().map(u -> u.getNome()).toList());
        nomesSimples(SEGMENTOS, atual.segmentos.values().stream().map(s -> s.getNome()).toList());
        series(atual);
        grupos(atual);
        disciplinas(atual);
        horarios(atual);
        turmas(atual);
        professores(atual);
        grade(atual);
        listasNomeadas();
        // Calcula a Identificação das turmas já preenchidas: sem o valor em
        // cache a lista da grade abriria vazia até o Excel recalcular.
        XSSFFormulaEvaluator.evaluateAllFormulaCells(planilha);
        planilha.setForceFormulaRecalculation(true);
        planilha.setActiveSheet(0);
    }

    // --------------------------------------------------------------- instruções

    private void instrucoes(int ano) {
        Sheet folha = planilha.createSheet(PlanilhaImplantacao.ABA_INSTRUCOES);
        folha.setColumnWidth(0, 110 * 256);
        int r = 0;
        r = linha(folha, r, "Planilha de implantação — Brain", estiloTitulo);
        r = linha(folha, r, "Preencha as abas e envie o arquivo em Gestão Escolar › Implantação. "
                + "O sistema confere tudo antes de gravar e mostra, linha por linha, o que corrigir. "
                + "Nada é gravado enquanto houver erro.", estiloParagrafo);
        r++;
        r = linha(folha, r, "Como preencher", estiloTitulo);
        r = linha(folha, r, "• Colunas com * são obrigatórias. Não renomeie as abas nem mova, apague ou insira colunas.",
                estiloParagrafo);
        r = linha(folha, r, "• Preencha as abas na ordem: cada uma usa as anteriores (a turma escolhe a série "
                + "na lista que vem da aba Séries).", estiloParagrafo);
        r = linha(folha, r, "• Esta planilha já vem com o que a escola tem cadastrado em " + ano
                + ". Essas linhas são reconhecidas pelo nome e não duplicam: altere o que quiser e acrescente "
                + "o que falta.", estiloParagrafo);
        r = linha(folha, r, "• Apagar uma linha daqui NÃO apaga o registro no sistema. Exclusões são feitas nas telas.",
                estiloParagrafo);
        r = linha(folha, r, "• A aba Períodos, quando preenchida, substitui o calendário do ano inteiro.",
                estiloParagrafo);
        r = linha(folha, r, "• Professores novos recebem um e-mail de acesso (login: o e-mail; senha inicial: o CPF). "
                + "O e-mail só é enviado depois que a importação dá certo.", estiloParagrafo);
        r = linha(folha, r, "• Professor já cadastrado (mesmo CPF): a planilha só muda o grupo de disciplinas. "
                + "Nome, e-mail e outros dados pessoais são alterados na tela do professor.", estiloParagrafo);
        r = linha(folha, r, "• Na grade, cada turma tem uma aula por dia e horário: reenviar a mesma turma, dia e "
                + "horário troca a disciplina e o professor daquela aula.", estiloParagrafo);
        r = linha(folha, r, "• Os horários são de um segmento num turno. Na grade, o horário é procurado entre os "
                + "do segmento da série da turma, no turno da turma: o \"1º tempo\" do Fundamental II da manhã "
                + "e o do Médio da tarde são horários diferentes.", estiloParagrafo);
        r++;
        r = linha(folha, r, "Abas", estiloTitulo);
        for (var aba : PlanilhaImplantacao.ABAS) {
            r = linha(folha, r, aba.nome() + ": " + aba.descricao(), estiloParagrafo);
        }
        r++;
        r = linha(folha, r, "Exemplo de preenchimento", estiloTitulo);
        r = linha(folha, r, "Segmentos: Ensino Fundamental II · Séries: 6º Ano | Ensino Fundamental II · "
                + "Horários: Ensino Fundamental II | Matutino | 1º tempo | 07:00 | 07:50 · "
                + "Disciplinas: 6º Ano | Matemática | 200 | Exatas · "
                + "Turmas: Unidade Centro | 6º Ano | A | Matutino | Sala 3 | 30 · "
                + "Grade: 6º Ano A - Unidade Centro | Segunda-feira | 1º tempo | Matemática | Maria Souza",
                estiloParagrafo);
    }

    private static int linha(Sheet folha, int indice, String texto, CellStyle estilo) {
        var cel = folha.createRow(indice).createCell(0);
        cel.setCellValue(texto);
        cel.setCellStyle(estilo);
        return indice + 1;
    }

    // -------------------------------------------------------------------- abas

    private Sheet aba(Aba aba) {
        Sheet folha = planilha.createSheet(aba.nome());
        Row cabecalho = folha.createRow(0);
        var fabrica = planilha.getCreationHelper();
        var desenho = folha.createDrawingPatriarch();
        for (int i = 0; i < aba.colunas().size(); i++) {
            var coluna = aba.colunas().get(i);
            Cell cel = cabecalho.createCell(i);
            cel.setCellValue(coluna.cabecalho());
            cel.setCellStyle(estiloCabecalho);
            folha.setColumnWidth(i, Math.max(16, coluna.cabecalho().length() + 6) * 256);
            // A explicação aparece ao passar o mouse no cabeçalho.
            var ancora = fabrica.createClientAnchor();
            ancora.setCol1(i);
            ancora.setCol2(i + 3);
            ancora.setRow1(0);
            ancora.setRow2(3);
            var comentario = desenho.createCellComment(ancora);
            comentario.setString(fabrica.createRichTextString(coluna.ajuda()));
            cel.setCellComment(comentario);
        }
        folha.createFreezePane(0, 1);
        return folha;
    }

    private void estiloColuna(Sheet folha, Aba aba, String coluna, CellStyle estilo) {
        folha.setDefaultColumnStyle(aba.indice(coluna), estilo);
    }

    private Row nova(Sheet folha) {
        return folha.createRow(folha.getLastRowNum() + 1);
    }

    private void texto(Row row, Aba aba, String coluna, String valor) {
        if (valor != null) {
            var cel = row.createCell(aba.indice(coluna));
            cel.setCellValue(valor);
            cel.setCellStyle(estiloTexto);
        }
    }

    private void numero(Row row, Aba aba, String coluna, Number valor) {
        if (valor != null) {
            row.createCell(aba.indice(coluna)).setCellValue(valor.doubleValue());
        }
    }

    private void data(Row row, Aba aba, String coluna, LocalDate valor) {
        if (valor != null) {
            var cel = row.createCell(aba.indice(coluna));
            cel.setCellValue(valor);
            cel.setCellStyle(estiloData);
        }
    }

    private void hora(Row row, Aba aba, String coluna, LocalTime valor) {
        if (valor != null) {
            var cel = row.createCell(aba.indice(coluna));
            cel.setCellValue(valor.toSecondOfDay() / 86_400d);
            cel.setCellStyle(estiloHora);
        }
    }

    private void anoLetivo(CadastroAtual atual) {
        var folha = aba(ANO_LETIVO);
        var row = nova(folha);
        numero(row, ANO_LETIVO, "Ano", atual.ano);
        var escala = atual.escala;
        if (escala != null) {
            numero(row, ANO_LETIVO, "Nota mínima", escala.getValorMinimo());
            numero(row, ANO_LETIVO, "Nota máxima", escala.getValorMaximo());
            numero(row, ANO_LETIVO, "Média para aprovação", escala.getValorAprovacao());
            numero(row, ANO_LETIVO, "Casas decimais", escala.getCasasDecimais());
        }
    }

    private void periodos(CadastroAtual atual) {
        var folha = aba(PERIODOS);
        estiloColuna(folha, PERIODOS, "Início", estiloData);
        estiloColuna(folha, PERIODOS, "Fim", estiloData);
        for (var periodo : atual.periodos) {
            var row = nova(folha);
            texto(row, PERIODOS, "Nome", periodo.getNome());
            data(row, PERIODOS, "Início", periodo.getDataInicio());
            data(row, PERIODOS, "Fim", periodo.getDataFim());
        }
    }

    private void nomesSimples(Aba aba, List<String> nomes) {
        var folha = aba(aba);
        nomes.stream().sorted(String.CASE_INSENSITIVE_ORDER).forEach(nome -> texto(nova(folha), aba, "Nome", nome));
    }

    private void series(CadastroAtual atual) {
        var folha = aba(SERIES);
        validarPorLista(folha, SERIES, "Segmento", "lista_segmentos", false);
        atual.series.values().stream()
                .sorted(Comparator.comparing(s -> s.getNome(), String.CASE_INSENSITIVE_ORDER))
                .forEach(serie -> {
                    var row = nova(folha);
                    texto(row, SERIES, "Nome", serie.getNome());
                    texto(row, SERIES, "Segmento", serie.getSegmento() == null ? null : serie.getSegmento().getNome());
                });
    }

    private void grupos(CadastroAtual atual) {
        var folha = aba(GRUPOS);
        atual.grupos.values().stream()
                .sorted(Comparator.comparing(g -> g.getNome(), String.CASE_INSENSITIVE_ORDER))
                .forEach(grupo -> {
                    var row = nova(folha);
                    texto(row, GRUPOS, "Nome", grupo.getNome());
                    texto(row, GRUPOS, "Área", grupo.getArea());
                });
    }

    private void disciplinas(CadastroAtual atual) {
        var folha = aba(DISCIPLINAS);
        validarPorLista(folha, DISCIPLINAS, "Série", "lista_series", false);
        validarPorLista(folha, DISCIPLINAS, "Grupo", "lista_grupos", false);
        atual.disciplinas.values().stream()
                .sorted(Comparator.comparing((br.com.brain.disciplina.Disciplina d) -> d.getSerie().getNome())
                        .thenComparing(d -> d.getNome()))
                .forEach(disciplina -> {
                    var row = nova(folha);
                    texto(row, DISCIPLINAS, "Série", disciplina.getSerie().getNome());
                    texto(row, DISCIPLINAS, "Disciplina", disciplina.getNome());
                    numero(row, DISCIPLINAS, "Carga horária", disciplina.getCargaHoraria());
                    texto(row, DISCIPLINAS, "Grupo",
                            disciplina.getGrupo() == null ? null : disciplina.getGrupo().getNome());
                });
    }

    private void horarios(CadastroAtual atual) {
        var folha = aba(HORARIOS);
        estiloColuna(folha, HORARIOS, "Início", estiloHora);
        estiloColuna(folha, HORARIOS, "Fim", estiloHora);
        validarPorLista(folha, HORARIOS, "Segmento", "lista_segmentos", false);
        validarPorValores(folha, HORARIOS, "Turno", PlanilhaImplantacao.rotulosTurnos());
        validarPorValores(folha, HORARIOS, "Tipo", PlanilhaImplantacao.rotulosTiposHorario());
        folha.setColumnWidth(HORARIOS.indice("Segmento"), 26 * 256);
        atual.horarios.values().stream()
                .sorted(Comparator.comparing((Horario h) -> h.getSegmento().getNome(), String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(Horario::getTurno)
                        .thenComparing(Horario::getHorarioInicio, Comparator.nullsLast(Comparator.naturalOrder())))
                .forEach(horario -> {
                    var row = nova(folha);
                    texto(row, HORARIOS, "Segmento", horario.getSegmento().getNome());
                    texto(row, HORARIOS, "Turno", horario.getTurno().getTipo());
                    texto(row, HORARIOS, "Tipo", horario.getTipo() == null ? null : horario.getTipo().getDescricao());
                    texto(row, HORARIOS, "Nome", horario.getNome());
                    hora(row, HORARIOS, "Início", horario.getHorarioInicio());
                    hora(row, HORARIOS, "Fim", horario.getHorarioFim());
                });
    }

    private void turmas(CadastroAtual atual) {
        var folha = aba(TURMAS);
        validarPorLista(folha, TURMAS, "Unidade", "lista_unidades", false);
        validarPorLista(folha, TURMAS, "Série", "lista_series", false);
        validarPorValores(folha, TURMAS, "Turno", PlanilhaImplantacao.rotulosTurnos());
        folha.setColumnWidth(TURMAS.indice("Identificação"), 36 * 256);
        atual.turmas.values().forEach(turma -> {
            var row = nova(folha);
            texto(row, TURMAS, "Unidade", turma.getUnidade().getNome());
            texto(row, TURMAS, "Série", turma.getSerie().getNome());
            texto(row, TURMAS, "Turma", turma.getNome());
            texto(row, TURMAS, "Turno", turma.getTurno() == null ? null : turma.getTurno().getTipo());
            texto(row, TURMAS, "Sala", turma.getSala());
            numero(row, TURMAS, "Vagas", turma.getVagas());
        });
        // A fórmula vai em todas as linhas, para a turma digitada aparecer na
        // lista da grade sem a escola copiar nada.
        int a = TURMAS.indice("Unidade");
        int s = TURMAS.indice("Série");
        int t = TURMAS.indice("Turma");
        int id = TURMAS.indice("Identificação");
        for (int i = 1; i <= MAX_LINHAS; i++) {
            Row row = folha.getRow(i) != null ? folha.getRow(i) : folha.createRow(i);
            int n = i + 1;
            String u = ref(a, n);
            String se = ref(s, n);
            String tu = ref(t, n);
            var cel = row.createCell(id);
            cel.setCellFormula("IF(OR(" + u + "=\"\"," + se + "=\"\"," + tu + "=\"\"),\"\",TRIM(" + se + ")&\" \"&TRIM("
                    + tu + ")&\" - \"&TRIM(" + u + "))");
            cel.setCellStyle(estiloCalculado);
        }
    }

    private static String ref(int coluna, int linha) {
        return org.apache.poi.ss.util.CellReference.convertNumToColString(coluna) + linha;
    }

    private void professores(CadastroAtual atual) {
        var folha = aba(PROFESSORES);
        estiloColuna(folha, PROFESSORES, "CPF", estiloTexto);
        estiloColuna(folha, PROFESSORES, "Telefone", estiloTexto);
        estiloColuna(folha, PROFESSORES, "Data de nascimento", estiloData);
        validarPorLista(folha, PROFESSORES, "Grupo de disciplinas", "lista_grupos", false);
        folha.setColumnWidth(PROFESSORES.indice("Nome"), 36 * 256);
        folha.setColumnWidth(PROFESSORES.indice("E-mail"), 32 * 256);
        atual.professores.values().stream()
                .filter(p -> Boolean.TRUE.equals(p.getAtivo()))
                .sorted(Comparator.comparing((Professor p) -> p.getDadosPessoais().getNome(),
                        String.CASE_INSENSITIVE_ORDER))
                .forEach(professor -> {
                    var pessoa = professor.getDadosPessoais();
                    var row = nova(folha);
                    texto(row, PROFESSORES, "Nome", pessoa.getNome());
                    texto(row, PROFESSORES, "CPF", pessoa.getCpf());
                    texto(row, PROFESSORES, "E-mail", pessoa.getEmail());
                    data(row, PROFESSORES, "Data de nascimento", pessoa.getDataDeNascimento());
                    var telefones = pessoa.getTelefonesNumeros();
                    texto(row, PROFESSORES, "Telefone", telefones.isEmpty() ? null : telefones.get(0));
                    texto(row, PROFESSORES, "Grupo de disciplinas",
                            professor.getGrupoDisciplina() == null ? null : professor.getGrupoDisciplina().getNome());
                });
    }

    private void grade(CadastroAtual atual) {
        var folha = aba(GRADE);
        validarPorLista(folha, GRADE, "Turma", "lista_turmas", true);
        validarPorValores(folha, GRADE, "Dia da semana", PlanilhaImplantacao.rotulosDias());
        validarPorLista(folha, GRADE, "Horário", "lista_horarios", false);
        validarPorLista(folha, GRADE, "Disciplina", "lista_disciplinas", true);
        validarPorLista(folha, GRADE, "Professor", "lista_professores", true);
        folha.setColumnWidth(GRADE.indice("Turma"), 36 * 256);
        folha.setColumnWidth(GRADE.indice("Professor"), 36 * 256);
        atual.aulas.values().stream()
                .sorted(Comparator.comparing((Aula a) -> CadastroAtual.identificacao(a.getTurma()))
                        .thenComparing(Aula::getDiaSemana)
                        .thenComparing(a -> a.getHorario().getHorarioInicio(),
                                Comparator.nullsLast(Comparator.naturalOrder())))
                .forEach(aula -> {
                    var row = nova(folha);
                    texto(row, GRADE, "Turma", CadastroAtual.identificacao(aula.getTurma()));
                    texto(row, GRADE, "Dia da semana", PlanilhaImplantacao.DIAS.get(aula.getDiaSemana()));
                    texto(row, GRADE, "Horário", aula.getHorario().getNome());
                    texto(row, GRADE, "Disciplina", aula.getDisciplina().getNome());
                    texto(row, GRADE, "Professor",
                            aula.getProfessor() == null ? null : aula.getProfessor().getDadosPessoais().getNome());
                });
    }

    // ---------------------------------------------------------- listas suspensas

    private void listasNomeadas() {
        nomear("lista_unidades", UNIDADES, "Nome");
        nomear("lista_segmentos", SEGMENTOS, "Nome");
        nomear("lista_series", SERIES, "Nome");
        nomear("lista_grupos", GRUPOS, "Nome");
        nomear("lista_disciplinas", DISCIPLINAS, "Disciplina");
        nomear("lista_horarios", HORARIOS, "Nome");
        nomear("lista_turmas", TURMAS, "Identificação");
        nomear("lista_professores", PROFESSORES, "Nome");
    }

    private void nomear(String nome, Aba aba, String coluna) {
        var col = org.apache.poi.ss.util.CellReference.convertNumToColString(aba.indice(coluna));
        var nomeado = planilha.createName();
        nomeado.setNameName(nome);
        nomeado.setRefersToFormula("'" + aba.nome() + "'!$" + col + "$2:$" + col + "$" + (MAX_LINHAS + 1));
    }

    /**
     * Lista que vem de outra aba. Com {@code aceitaOutros}, o Excel só avisa
     * (não barra) quem digita fora da lista: na grade a escola pode citar um
     * professor pelo CPF ou uma turma já cadastrada que não está na planilha.
     */
    private void validarPorLista(Sheet folha, Aba aba, String coluna, String lista, boolean aceitaOutros) {
        var ajuda = folha.getDataValidationHelper();
        adicionarValidacao(folha, aba, coluna, ajuda.createFormulaListConstraint(lista),
                aceitaOutros ? DataValidation.ErrorStyle.WARNING : DataValidation.ErrorStyle.STOP);
    }

    private void validarPorValores(Sheet folha, Aba aba, String coluna, List<String> valores) {
        var ajuda = folha.getDataValidationHelper();
        adicionarValidacao(folha, aba, coluna, ajuda.createExplicitListConstraint(valores.toArray(String[]::new)),
                DataValidation.ErrorStyle.STOP);
    }

    private void adicionarValidacao(Sheet folha, Aba aba, String coluna, DataValidationConstraint restricao,
            int estiloErro) {
        int indice = aba.indice(coluna);
        var celulas = new CellRangeAddressList(1, MAX_LINHAS, indice, indice);
        var validacao = folha.getDataValidationHelper().createValidation(restricao, celulas);
        validacao.setErrorStyle(estiloErro);
        validacao.setShowErrorBox(true);
        validacao.createErrorBox("Valor fora da lista",
                "Escolha um valor da lista. Se faltar, inclua-o na aba de origem.");
        // No XSSF o nome engana: true é o que MOSTRA a seta da lista.
        validacao.setSuppressDropDownArrow(true);
        folha.addValidationData(validacao);
    }

}
