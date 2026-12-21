package br.com.brain.turma;

import br.com.brain.aluno.AlunoRepository;
import br.com.brain.configuracaoAcademica.AnoLetivoService;
import br.com.brain.enums.Turno;
import br.com.brain.gradeCurricular.GradeCurricular;
import br.com.brain.matricula.EnturmacaoService;
import br.com.brain.matricula.MatriculaRepository;
import br.com.brain.serie.Serie;
import br.com.brain.turma.dto.CadastroTurmaDto;
import br.com.brain.unidade.Unidade;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TurmaServiceTest {

    @Mock
    private TurmaRepository repository;

    @Mock
    private AlunoRepository alunoRepository;

    @Mock
    private AnoLetivoService anoLetivoService;

    @Mock
    private MatriculaRepository matriculaRepository;

    @Mock
    private EnturmacaoService enturmacaoService;

    @Mock
    private EntityManager entityManager;

    @InjectMocks
    private TurmaService service;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "em", entityManager);
    }

    @Test
    void cadastraTurmaComGradeCurricular() {
        var serie = new Serie();
        var unidade = new Unidade();
        var gradeCurricular = new GradeCurricular();
        when(entityManager.find(Serie.class, 2L)).thenReturn(serie);
        when(entityManager.find(Unidade.class, 3L)).thenReturn(unidade);
        when(entityManager.find(GradeCurricular.class, 4L)).thenReturn(gradeCurricular);

        var turma = service.cadastrarTurma(
                new CadastroTurmaDto("Turma A", 3L, 2L, 2026, Turno.MATUTINO.name(), 30, "Sala 1", 4L));

        assertThat(turma.getVagas()).isEqualTo(30);
        assertThat(turma.getSala()).isEqualTo("Sala 1");
        assertThat(turma.getGradeCurricular()).isSameAs(gradeCurricular);
    }
}
