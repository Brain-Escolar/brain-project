package br.com.brain.implantacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import br.com.brain.aula.AulaRepository;
import br.com.brain.autenticacao.DadosAutenticacaoRepository;
import br.com.brain.configuracaoAcademica.PeriodoLetivoRepository;
import br.com.brain.dadosPessoais.DadosPessoais;
import br.com.brain.dadosPessoais.DadosPessoaisRepository;
import br.com.brain.enums.PerfilNome;
import br.com.brain.implantacao.dto.ResultadoImplantacaoDto.ResumoAba;
import br.com.brain.infra.email.EmailService;
import br.com.brain.professor.ProfessorRepository;
import br.com.brain.turma.TurmaRepository;
import java.io.IOException;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.transaction.annotation.Transactional;

/**
 * Importação de ponta a ponta, com banco: a planilha preenchida vira turmas,
 * grade e professores com login. Cada teste roda numa transação; o que testa o
 * e-mail pós-commit comita de verdade, por isso tudo aqui usa um ano e nomes
 * só deste teste.
 */
@SpringBootTest
@Transactional
@DisplayName("Importação da planilha de implantação (com banco)")
class ImplantacaoServiceIntegracaoTest {

    private static final int ANO = 2035;
    /** Só do teste que comita: assim o que ele deixa no banco não aparece nos outros. */
    private static final int ANO_COMITADO = 2036;

    @Autowired
    private ImplantacaoService service;
    @Autowired
    private TurmaRepository turmaRepository;
    @Autowired
    private AulaRepository aulaRepository;
    @Autowired
    private ProfessorRepository professorRepository;
    @Autowired
    private PeriodoLetivoRepository periodoLetivoRepository;
    @Autowired
    private DadosPessoaisRepository dadosPessoaisRepository;
    @Autowired
    private DadosAutenticacaoRepository loginRepository;

    @MockitoBean
    private EmailService emailService;

    private String sufixo;
    private String cpfAna;
    private String cpfBeto;

    @BeforeEach
    void prepararNomes() {
        sufixo = UUID.randomUUID().toString().substring(0, 6);
        var aleatorio = new Random();
        cpfAna = cpfValido(aleatorio);
        cpfBeto = cpfValido(aleatorio);
    }

    @Test
    @DisplayName("primeira carga: grava tudo e dá login de professor a quem é novo")
    void primeiraCarga() throws IOException {
        var resultado = service.importar(planilhaCompleta().arquivo());

        assertThat(resultado.erros()).isEmpty();
        assertThat(resultado.importado()).isTrue();
        assertThat(resultado.resumo()).contains(new ResumoAba("Turmas", 2, 0), new ResumoAba("Grade horária", 3, 0));

        assertThat(turmasDoTeste()).extracting(t -> t.getNome() + "/" + t.getTurno())
                .containsExactlyInAnyOrder("A/MATUTINO", "A/VESPERTINO");
        assertThat(aulasDoTeste()).hasSize(3);
        // Cada turma usa os horários do segmento da série dela no turno dela.
        assertThat(aulasDoTeste()).extracting(a -> a.getTurma().getTurno() + "/" + a.getHorario().getHorarioInicio())
                .containsExactlyInAnyOrder("MATUTINO/07:00", "MATUTINO/07:50", "VESPERTINO/13:50");
        assertThat(periodoLetivoRepository.findByAnoLetivoOrderBySequenciaAsc(ANO))
                .extracting(p -> p.getNome()).containsExactly("1º Semestre", "2º Semestre");

        var ana = dadosPessoaisRepository.findByCpf(cpfAna).orElseThrow();
        assertThat(professorRepository.findByDadosPessoaisIdAndAtivoTrue(ana.getId())).isPresent();
        assertThat(ana.getTelefonesNumeros()).containsExactly("(11) 98888-7777");
        var login = loginRepository.findByDadosPessoaisId(ana.getId()).orElseThrow();
        assertThat(login.getDadosPessoais().getPerfis()).extracting(p -> p.getNome()).contains(PerfilNome.PROFESSOR);
    }

