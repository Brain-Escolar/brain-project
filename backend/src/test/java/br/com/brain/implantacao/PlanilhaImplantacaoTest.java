package br.com.brain.implantacao;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.brain.aula.Aula;
import br.com.brain.configuracaoAcademica.AnoLetivo;
import br.com.brain.configuracaoAcademica.EscalaAvaliacao;
import br.com.brain.configuracaoAcademica.PeriodoLetivo;
import br.com.brain.dadosPessoais.DadosPessoais;
import br.com.brain.disciplina.Disciplina;
import br.com.brain.enums.TipoEscala;
import br.com.brain.enums.Turno;
import br.com.brain.grupo.GrupoDisciplina;
import br.com.brain.horario.Horario;
import br.com.brain.implantacao.dto.ResultadoImplantacaoDto.Erro;
import br.com.brain.implantacao.dto.ResultadoImplantacaoDto.ResumoAba;
import br.com.brain.professor.Professor;
import br.com.brain.segmento.Segmento;
import br.com.brain.serie.Serie;
import br.com.brain.turma.Turma;
import br.com.brain.unidade.Unidade;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Template, leitura e validação da planilha de implantação, sem banco: o
 * cadastro da escola é montado à mão em um {@link CadastroAtual}.
 */
@DisplayName("Planilha de implantação")
class PlanilhaImplantacaoTest {

    private static final int ANO = 2027;
    private static final String CPF_MARIA = "52998224725";
    private static final String CPF_JOAO = "11144477735";

    // ------------------------------------------------------------- ida e volta

    @Nested
    @DisplayName("template gerado do cadastro e lido de volta")
    class IdaEVolta {

        @Test
        @DisplayName("não tem erro e reconhece tudo como já existente")
        void nadaNovo() throws IOException {
            var atual = escolaCompleta();
            var bytes = GeradorTemplateImplantacao.gerar(atual);

            var leitura = LeitorPlanilhaImplantacao.ler(new ByteArrayInputStream(bytes));
            assertThat(leitura.erros().lista()).isEmpty();

            var validacao = ValidadorImplantacao.validar(leitura.dados(), atual, leitura.erros());
            assertThat(validacao.erros().lista()).isEmpty();
            assertThat(validacao.resumo()).allSatisfy(r -> assertThat(r.novos()).as(r.aba()).isZero());
            assertThat(validacao.resumo()).extracting(ResumoAba::existentes).contains(1, 2);
        }

        @Test
        @DisplayName("preserva valores: data, hora, CPF com zero à esquerda, turno e dia")
        void valores() throws IOException {
            var atual = escolaCompleta();
            var professor = atual.professores.get(CPF_JOAO);
            professor.getDadosPessoais().setCpf("01234567890");
            atual.professores.clear();
            atual.adicionar(professor);

            var dados = LeitorPlanilhaImplantacao.ler(
                    new ByteArrayInputStream(GeradorTemplateImplantacao.gerar(atual))).dados();

            assertThat(dados.anoLetivo().ano()).isEqualTo(ANO);
            assertThat(dados.anoLetivo().mediaAprovacao()).isEqualByComparingTo("6");
            assertThat(dados.periodos()).hasSize(2);
            assertThat(dados.periodos().get(0).inicio()).isEqualTo(LocalDate.of(ANO, 2, 1));
            assertThat(dados.horarios().get(0).inicio()).isEqualTo(LocalTime.of(7, 0));
            assertThat(dados.horarios().get(0).fim()).isEqualTo(LocalTime.of(7, 50));
            assertThat(dados.professores()).extracting(DadosImplantacao.ProfessorLinha::cpf)
                    .containsExactly("01234567890");
            assertThat(dados.turmas().get(0).turno()).isEqualTo(Turno.MATUTINO);
            assertThat(dados.aulas().get(0).dia()).isEqualTo(DayOfWeek.MONDAY);
            assertThat(dados.aulas().get(0).turma()).isEqualTo("6º Ano A - Centro");
        }

