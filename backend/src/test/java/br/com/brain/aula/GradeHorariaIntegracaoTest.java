package br.com.brain.aula;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.brain.aula.dto.AtualizacaoAulaDto;
import br.com.brain.aula.dto.CadastroAulaDto;
import br.com.brain.configuracaoAcademica.AnoLetivoService;
import br.com.brain.dadosPessoais.DadosPessoais;
import br.com.brain.disciplina.Disciplina;
import br.com.brain.enums.TipoHorario;
import br.com.brain.enums.Turno;
import br.com.brain.exception.ErrosSistema;
import br.com.brain.grupo.GrupoDisciplina;
import br.com.brain.horario.Horario;
import br.com.brain.horario.HorarioService;
import br.com.brain.horario.dto.CadastroHorarioDto;
import br.com.brain.professor.Professor;
import br.com.brain.segmento.Segmento;
import br.com.brain.serie.Serie;
import br.com.brain.turma.Turma;
import br.com.brain.unidade.Unidade;
import jakarta.persistence.EntityManager;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * Grade horária por segmento e turno: o que a grade da turma mostra e as
 * regras ao marcar uma aula num tempo dela.
 */
@SpringBootTest
@Transactional
@DisplayName("Grade horária da turma")
class GradeHorariaIntegracaoTest {

    private static final int ANO = 2037;

    @Autowired
    private AulaService aulaService;
    @Autowired
    private HorarioService horarioService;
    @Autowired
    private AnoLetivoService anoLetivoService;
    @Autowired
    private EntityManager em;

    private String sufixo;
    private Segmento fundamental;
    private Segmento medio;
    private Turma sextoManha;
    private Turma primeiraManha;
    private Horario primeiroTempo;
    private Horario segundoTempo;
    private Horario recreio;
    private Horario primeiroTempoTarde;
    private Horario tempoMedio;
    private GrupoDisciplina exatas;
    private Disciplina matematica6;
    private Disciplina matematica1;
    private Professor maria;

    @BeforeEach
    void montarEscola() {
        sufixo = UUID.randomUUID().toString().substring(0, 6);
        anoLetivoService.garantir(ANO);
        fundamental = segmento("Fundamental II " + sufixo);
        medio = segmento("Médio " + sufixo);
        var unidade = new Unidade();
        unidade.setNome("Unidade " + sufixo);
        em.persist(unidade);
        var sexto = serie("6º Ano " + sufixo, fundamental);
        var primeira = serie("1ª Série " + sufixo, medio);
        sextoManha = turma(unidade, sexto, Turno.MATUTINO);
        primeiraManha = turma(unidade, primeira, Turno.MATUTINO);

        primeiroTempo = horario(fundamental, Turno.MATUTINO, "1º tempo", 7, 0, 7, 50, TipoHorario.AULA);
        segundoTempo = horario(fundamental, Turno.MATUTINO, "2º tempo", 7, 50, 8, 40, TipoHorario.AULA);
        recreio = horario(fundamental, Turno.MATUTINO, "Recreio", 8, 40, 9, 0, TipoHorario.INTERVALO);
        primeiroTempoTarde = horario(fundamental, Turno.VESPERTINO, "1º tempo", 13, 0, 13, 50, TipoHorario.AULA);
        tempoMedio = horario(medio, Turno.MATUTINO, "1º tempo", 7, 30, 8, 20, TipoHorario.AULA);

        exatas = new GrupoDisciplina();
        exatas.setNome("Exatas " + sufixo);
        exatas.setArea("Exatas");
        em.persist(exatas);
        matematica6 = disciplina(sexto);
        matematica1 = disciplina(primeira);
        maria = professor("Maria Souza " + sufixo);
        em.flush();
    }