    @Test
    @DisplayName("reenviar a mesma planilha não duplica nada")
    void reimportar() throws IOException {
        var planilha = planilhaCompleta();
        service.importar(planilha.arquivo());

        var segunda = service.importar(planilha.arquivo());

        assertThat(segunda.importado()).isTrue();
        assertThat(segunda.resumo()).allSatisfy(r -> assertThat(r.novos()).as(r.aba()).isZero());
        assertThat(turmasDoTeste()).hasSize(2);
        assertThat(aulasDoTeste()).hasSize(3);
    }

    @Test
    @DisplayName("o template baixado depois reflete o que foi importado")
    void templateDepoisDaImportacao() throws IOException {
        service.importar(planilhaCompleta().arquivo());

        // O template é do ano em contexto; aqui, sem o cabeçalho do seletor,
        // lemos o mesmo ano carregando o cadastro como o serviço faz.
        var validacao = service.validar(planilhaCompleta().arquivo());

        assertThat(validacao.valido()).isTrue();
        assertThat(validacao.resumo()).allSatisfy(r -> assertThat(r.novos()).as(r.aba()).isZero());
    }

    @Test
    @DisplayName("com erro, nada é gravado e ninguém recebe e-mail")
    void comErroNadaGrava() throws IOException {
        var outraPessoa = new DadosPessoais();
        outraPessoa.setNome("Outra Pessoa " + sufixo);
        outraPessoa.setCpf(cpfValido(new Random()));
        outraPessoa.setEmail("beto." + sufixo + "@escola.com");
        dadosPessoaisRepository.save(outraPessoa);

        var resultado = service.importar(planilhaCompleta().arquivo());

        assertThat(resultado.importado()).isFalse();
        assertThat(resultado.erros()).singleElement().satisfies(e -> {
            assertThat(e.aba()).isEqualTo("Professores");
            assertThat(e.linha()).isEqualTo(3);
            assertThat(e.mensagem()).contains("Outra Pessoa");
        });
        assertThat(turmasDoTeste()).isEmpty();
        assertThat(dadosPessoaisRepository.findByCpf(cpfAna)).isEmpty();
        verify(emailService, never()).enviarEmailVerificacao(anyString(), anyString(), anyString(), any(), any());
    }

    @Test
    @DisplayName("validar aponta o conflito de pessoa como erro da linha, sem estourar a transação")
    void validarConflitoDePessoa() throws IOException {
        TestTransaction.end();
        // Sem a transação do teste, como na chamada real da tela.
        var outraPessoa = new DadosPessoais();
        outraPessoa.setNome("Outra Pessoa " + sufixo);
        outraPessoa.setCpf(cpfValido(new Random()));
        outraPessoa.setEmail("beto." + sufixo + "@escola.com");
        dadosPessoaisRepository.save(outraPessoa);

        var resultado = service.validar(planilhaCompleta(ANO_COMITADO + 1).arquivo());

        assertThat(resultado.valido()).isFalse();
        assertThat(resultado.erros()).singleElement()
                .satisfies(e -> assertThat(e.mensagem()).contains("Outra Pessoa"));
    }

    @Test
    @DisplayName("o e-mail de acesso só sai depois do commit")
    void emailDepoisDoCommit() throws IOException {
        var resultado = service.importar(planilhaCompleta(ANO_COMITADO).arquivo());
        assertThat(resultado.erros()).isEmpty();
        verify(emailService, never()).enviarEmailVerificacao(anyString(), anyString(), anyString(), any(), any());

        TestTransaction.flagForCommit();
        TestTransaction.end();

        verify(emailService, times(1)).enviarEmailVerificacao(anyString(), eq("ana." + sufixo + "@escola.com"),
                eq(cpfAna), any(), any());
        verify(emailService, times(1)).enviarEmailVerificacao(anyString(), eq("beto." + sufixo + "@escola.com"),
                eq(cpfBeto), any(), any());
    }

    // --------------------------------------------------------------- auxiliares

    private String unidade() {
        return "Unidade " + sufixo;
    }