        @Test
        @DisplayName("escola vazia: as abas vêm só com o cabeçalho e o ano")
        void escolaVazia() throws IOException {
            var bytes = GeradorTemplateImplantacao.gerar(new CadastroAtual(ANO));

            var leitura = LeitorPlanilhaImplantacao.ler(new ByteArrayInputStream(bytes));

            assertThat(leitura.erros().lista()).isEmpty();
            assertThat(leitura.dados().anoLetivo().ano()).isEqualTo(ANO);
            assertThat(leitura.dados().turmas()).isEmpty();
            assertThat(leitura.dados().aulas()).isEmpty();
        }
    }

    // ------------------------------------------------------------------ leitura

    @Nested
    @DisplayName("leitura")
    class Leitura {

        @Test
        @DisplayName("aceita data e hora digitadas como texto, CPF com máscara e decimal com vírgula")
        void tolerante() throws IOException {
            var planilha = templateVazio();
            preencher(planilha, "Ano letivo", 1, "2027", "0", "10", "5,5", "1");
            preencher(planilha, "Períodos", 1, "1º Bimestre", "01/02/2027", "2027-04-30");
            preencher(planilha, "Horários", 1, "Ensino Fundamental II", "Matutino", "1º tempo", "7h", "7:50");
            preencher(planilha, "Professores", 1, "Maria Souza", "529.982.247-25", "maria@escola.com");

            var leitura = ler(planilha);

            assertThat(leitura.erros().lista()).isEmpty();
            var dados = leitura.dados();
            assertThat(dados.anoLetivo().mediaAprovacao()).isEqualByComparingTo(new BigDecimal("5.5"));
            assertThat(dados.periodos().get(0).fim()).isEqualTo(LocalDate.of(2027, 4, 30));
            assertThat(dados.horarios().get(0).inicio()).isEqualTo(LocalTime.of(7, 0));
            assertThat(dados.professores().get(0).cpf()).isEqualTo(CPF_MARIA);
        }

        @Test
        @DisplayName("aponta aba, linha e coluna de valor inválido ou obrigatório em branco")
        void errosDeFormato() throws IOException {
            var planilha = templateVazio();
            preencher(planilha, "Ano letivo", 1, "2027");
            preencher(planilha, "Períodos", 1, "1º Bimestre", "31/02/2027", "30/04/2027");
            preencher(planilha, "Turmas", 1, "Centro", "6º Ano", "A", "Madrugada", "", "trinta");
            preencher(planilha, "Professores", 1, "Maria", "123.456.789-00", "");

            var erros = ler(planilha).erros().lista();

            assertThat(erros).extracting(Erro::aba, Erro::linha).contains(
                    org.assertj.core.groups.Tuple.tuple("Períodos", 2),
                    org.assertj.core.groups.Tuple.tuple("Turmas", 2),
                    org.assertj.core.groups.Tuple.tuple("Professores", 2));
            assertThat(erros).extracting(Erro::mensagem).anySatisfy(m -> assertThat(m).contains("turno"));
            assertThat(erros).extracting(Erro::mensagem).anySatisfy(m -> assertThat(m).contains("número"));
            assertThat(erros).extracting(Erro::mensagem).anySatisfy(m -> assertThat(m).contains("CPF válido"));
            assertThat(erros).extracting(Erro::mensagem)
                    .anySatisfy(m -> assertThat(m).isEqualTo("Preencha a coluna \"E-mail\"."));
        }

        @Test
        @DisplayName("recusa planilha com colunas mexidas ou aba renomeada")
        void estruturaAlterada() throws IOException {
            var planilha = templateVazio();
            planilha.workbook().getSheet("Turmas").getRow(0).getCell(1).setCellValue("Unidade");
            planilha.workbook().setSheetName(planilha.workbook().getSheetIndex("Horários"), "Horarios");

            var erros = ler(planilha).erros().lista();

            assertThat(erros).extracting(Erro::aba).contains("Turmas", "Horários");
        }

