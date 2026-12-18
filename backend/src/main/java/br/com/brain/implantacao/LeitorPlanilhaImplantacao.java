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

import br.com.brain.enums.TipoHorario;
import br.com.brain.enums.Turno;
import br.com.brain.implantacao.DadosImplantacao.AnoLetivoLinha;
import br.com.brain.implantacao.DadosImplantacao.AulaLinha;
import br.com.brain.implantacao.DadosImplantacao.DisciplinaLinha;
import br.com.brain.implantacao.DadosImplantacao.GrupoLinha;
import br.com.brain.implantacao.DadosImplantacao.HorarioLinha;
import br.com.brain.implantacao.DadosImplantacao.PeriodoLinha;
import br.com.brain.implantacao.DadosImplantacao.ProfessorLinha;
import br.com.brain.implantacao.DadosImplantacao.SegmentoLinha;
import br.com.brain.implantacao.DadosImplantacao.SerieLinha;
import br.com.brain.implantacao.DadosImplantacao.TurmaLinha;
import br.com.brain.implantacao.DadosImplantacao.UnidadeLinha;
import br.com.brain.implantacao.PlanilhaImplantacao.Aba;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.regex.Pattern;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

/**
 * Lê a planilha preenchida para {@link DadosImplantacao}. Só confere o formato
 * de cada célula (data é data, número é número, obrigatório está preenchido);
 * se as referências entre abas fecham é com o {@link ValidadorImplantacao}.
 *
 * É tolerante com o jeito como as pessoas preenchem Excel: data digitada como
 * texto ou como data, hora "7:00" ou "07h00", CPF com ou sem máscara, decimal
 * com vírgula.
 */
final class LeitorPlanilhaImplantacao {

    // STRICT: o padrão (SMART) transforma 31/02 em 28/02 sem avisar.
    private static final List<DateTimeFormatter> FORMATOS_DATA = List.of(
            DateTimeFormatter.ofPattern("d/M/uuuu").withResolverStyle(ResolverStyle.STRICT),
            DateTimeFormatter.ofPattern("d-M-uuuu").withResolverStyle(ResolverStyle.STRICT),
            DateTimeFormatter.ISO_LOCAL_DATE);
    private static final Pattern HORA = Pattern.compile("(\\d{1,2})\\s*[:hH]\\s*(\\d{2})?\\s*(?:min)?");

    record Leitura(DadosImplantacao dados, ErrosImplantacao erros) {
    }

    private final ErrosImplantacao erros = new ErrosImplantacao();

    private LeitorPlanilhaImplantacao() {
    }

    static Leitura ler(InputStream arquivo) {
        var leitor = new LeitorPlanilhaImplantacao();
        try (Workbook planilha = WorkbookFactory.create(arquivo)) {
            return new Leitura(leitor.ler(planilha), leitor.erros);
        } catch (IOException | RuntimeException e) {
            // POI não diz de forma amigável que não é Excel; para quem envia, o
            // problema é sempre o mesmo.
            leitor.erros.naAba("Arquivo",
                    "Não foi possível ler o arquivo. Envie a planilha no formato .xlsx, baixada do sistema.");
            return new Leitura(null, leitor.erros);
        }
    }

    private DadosImplantacao ler(Workbook planilha) {
        var anos = lerAba(planilha, ANO_LETIVO, l -> new AnoLetivoLinha(l.numero,
                l.inteiro("Ano"), l.decimal("Nota mínima"), l.decimal("Nota máxima"),
                l.decimal("Média para aprovação"), l.inteiro("Casas decimais")));
        if (anos.size() > 1) {
            erros.naAba(ANO_LETIVO.nome(), "Preencha só uma linha: a planilha implanta um ano de cada vez.");
        }
        return new DadosImplantacao(
                anos.isEmpty() ? null : anos.get(0),
                lerAba(planilha, PERIODOS, l -> new PeriodoLinha(l.numero,
                        l.texto("Nome"), l.data("Início"), l.data("Fim"))),
                lerAba(planilha, UNIDADES, l -> new UnidadeLinha(l.numero, l.texto("Nome"))),
                lerAba(planilha, SEGMENTOS, l -> new SegmentoLinha(l.numero, l.texto("Nome"))),
                lerAba(planilha, SERIES, l -> new SerieLinha(l.numero, l.texto("Nome"), l.texto("Segmento"))),
                lerAba(planilha, GRUPOS, l -> new GrupoLinha(l.numero, l.texto("Nome"), l.texto("Área"))),
                lerAba(planilha, DISCIPLINAS, l -> new DisciplinaLinha(l.numero,
                        l.texto("Série"), l.texto("Disciplina"), l.inteiro("Carga horária"), l.texto("Grupo"))),
                lerAba(planilha, HORARIOS, l -> new HorarioLinha(l.numero,
                        l.texto("Segmento"), l.turno("Turno"), l.texto("Nome"), l.hora("Início"), l.hora("Fim"),
                        l.tipoHorario("Tipo"))),
                lerAba(planilha, TURMAS, l -> new TurmaLinha(l.numero,
                        l.texto("Unidade"), l.texto("Série"), l.texto("Turma"), l.turno("Turno"),
                        l.texto("Sala"), l.inteiro("Vagas"))),
                lerAba(planilha, PROFESSORES, l -> new ProfessorLinha(l.numero,
                        l.texto("Nome"), l.cpf("CPF"), l.texto("E-mail"), l.data("Data de nascimento"),
                        l.texto("Telefone"), l.texto("Grupo de disciplinas"))),
                lerAba(planilha, GRADE, l -> new AulaLinha(l.numero,
                        l.texto("Turma"), l.dia("Dia da semana"), l.texto("Horário"), l.texto("Disciplina"),
                        l.texto("Professor"))));
    }