    @Test
    @DisplayName("mostra os horários do segmento e turno da turma, em ordem, com as aulas marcadas")
    void grade() {
        aulaService.cadastrarAula(new CadastroAulaDto(matematica6.getId(), sextoManha.getId(), maria.getId(),
                DayOfWeek.MONDAY, segundoTempo.getId()));

        var grade = aulaService.gradeDaTurma(sextoManha.getId());

        assertThat(grade.segmento()).isEqualTo(fundamental.getNome());
        assertThat(grade.turno()).isEqualTo("MATUTINO");
        assertThat(grade.horarios()).extracting(h -> h.nome() + "/" + h.tipo())
                .containsExactly("1º tempo/AULA", "2º tempo/AULA", "Recreio/INTERVALO");
        assertThat(grade.aulas()).singleElement().satisfies(a -> {
            assertThat(a.diaSemana()).isEqualTo("MONDAY");
            assertThat(a.horarioId()).isEqualTo(segundoTempo.getId());
            assertThat(a.professor()).isEqualTo(maria.getDadosPessoais().getNome());
        });
    }

    @Test
    @DisplayName("série sem segmento: a grade vem sem horários")
    void serieSemSegmento() {
        sextoManha.getSerie().setSegmento(null);

        var grade = aulaService.gradeDaTurma(sextoManha.getId());

        assertThat(grade.segmentoId()).isNull();
        assertThat(grade.horarios()).isEmpty();
    }

    @Test
    @DisplayName("intervalo não recebe aula")
    void intervalo() {
        assertThatThrownBy(() -> aulaService.cadastrarAula(new CadastroAulaDto(matematica6.getId(),
                sextoManha.getId(), null, DayOfWeek.MONDAY, recreio.getId())))
                .isInstanceOf(ErrosSistema.OperacaoInvalidaException.class)
                .hasMessageContaining("intervalo");
    }

    @Test
    @DisplayName("horário de outro turno ou de outro segmento não serve à turma")
    void horarioDeOutraGrade() {
        assertThatThrownBy(() -> aulaService.cadastrarAula(new CadastroAulaDto(matematica6.getId(),
                sextoManha.getId(), null, DayOfWeek.MONDAY, primeiroTempoTarde.getId())))
                .hasMessageContaining("turno");
        assertThatThrownBy(() -> aulaService.cadastrarAula(new CadastroAulaDto(matematica6.getId(),
                sextoManha.getId(), null, DayOfWeek.MONDAY, tempoMedio.getId())))
                .hasMessageContaining("segmento");
    }

    @Test
    @DisplayName("disciplina de outra série não entra na turma")
    void disciplinaDeOutraSerie() {
        assertThatThrownBy(() -> aulaService.cadastrarAula(new CadastroAulaDto(matematica1.getId(),
                sextoManha.getId(), null, DayOfWeek.MONDAY, primeiroTempo.getId())))
                .hasMessageContaining("série");
    }

    @Test
    @DisplayName("um tempo da turma tem uma aula só")
    void tempoOcupado() {
        aulaService.cadastrarAula(new CadastroAulaDto(matematica6.getId(), sextoManha.getId(), null,
                DayOfWeek.MONDAY, primeiroTempo.getId()));
        em.flush();

        assertThatThrownBy(() -> aulaService.cadastrarAula(new CadastroAulaDto(matematica6.getId(),
                sextoManha.getId(), null, DayOfWeek.MONDAY, primeiroTempo.getId())))
                .hasMessageContaining("já tem aula neste dia e horário");
    }

    @Test
    @DisplayName("professor não fica em duas turmas ao mesmo tempo, mesmo com horários de segmentos diferentes")
    void choqueDeProfessorEntreSegmentos() {
        aulaService.cadastrarAula(new CadastroAulaDto(matematica6.getId(), sextoManha.getId(), maria.getId(),
                DayOfWeek.MONDAY, primeiroTempo.getId()));
        em.flush();

        // 1º tempo do Médio (07:30–08:20) cruza com o do Fundamental (07:00–07:50).
        assertThatThrownBy(() -> aulaService.cadastrarAula(new CadastroAulaDto(matematica1.getId(),
                primeiraManha.getId(), maria.getId(), DayOfWeek.MONDAY, tempoMedio.getId())))
                .hasMessageContaining(maria.getDadosPessoais().getNome())
                .hasMessageContaining("07:00");

        // Em outro dia, pode.
        var terca = aulaService.cadastrarAula(new CadastroAulaDto(matematica1.getId(), primeiraManha.getId(),
                maria.getId(), DayOfWeek.TUESDAY, tempoMedio.getId()));
        assertThat(terca.getId()).isNotNull();
    }