        @Test
        @DisplayName("arquivo que não é Excel vira um erro legível")
        void naoEExcel() {
            var leitura = LeitorPlanilhaImplantacao.ler(new ByteArrayInputStream("nome;cpf".getBytes()));

            assertThat(leitura.dados()).isNull();
            assertThat(leitura.erros().lista()).singleElement()
                    .satisfies(e -> assertThat(e.mensagem()).contains(".xlsx"));
        }

        @Test
        @DisplayName("confere os dígitos do CPF")
        void cpf() {
            assertThat(LeitorPlanilhaImplantacao.cpfValido(CPF_MARIA)).isTrue();
            assertThat(LeitorPlanilhaImplantacao.cpfValido("01234567890")).isTrue();
            assertThat(LeitorPlanilhaImplantacao.cpfValido("52998224726")).isFalse();
            assertThat(LeitorPlanilhaImplantacao.cpfValido("11111111111")).isFalse();
        }
    }

    // ---------------------------------------------------------------- validação

    @Nested
    @DisplayName("validação")
    class Validacao {

        @Test
        @DisplayName("primeira carga completa numa escola vazia: tudo novo, nenhum erro")
        void primeiraCarga() throws IOException {
            var planilha = templateVazio();
            preencherEscolaPequena(planilha);

            var validacao = validar(planilha, new CadastroAtual(ANO));

            assertThat(validacao.erros().lista()).isEmpty();
            assertThat(validacao.resumo()).contains(
                    new ResumoAba("Turmas", 2, 0),
                    new ResumoAba("Professores", 2, 0),
                    new ResumoAba("Grade horária", 3, 0));
        }

        @Test
        @DisplayName("referência a algo que não está em nenhuma aba nem no cadastro")
        void referenciaInexistente() throws IOException {
            var planilha = templateVazio();
            preencherEscolaPequena(planilha);
            preencher(planilha, "Turmas", 3, "Centro", "9º Ano", "A", "Matutino", "", "30");
            preencher(planilha, "Grade horária", 4, "6º Ano A - Centro", "Terça-feira", "1º tempo", "Física", "");

            var erros = validar(planilha, new CadastroAtual(ANO)).erros().lista();

            assertThat(erros).anySatisfy(e -> {
                assertThat(e.aba()).isEqualTo("Turmas");
                assertThat(e.mensagem()).contains("\"9º Ano\"");
            });
            assertThat(erros).anySatisfy(e -> {
                assertThat(e.aba()).isEqualTo("Grade horária");
                assertThat(e.linha()).isEqualTo(5);
                assertThat(e.mensagem()).contains("Física");
            });
        }

        @Test
        @DisplayName("nome repetido com outra grafia é a mesma linha")
        void repetido() throws IOException {
            var planilha = templateVazio();
            preencher(planilha, "Ano letivo", 1, "2027");
            preencher(planilha, "Segmentos", 1, "Ensino Fundamental II");
            preencher(planilha, "Séries", 1, "6º Ano", "Ensino Fundamental II");
            preencher(planilha, "Séries", 2, " 6º  ANO ", "Ensino Fundamental II");

            var erros = validar(planilha, new CadastroAtual(ANO)).erros().lista();

            assertThat(erros).singleElement().satisfies(e -> {
                assertThat(e.linha()).isEqualTo(3);
                assertThat(e.mensagem()).isEqualTo("Repete a linha 2.");
            });
        }

        @Test
        @DisplayName("professor em duas turmas no mesmo dia e horário")
        void conflitoDeProfessor() throws IOException {
            var planilha = templateVazio();
            preencherEscolaPequena(planilha);
            preencher(planilha, "Grade horária", 4, "7º Ano A - Centro", "Segunda-feira", "1º tempo",
                    "Matemática", "Maria Souza");

            var erros = validar(planilha, new CadastroAtual(ANO)).erros().lista();

            assertThat(erros).extracting(Erro::linha).containsExactlyInAnyOrder(2, 5);
            assertThat(erros).allSatisfy(e -> assertThat(e.mensagem()).contains("já tem aula"));
        }