    private <T> List<T> lerAba(Workbook planilha, Aba aba, Function<Linha, T> conversor) {
        List<T> linhas = new ArrayList<>();
        Sheet folha = planilha.getSheet(aba.nome());
        if (folha == null) {
            erros.naAba(aba.nome(), "A aba \"" + aba.nome()
                    + "\" não foi encontrada. Baixe o modelo de novo e não renomeie as abas.");
            return linhas;
        }
        if (!cabecalhoConfere(folha, aba)) {
            erros.naAba(aba.nome(), "As colunas da aba foram alteradas. Baixe o modelo de novo e "
                    + "preencha sem mover, apagar ou inserir colunas.");
            return linhas;
        }
        for (int i = 1; i <= folha.getLastRowNum(); i++) {
            var linha = new Linha(aba, folha.getRow(i), i + 1);
            if (linha.vazia()) {
                continue;
            }
            if (linhas.size() >= PlanilhaImplantacao.MAX_LINHAS) {
                erros.naAba(aba.nome(), "A aba passa de " + PlanilhaImplantacao.MAX_LINHAS
                        + " linhas. Divida a importação em mais de um envio.");
                break;
            }
            linhas.add(conversor.apply(linha));
        }
        return linhas;
    }

    private static boolean cabecalhoConfere(Sheet folha, Aba aba) {
        Row cabecalho = folha.getRow(0);
        if (cabecalho == null) {
            return false;
        }
        for (int i = 0; i < aba.colunas().size(); i++) {
            var lido = textoBruto(cabecalho.getCell(i));
            var esperado = aba.colunas().get(i).titulo();
            if (lido == null || !Chave.de(lido.replace("*", "")).equals(Chave.de(esperado))) {
                return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ células

    /** Uma linha de dados de uma aba; cada leitura registra o próprio erro e devolve nulo. */
    private final class Linha {
        private final Aba aba;
        private final Row row;
        private final int numero;

        Linha(Aba aba, Row row, int numero) {
            this.aba = aba;
            this.row = row;
            this.numero = numero;
        }

        /** Vazia nas colunas que a escola preenche (a Identificação das turmas é fórmula). */
        boolean vazia() {
            if (row == null) {
                return true;
            }
            for (int i = 0; i < aba.colunas().size(); i++) {
                if (!aba.colunas().get(i).titulo().equals("Identificação") && textoBruto(row.getCell(i)) != null) {
                    return false;
                }
            }
            return true;
        }

        private Cell celula(String coluna) {
            return row.getCell(aba.indice(coluna));
        }

        private boolean faltando(String coluna, Object valor) {
            boolean obrigatoria = aba.colunas().get(aba.indice(coluna)).obrigatoria();
            if (valor == null && obrigatoria && textoBruto(celula(coluna)) == null) {
                erros.naLinha(aba, numero, "Preencha a coluna \"" + coluna + "\".");
                return true;
            }
            return false;
        }

        private void invalido(String coluna, String esperado) {
            erros.naLinha(aba, numero, "\"" + textoBruto(celula(coluna)) + "\" na coluna \"" + coluna
                    + "\" não é " + esperado + ".");
        }

        String texto(String coluna) {
            var valor = textoBruto(celula(coluna));
            faltando(coluna, valor);
            return valor;
        }

        BigDecimal decimal(String coluna) {
            var cel = celula(coluna);
            BigDecimal valor = null;
            if (cel != null && tipo(cel) == CellType.NUMERIC) {
                valor = BigDecimal.valueOf(cel.getNumericCellValue()).stripTrailingZeros();
            } else {
                var texto = textoBruto(cel);
                if (texto != null) {
                    try {
                        valor = new BigDecimal(texto.replace(" ", "").replace(",", "."));
                    } catch (NumberFormatException e) {
                        invalido(coluna, "um número");
                        return null;
                    }
                }
            }
            faltando(coluna, valor);
            return valor;
        }

        Integer inteiro(String coluna) {
            var cel = celula(coluna);
            if (textoBruto(cel) == null) {
                faltando(coluna, null);
                return null;
            }
            var valor = decimal(coluna);
            if (valor == null) {
                return null;
            }
            try {
                return valor.intValueExact();
            } catch (ArithmeticException e) {
                invalido(coluna, "um número inteiro");
                return null;
            }
        }

        LocalDate data(String coluna) {
            var cel = celula(coluna);
            LocalDate valor = null;
            if (cel != null && tipo(cel) == CellType.NUMERIC) {
                valor = DateUtil.getLocalDateTime(cel.getNumericCellValue()).toLocalDate();
            } else {
                var texto = textoBruto(cel);
                if (texto != null) {
                    valor = dataDeTexto(texto);
                    if (valor == null) {
                        invalido(coluna, "uma data no formato dd/mm/aaaa");
                        return null;
                    }
                }
            }
            faltando(coluna, valor);
            return valor;
        }

        LocalTime hora(String coluna) {
            var cel = celula(coluna);
            LocalTime valor = null;
            if (cel != null && tipo(cel) == CellType.NUMERIC) {
                // Hora no Excel é fração do dia (0,5 = 12:00).
                long segundos = Math.round(cel.getNumericCellValue() * 86_400) % 86_400;
                valor = LocalTime.ofSecondOfDay(segundos);
            } else {
                var texto = textoBruto(cel);
                if (texto != null) {
                    var m = HORA.matcher(texto);
                    int h = m.matches() ? Integer.parseInt(m.group(1)) : -1;
                    int min = m.matches() && m.group(2) != null ? Integer.parseInt(m.group(2)) : 0;
                    if (h < 0 || h > 23 || min > 59) {
                        invalido(coluna, "uma hora no formato hh:mm");
                        return null;
                    }
                    valor = LocalTime.of(h, min);
                }
            }
            faltando(coluna, valor);
            return valor;
        }

        /** Só os dígitos. Célula numérica perde o zero à esquerda: ele volta aqui. */
        String cpf(String coluna) {
            var cel = celula(coluna);
            String valor;
            if (cel != null && tipo(cel) == CellType.NUMERIC) {
                valor = String.format("%011d", (long) cel.getNumericCellValue());
            } else {
                var texto = textoBruto(cel);
                valor = texto == null ? null : texto.replaceAll("\\D", "");
            }
            if (faltando(coluna, valor)) {
                return null;
            }
            if (valor != null && !cpfValido(valor)) {
                invalido(coluna, "um CPF válido");
                return null;
            }
            return valor;
        }

        Turno turno(String coluna) {
            var texto = texto(coluna);
            if (texto == null) {
                return null;
            }
            var turno = PlanilhaImplantacao.turnoDe(texto);
            if (turno == null) {
                invalido(coluna, "um turno (" + String.join(", ", PlanilhaImplantacao.rotulosTurnos()) + ")");
            }
            return turno;
        }

        TipoHorario tipoHorario(String coluna) {
            var texto = texto(coluna);
            if (texto == null) {
                return null;
            }
            var tipo = PlanilhaImplantacao.tipoHorarioDe(texto);
            if (tipo == null) {
                invalido(coluna, "um tipo de horário (" + String.join(", ", PlanilhaImplantacao.rotulosTiposHorario())
                        + ")");
            }
            return tipo;
        }

        DayOfWeek dia(String coluna) {
            var texto = texto(coluna);
            if (texto == null) {
                return null;
            }
            var dia = PlanilhaImplantacao.diaDe(texto);
            if (dia == null) {
                invalido(coluna, "um dia da semana");
            }
            return dia;
        }
    }

    // ----------------------------------------------------------------- auxiliares

    private static CellType tipo(Cell cel) {
        return cel.getCellType() == CellType.FORMULA ? cel.getCachedFormulaResultType() : cel.getCellType();
    }

    /** Texto da célula, aparado; nulo se vazia. Número inteiro sai sem ",0". */
    static String textoBruto(Cell cel) {
        if (cel == null) {
            return null;
        }
        String valor = switch (tipo(cel)) {
            case STRING -> cel.getStringCellValue();
            case NUMERIC -> BigDecimal.valueOf(cel.getNumericCellValue()).stripTrailingZeros().toPlainString();
            case BOOLEAN -> String.valueOf(cel.getBooleanCellValue());
            default -> null;
        };
        if (valor == null) {
            return null;
        }
        // Espaço não separável vem de copiar e colar da web.
        valor = valor.replace(' ', ' ').trim();
        return valor.isEmpty() ? null : valor;
    }

    static LocalDate dataDeTexto(String texto) {
        for (var formato : FORMATOS_DATA) {
            try {
                return LocalDate.parse(texto.trim(), formato);
            } catch (DateTimeParseException e) {
                // tenta o próximo
            }
        }
        return null;
    }

    static boolean cpfValido(String cpf) {
        if (cpf == null || !cpf.matches("\\d{11}") || cpf.chars().distinct().count() == 1) {
            return false;
        }
        for (int digito = 9; digito <= 10; digito++) {
            int soma = 0;
            for (int i = 0; i < digito; i++) {
                soma += (cpf.charAt(i) - '0') * (digito + 1 - i);
            }
            int esperado = (soma * 10) % 11 % 10;
            if (esperado != cpf.charAt(digito) - '0') {
                return false;
            }
        }
        return true;
    }
}