    // Lombok @Data em Turma/Unidade dá toString recursivo: as asserções
    // trabalham com nomes, nunca com a entidade inteira na mensagem de erro.
    private java.util.List<br.com.brain.turma.Turma> turmasDoTeste() {
        return turmaRepository.findDoAnoLetivoComUnidadeESerie(ANO).stream()
                .filter(t -> t.getUnidade().getNome().equals(unidade()))
                .toList();
    }

    private java.util.List<br.com.brain.aula.Aula> aulasDoTeste() {
        return aulaRepository.findTodasDoAnoLetivo(ANO).stream()
                .filter(a -> a.getTurma().getUnidade().getNome().equals(unidade()))
                .toList();
    }

    private PlanilhaDeTeste planilhaCompleta() throws IOException {
        return planilhaCompleta(ANO);
    }

    private PlanilhaDeTeste planilhaCompleta(int ano) throws IOException {
        var serie6 = "6º Ano " + sufixo;
        var serie7 = "7º Ano " + sufixo;
        var segmento = "Fundamental II " + sufixo;
        return PlanilhaDeTeste.vazia(ano)
                .preencher("Ano letivo", 1, String.valueOf(ano))
                .preencher("Períodos", 1, "1º Semestre", "01/02/" + ano, "30/06/" + ano)
                .preencher("Períodos", 2, "2º Semestre", "01/08/" + ano, "15/12/" + ano)
                .preencher("Unidades", 1, unidade())
                .preencher("Segmentos", 1, segmento)
                .preencher("Séries", 1, serie6, segmento)
                .preencher("Séries", 2, serie7, segmento)
                .preencher("Grupos de disciplinas", 1, "Exatas " + sufixo, "Exatas")
                .preencher("Disciplinas", 1, serie6, "Matemática", "200", "Exatas " + sufixo)
                .preencher("Disciplinas", 2, serie6, "Ciências", "120", "Exatas " + sufixo)
                .preencher("Disciplinas", 3, serie7, "Matemática", "200", "Exatas " + sufixo)
                .preencher("Horários", 1, segmento, "Matutino", "1º tempo " + sufixo, "07:00", "07:50")
                .preencher("Horários", 2, segmento, "Matutino", "2º tempo " + sufixo, "07:50", "08:40")
                .preencher("Horários", 3, segmento, "Matutino", "Recreio " + sufixo, "08:40", "09:00", "Intervalo")
                .preencher("Horários", 4, segmento, "Vespertino", "1º tempo " + sufixo, "13:00", "13:50")
                .preencher("Horários", 5, segmento, "Vespertino", "2º tempo " + sufixo, "13:50", "14:40")
                .preencher("Turmas", 1, unidade(), serie6, "A", "Matutino", "Sala 1", "30")
                .preencher("Turmas", 2, unidade(), serie7, "A", "Vespertino", "", "28")
                .preencher("Professores", 1, "Ana Prado " + sufixo, cpfAna, "ana." + sufixo + "@escola.com",
                        "10/05/1985", "(11) 98888-7777", "Exatas " + sufixo)
                .preencher("Professores", 2, "Beto Reis " + sufixo, cpfBeto, "beto." + sufixo + "@escola.com")
                .preencher("Grade horária", 1, serie6 + " A - " + unidade(), "Segunda-feira", "1º tempo " + sufixo,
                        "Matemática", "Ana Prado " + sufixo)
                .preencher("Grade horária", 2, serie6 + " A - " + unidade(), "Segunda-feira", "2º tempo " + sufixo,
                        "Ciências", cpfBeto)
                .preencher("Grade horária", 3, serie7 + " A - " + unidade(), "Segunda-feira", "2º tempo " + sufixo,
                        "Matemática", "");
    }

    private static String cpfValido(Random aleatorio) {
        var cpf = new StringBuilder();
        for (int i = 0; i < 9; i++) {
            cpf.append(aleatorio.nextInt(10));
        }
        for (int digito = 9; digito <= 10; digito++) {
            int soma = 0;
            for (int i = 0; i < digito; i++) {
                soma += (cpf.charAt(i) - '0') * (digito + 1 - i);
            }
            cpf.append((soma * 10) % 11 % 10);
        }
        return LeitorPlanilhaImplantacao.cpfValido(cpf.toString()) ? cpf.toString() : cpfValido(aleatorio);
    }
}