        @Test
        @DisplayName("conflito com uma aula já cadastrada que a planilha não cita")
        void conflitoComAulaExistente() throws IOException {
            var atual = escolaCompleta();
            var planilha = templateVazio();
            preencher(planilha, "Ano letivo", 1, "2027");
            preencher(planilha, "Turmas", 1, "Centro", "6º Ano", "B", "Matutino", "", "25");
            // João já dá Matemática no 6º A, segunda, 1º tempo.
            preencher(planilha, "Grade horária", 1, "6º Ano B - Centro", "Segunda-feira", "1º tempo",
                    "Matemática", CPF_JOAO);

            var erros = validar(planilha, atual).erros().lista();

            assertThat(erros).singleElement().satisfies(e -> {
                assertThat(e.linha()).isEqualTo(2);
                assertThat(e.mensagem()).contains("uma aula já cadastrada");
            });
        }

        @Test
        @DisplayName("reescrever o tempo de uma aula existente não é conflito")
        void trocaDeAula() throws IOException {
            var atual = escolaCompleta();
            var planilha = templateVazio();
            preencher(planilha, "Ano letivo", 1, "2027");
            preencher(planilha, "Grade horária", 1, "6º Ano A - Centro", "Segunda-feira", "1º tempo",
                    "Português", CPF_JOAO);

            var validacao = validar(planilha, atual);

            assertThat(validacao.erros().lista()).isEmpty();
            assertThat(validacao.resumo()).contains(new ResumoAba("Grade horária", 0, 1));
        }

        @Test
        @DisplayName("calendário: as mesmas regras da tela de ano letivo")
        void calendario() throws IOException {
            var planilha = templateVazio();
            preencher(planilha, "Ano letivo", 1, "2027");
            preencher(planilha, "Períodos", 1, "1º Semestre", "01/02/2027", "30/06/2027");
            preencher(planilha, "Períodos", 2, "2º Semestre", "15/06/2027", "15/12/2027");

            var erros = validar(planilha, new CadastroAtual(ANO)).erros().lista();

            assertThat(erros).singleElement().satisfies(e -> {
                assertThat(e.aba()).isEqualTo("Períodos");
                assertThat(e.mensagem()).contains("começa antes do fim do período anterior");
            });
        }

        @Test
        @DisplayName("ano encerrado não aceita implantação")
        void anoEncerrado() throws IOException {
            var atual = new CadastroAtual(ANO);
            atual.anoLetivo = new AnoLetivo();
            atual.anoLetivo.setAno(ANO);
            atual.anoLetivo.setStatus(br.com.brain.enums.StatusAnoLetivo.ENCERRADO);
            var planilha = templateVazio();
            preencher(planilha, "Ano letivo", 1, "2027");

            var erros = validar(planilha, atual).erros().lista();

            assertThat(erros).singleElement().satisfies(e -> assertThat(e.mensagem()).contains("encerrado"));
        }

        @Test
        @DisplayName("professor inativo não é recriado nem recebe aula")
        void professorInativo() throws IOException {
            var atual = escolaCompleta();
            atual.professores.get(CPF_JOAO).setAtivo(false);
            var planilha = templateVazio();
            preencher(planilha, "Ano letivo", 1, "2027");
            preencher(planilha, "Professores", 1, "João Lima", CPF_JOAO, "joao@escola.com");
            preencher(planilha, "Grade horária", 1, "6º Ano A - Centro", "Terça-feira", "1º tempo",
                    "Matemática", "João Lima");

            var erros = validar(planilha, atual).erros().lista();

            assertThat(erros).extracting(Erro::aba).containsExactly("Professores");
            assertThat(erros.get(0).mensagem()).contains("inativo");
        }