    @Test
    @DisplayName("editar a aula para tirar o professor e excluir quando não há diário")
    void editarEExcluir() {
        var aula = aulaService.cadastrarAula(new CadastroAulaDto(matematica6.getId(), sextoManha.getId(),
                maria.getId(), DayOfWeek.MONDAY, primeiroTempo.getId()));
        em.flush();

        // Editar a própria aula não é choque com ela mesma.
        aulaService.atualizar(new AtualizacaoAulaDto(null, null, null, null, null, true), aula.getId());
        assertThat(aula.getProfessor()).isNull();

        aulaService.excluir(aula.getId());
        em.flush();
        assertThat(aulaService.gradeDaTurma(sextoManha.getId()).aulas()).isEmpty();
    }

    @Test
    @DisplayName("horários do mesmo segmento e turno não se sobrepõem nem repetem o nome")
    void cadastroDeHorario() {
        assertThatThrownBy(() -> horarioService.cadastrarHorario(new CadastroHorarioDto("Extra", "08:00", "08:30",
                fundamental.getId(), Turno.MATUTINO, null)))
                .hasMessageContaining("sobrepõe");
        assertThatThrownBy(() -> horarioService.cadastrarHorario(new CadastroHorarioDto("1º tempo", "09:00",
                "09:50", fundamental.getId(), Turno.MATUTINO, null)))
                .hasMessageContaining("Já existe");

        // O mesmo nome e hora em outro turno é outro horário.
        var noturno = horarioService.cadastrarHorario(new CadastroHorarioDto("1º tempo", "07:00", "07:50",
                fundamental.getId(), Turno.NOTURNO, null));
        assertThat(noturno.getTipo()).isEqualTo(TipoHorario.AULA);
    }

    // --------------------------------------------------------------- auxiliares

    private Segmento segmento(String nome) {
        var segmento = new Segmento();
        segmento.setNome(nome);
        em.persist(segmento);
        return segmento;
    }

    private Serie serie(String nome, Segmento segmento) {
        var serie = new Serie();
        serie.setNome(nome);
        serie.setSegmento(segmento);
        em.persist(serie);
        return serie;
    }

    private Turma turma(Unidade unidade, Serie serie, Turno turno) {
        var turma = new Turma();
        turma.setUnidade(unidade);
        turma.setSerie(serie);
        turma.setNome("A");
        turma.setTurno(turno);
        turma.setVagas(30);
        turma.setAnoLetivo(ANO);
        em.persist(turma);
        return turma;
    }

    private Horario horario(Segmento segmento, Turno turno, String nome, int h1, int m1, int h2, int m2,
            TipoHorario tipo) {
        var horario = new Horario();
        horario.setSegmento(segmento);
        horario.setTurno(turno);
        horario.setNome(nome);
        horario.setHorarioInicio(LocalTime.of(h1, m1));
        horario.setHorarioFim(LocalTime.of(h2, m2));
        horario.setTipo(tipo);
        em.persist(horario);
        return horario;
    }

    private Disciplina disciplina(Serie serie) {
        var disciplina = new Disciplina();
        disciplina.setSerie(serie);
        disciplina.setGrupo(exatas);
        disciplina.setNome("Matemática");
        disciplina.setCargaHoraria(200);
        em.persist(disciplina);
        return disciplina;
    }

    private Professor professor(String nome) {
        var pessoa = new DadosPessoais();
        pessoa.setNome(nome);
        pessoa.setEmail("prof." + sufixo + "@escola.com");
        em.persist(pessoa);
        var professor = new Professor();
        professor.setDadosPessoais(pessoa);
        em.persist(professor);
        return professor;
    }
}