        @Test
        @DisplayName("o horário da grade é procurado no segmento e turno da turma")
        void horarioDoSegmentoETurno() throws IOException {
            var planilha = templateVazio();
            preencherEscolaPequena(planilha);
            // 7º A passa para a tarde, e o Fundamental II só tem horários de manhã.
            preencher(planilha, "Turmas", 2, "Centro", "7º Ano", "A", "Vespertino", "Sala 2", "30");

            var erros = validar(planilha, new CadastroAtual(ANO)).erros().lista();

            assertThat(erros).singleElement().satisfies(e -> {
                assertThat(e.aba()).isEqualTo("Grade horária");
                assertThat(e.linha()).isEqualTo(4);
                assertThat(e.mensagem()).contains("2º tempo", "Ensino Fundamental II – Vespertino");
            });
        }

        @Test
        @DisplayName("mesmo nome de horário em segmentos diferentes são horários diferentes")
        void mesmoNomeEmOutroSegmento() throws IOException {
            var planilha = templateVazio();
            preencherEscolaPequena(planilha);
            preencher(planilha, "Segmentos", 2, "Ensino Médio");
            preencher(planilha, "Horários", 3, "Ensino Médio", "Matutino", "1º tempo", "07:30", "08:20");

            var validacao = validar(planilha, new CadastroAtual(ANO));

            assertThat(validacao.erros().lista()).isEmpty();
            assertThat(validacao.resumo()).contains(new ResumoAba("Horários", 3, 0));
        }

        @Test
        @DisplayName("intervalo aparece na grade mas não recebe aula")
        void intervalo() throws IOException {
            var planilha = templateVazio();
            preencherEscolaPequena(planilha);
            preencher(planilha, "Horários", 3, "Ensino Fundamental II", "Matutino", "Recreio", "08:40", "09:00",
                    "Intervalo");
            preencher(planilha, "Grade horária", 4, "6º Ano A - Centro", "Segunda-feira", "Recreio", "Matemática", "");

            var erros = validar(planilha, new CadastroAtual(ANO)).erros().lista();

            assertThat(erros).singleElement().satisfies(e -> {
                assertThat(e.linha()).isEqualTo(5);
                assertThat(e.mensagem()).contains("intervalo");
            });
        }

        @Test
        @DisplayName("horários do mesmo segmento e turno não se cruzam")
        void horariosQueSeCruzam() throws IOException {
            var planilha = templateVazio();
            preencherEscolaPequena(planilha);
            preencher(planilha, "Horários", 3, "Ensino Fundamental II", "Matutino", "Extra", "08:00", "08:30");

            var erros = validar(planilha, new CadastroAtual(ANO)).erros().lista();

            assertThat(erros).isNotEmpty().allSatisfy(e -> {
                assertThat(e.aba()).isEqualTo("Horários");
                assertThat(e.mensagem()).contains("Cruza com o horário");
            });
            assertThat(erros).extracting(Erro::linha).contains(4);
        }

        @Test
        @DisplayName("professor em segmentos diferentes com horários que se cruzam")
        void conflitoEntreSegmentos() throws IOException {
            var planilha = templateVazio();
            preencherEscolaPequena(planilha);
            preencher(planilha, "Segmentos", 2, "Ensino Médio");
            preencher(planilha, "Séries", 3, "1ª Série", "Ensino Médio");
            preencher(planilha, "Disciplinas", 4, "1ª Série", "Matemática", "200", "Exatas");
            preencher(planilha, "Horários", 3, "Ensino Médio", "Matutino", "Tempo A", "07:30", "08:20");
            preencher(planilha, "Turmas", 3, "Centro", "1ª Série", "A", "Matutino", "", "40");
            // Maria dá o 1º tempo (07:00–07:50) no 6º A; o Tempo A do Médio começa às 07:30.
            preencher(planilha, "Grade horária", 4, "1ª Série A - Centro", "Segunda-feira", "Tempo A",
                    "Matemática", "Maria Souza");

            var erros = validar(planilha, new CadastroAtual(ANO)).erros().lista();

            assertThat(erros).extracting(Erro::linha).contains(2, 5);
            assertThat(erros).allSatisfy(e -> assertThat(e.mensagem()).contains("já tem aula"));
        }

        @Test
        @DisplayName("série sem segmento: a grade da turma pede o segmento")
        void serieSemSegmento() throws IOException {
            var atual = escolaCompleta();
            atual.series.values().forEach(s -> s.setSegmento(null));
            var planilha = templateVazio();
            preencher(planilha, "Ano letivo", 1, "2027");
            preencher(planilha, "Grade horária", 1, "6º Ano A - Centro", "Terça-feira", "1º tempo",
                    "Matemática", "");

            var erros = validar(planilha, atual).erros().lista();

            assertThat(erros).singleElement()
                    .satisfies(e -> assertThat(e.mensagem()).contains("não tem segmento"));
        }

        @Test
        @DisplayName("escala de notas incoerente")
        void escala() throws IOException {
            var planilha = templateVazio();
            preencher(planilha, "Ano letivo", 1, "2027", "0", "10", "11", "1");

            var erros = validar(planilha, new CadastroAtual(ANO)).erros().lista();

            assertThat(erros).singleElement()
                    .satisfies(e -> assertThat(e.mensagem()).contains("média para aprovação"));
        }
    }

    // --------------------------------------------------------------- auxiliares

    private static PlanilhaDeTeste templateVazio() throws IOException {
        return PlanilhaDeTeste.vazia(ANO);
    }

    private static void preencher(PlanilhaDeTeste planilha, String aba, int linha, String... valores) {
        planilha.preencher(aba, linha, valores);
    }

    private static LeitorPlanilhaImplantacao.Leitura ler(PlanilhaDeTeste planilha) throws IOException {
        return planilha.ler();
    }

    private static ValidadorImplantacao.Validacao validar(PlanilhaDeTeste planilha, CadastroAtual atual)
            throws IOException {
        var leitura = planilha.ler();
        return ValidadorImplantacao.validar(leitura.dados(), atual, leitura.erros());
    }

    /** Duas séries, duas turmas, dois professores e três aulas. */
    static void preencherEscolaPequena(PlanilhaDeTeste planilha) {
        preencher(planilha, "Ano letivo", 1, "2027", "0", "10", "6", "1");
        preencher(planilha, "Períodos", 1, "1º Semestre", "01/02/2027", "30/06/2027");
        preencher(planilha, "Períodos", 2, "2º Semestre", "01/08/2027", "15/12/2027");
        preencher(planilha, "Unidades", 1, "Centro");
        preencher(planilha, "Segmentos", 1, "Ensino Fundamental II");
        preencher(planilha, "Séries", 1, "6º Ano", "Ensino Fundamental II");
        preencher(planilha, "Séries", 2, "7º Ano", "Ensino Fundamental II");
        preencher(planilha, "Grupos de disciplinas", 1, "Exatas", "Ciências exatas");
        preencher(planilha, "Grupos de disciplinas", 2, "Linguagens");
        preencher(planilha, "Disciplinas", 1, "6º Ano", "Matemática", "200", "Exatas");
        preencher(planilha, "Disciplinas", 2, "6º Ano", "Português", "200", "Linguagens");
        preencher(planilha, "Disciplinas", 3, "7º Ano", "Matemática", "200", "Exatas");
        preencher(planilha, "Horários", 1, "Ensino Fundamental II", "Matutino", "1º tempo", "07:00", "07:50");
        preencher(planilha, "Horários", 2, "Ensino Fundamental II", "Matutino", "2º tempo", "07:50", "08:40");
        preencher(planilha, "Turmas", 1, "Centro", "6º Ano", "A", "Matutino", "Sala 1", "30");
        preencher(planilha, "Turmas", 2, "Centro", "7º Ano", "A", "Matutino", "Sala 2", "30");
        preencher(planilha, "Professores", 1, "Maria Souza", CPF_MARIA, "maria@escola.com");
        preencher(planilha, "Professores", 2, "João Lima", CPF_JOAO, "joao@escola.com", "", "", "Linguagens");
        preencher(planilha, "Grade horária", 1, "6º Ano A - Centro", "Segunda-feira", "1º tempo", "Matemática",
                "Maria Souza");
        preencher(planilha, "Grade horária", 2, "6º Ano A - Centro", "Segunda-feira", "2º tempo", "Português",
                "João Lima");
        preencher(planilha, "Grade horária", 3, "7º Ano A - Centro", "Segunda", "2º tempo", "Matemática",
                CPF_MARIA);
    }

    /** A escola já implantada: uma turma com uma aula do João. */
    private static CadastroAtual escolaCompleta() {
        var atual = new CadastroAtual(ANO);
        atual.anoLetivo = new AnoLetivo();
        atual.anoLetivo.setAno(ANO);
        atual.escala = new EscalaAvaliacao(TipoEscala.NUMERIC, BigDecimal.ZERO, BigDecimal.TEN,
                new BigDecimal("6.0"), 1, "Escala de 0 a 10");
        atual.periodos = List.of(
                periodo(1, "1º Semestre", LocalDate.of(ANO, 2, 1), LocalDate.of(ANO, 6, 30)),
                periodo(2, "2º Semestre", LocalDate.of(ANO, 8, 1), LocalDate.of(ANO, 12, 15)));

        var unidade = new Unidade();
        unidade.setNome("Centro");
        atual.adicionar(unidade);
        var segmento = new Segmento();
        segmento.setNome("Ensino Fundamental II");
        atual.adicionar(segmento);
        var serie = new Serie();
        serie.setNome("6º Ano");
        serie.setSegmento(segmento);
        atual.adicionar(serie);
        var grupo = new GrupoDisciplina();
        grupo.setNome("Exatas");
        atual.adicionar(grupo);
        var matematica = disciplina(serie, "Matemática", grupo);
        atual.adicionar(matematica);
        atual.adicionar(disciplina(serie, "Português", grupo));
        var horario = new Horario();
        horario.setNome("1º tempo");
        horario.setHorarioInicio(LocalTime.of(7, 0));
        horario.setHorarioFim(LocalTime.of(7, 50));
        horario.setSegmento(segmento);
        horario.setTurno(Turno.MATUTINO);
        atual.adicionar(horario);

        var turma = new Turma();
        turma.setUnidade(unidade);
        turma.setSerie(serie);
        turma.setNome("A");
        turma.setTurno(Turno.MATUTINO);
        turma.setVagas(30);
        turma.setAnoLetivo(ANO);
        atual.adicionar(turma);

        var pessoa = new DadosPessoais();
        pessoa.setNome("João Lima");
        pessoa.setCpf(CPF_JOAO);
        pessoa.setEmail("joao@escola.com");
        var professor = new Professor();
        professor.setDadosPessoais(pessoa);
        professor.setGrupoDisciplina(grupo);
        atual.adicionar(professor);

        var aula = new Aula();
        aula.setTurma(turma);
        aula.setDiaSemana(DayOfWeek.MONDAY);
        aula.setHorario(horario);
        aula.setDisciplina(matematica);
        aula.setProfessor(professor);
        atual.adicionar(aula);
        return atual;
    }

    private static Disciplina disciplina(Serie serie, String nome, GrupoDisciplina grupo) {
        var disciplina = new Disciplina();
        disciplina.setSerie(serie);
        disciplina.setNome(nome);
        disciplina.setCargaHoraria(200);
        disciplina.setGrupo(grupo);
        return disciplina;
    }

    private static PeriodoLetivo periodo(int sequencia, String nome, LocalDate inicio, LocalDate fim) {
        var periodo = new PeriodoLetivo();
        periodo.setAnoLetivo(ANO);
        periodo.setSequencia(sequencia);
        periodo.setNome(nome);
        periodo.setDataInicio(inicio);
        periodo.setDataFim(fim);
        return periodo;
    }
}
