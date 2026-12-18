package br.com.brain.aula;
import br.com.brain.configuracaoAcademica.AnoLetivoService;
import br.com.brain.matricula.MatriculaRepository;

import br.com.brain.aluno.Aluno;
import br.com.brain.disciplina.Disciplina;
import br.com.brain.horario.Horario;
import br.com.brain.professor.ProfessorRepository;
import br.com.brain.turma.Turma;
import br.com.brain.aula.dto.AtualizacaoAulaDto;
import br.com.brain.aula.dto.GradeHorariaTurmaDto;
import br.com.brain.enums.TipoHorario;
import br.com.brain.horario.HorarioRepository;
import br.com.brain.disciplina.DisciplinaRepository;
import br.com.brain.aula.dto.CadastroAulaDto;
import br.com.brain.aula.dto.ListagemAulaAlunoDto;
import br.com.brain.aula.dto.ListagemAulaDto;
import br.com.brain.aula.dto.ProximaAulaDto;
import br.com.brain.exception.ErrosSistema;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.Comparator;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AulaService {

    private final AulaRepository repository;
    private final ProfessorRepository professorRepository;
    private final HorarioRepository horarioRepository;
    private final DisciplinaRepository disciplinaRepository;


    private final MatriculaRepository matriculaRepository;
    private final AnoLetivoService anoLetivoService;

    @PersistenceContext
    private EntityManager em;

    @Transactional
    public Aula cadastrarAula(CadastroAulaDto dados) {

        Disciplina disciplina = exigir(Disciplina.class, dados.disciplinaId(), "Disciplina");
        Horario horario = exigir(Horario.class, dados.horarioId(), "Horário");
        Turma turma = exigir(Turma.class, dados.turmaId(), "Turma");
        var aula = new Aula();
        aula.setDisciplina(disciplina);
        aula.setHorario(horario);
        aula.setDiaSemana(dados.diaSemana());
        aula.setTurma(turma);
        if (dados.professorId() != null) {
            aula.setProfessor(professorRepository.exigirAtivo(dados.professorId()));
        }
        validarTempo(aula);
        repository.save(aula);

        return aula;
    }

    public Page<ListagemAulaDto> listar(Pageable paginacao) {
        return repository.findAll(paginacao).map(ListagemAulaDto::new);
    }

    @Transactional
    public Aula atualizar(AtualizacaoAulaDto dados, Long id) {
        var aula = repository.findById(id)
                .orElseThrow(() -> ErrosSistema.RecursoNaoEncontradoException.para("Aula", id));

        if (dados.disciplinaId() != null) {
            aula.setDisciplina(exigir(Disciplina.class, dados.disciplinaId(), "Disciplina"));
        }
        if (dados.professorId() != null) {
            aula.setProfessor(professorRepository.exigirAtivoSeMudou(dados.professorId(), aula.getProfessor()));
        }
        if (dados.horarioId() != null) {
            aula.setHorario(exigir(Horario.class, dados.horarioId(), "Horário"));
        }
        if (dados.diaSemana() != null) {
            aula.setDiaSemana(dados.diaSemana());
        }
        if (dados.turmaId() != null) {
            aula.setTurma(exigir(Turma.class, dados.turmaId(), "Turma"));
        }
        if (Boolean.TRUE.equals(dados.semProfessor())) {
            aula.setProfessor(null);
        }

        validarTempo(aula);
        repository.save(aula);

        return aula;
    }

    /**
     * Tira a aula da grade. Aula com diário lançado (chamada, anotação,
     * conteúdo ou tarefa) fica: apagar levaria o histórico junto. Para ela,
     * troque a disciplina ou o professor.
     */
    @Transactional
    public void excluir(Long id) {
        var aula = repository.findById(id)
                .orElseThrow(() -> ErrosSistema.RecursoNaoEncontradoException.para("Aula", id));
        if (repository.contarLancamentos(id) > 0) {
            throw ErrosSistema.OperacaoInvalidaException.com("Esta aula já tem diário lançado (chamada, conteúdo, "
                    + "anotação ou tarefa) e não pode ser excluída. Troque a disciplina ou o professor dela.");
        }
        repository.delete(aula);
    }

    // ------------------------------------------------------------ grade horária

    public GradeHorariaTurmaDto gradeDaTurma(Long turmaId) {
        var turma = exigir(Turma.class, turmaId, "Turma");
        var serie = turma.getSerie();
        var segmento = serie == null ? null : serie.getSegmento();
        List<Horario> horarios = segmento == null || turma.getTurno() == null
                ? List.of()
                : horarioRepository.findBySegmentoIdAndTurnoOrderByHorarioInicioAsc(segmento.getId(), turma.getTurno());
        var aulas = repository.findGradeDaTurma(turmaId).stream()
                .sorted(Comparator.comparing(Aula::getDiaSemana)
                        .thenComparing(a -> a.getHorario().getHorarioInicio()))
                .map(a -> new GradeHorariaTurmaDto.AulaDaGrade(
                        a.getId(),
                        a.getDiaSemana().name(),
                        a.getHorario().getId(),
                        a.getHorario().getNome(),
                        a.getHorario().getHorarioInicio().toString(),
                        a.getHorario().getHorarioFim().toString(),
                        a.getDisciplina().getId(),
                        a.getDisciplina().getNome(),
                        a.getProfessor() == null ? null : a.getProfessor().getId(),
                        a.getProfessor() == null ? null : a.getProfessor().getDadosPessoais().getNome()))
                .toList();
        return new GradeHorariaTurmaDto(
                turma.getId(),
                turma.getNome(),
                turma.getAnoLetivo(),
                serie == null ? null : serie.getId(),
                serie == null ? null : serie.getNome(),
                turma.getUnidade() == null ? null : turma.getUnidade().getNome(),
                turma.getTurno() == null ? null : turma.getTurno().name(),
                segmento == null ? null : segmento.getId(),
                segmento == null ? null : segmento.getNome(),
                horarios.stream()
                        .map(h -> new GradeHorariaTurmaDto.HorarioDaGrade(h.getId(), h.getNome(),
                                h.getHorarioInicio().toString(), h.getHorarioFim().toString(), h.getTipo().name()))
                        .toList(),
                aulas,
                serie == null ? List.of() : disciplinaRepository.findBySerieIdOrderByNomeAsc(serie.getId()).stream()
                        .map(d -> new GradeHorariaTurmaDto.DisciplinaDaSerie(d.getId(), d.getNome()))
                        .toList());
    }

    /**
     * Regras de um tempo da grade, no cadastro e na edição: o horário recebe
     * aula e é do segmento e turno da turma, o tempo está livre, a disciplina
     * é da série da turma e o professor não está em outra turma na mesma hora.
     */
    private void validarTempo(Aula aula) {
        var turma = aula.getTurma();
        var horario = aula.getHorario();
        if (horario.getTipo() == TipoHorario.INTERVALO) {
            throw ErrosSistema.OperacaoInvalidaException.com(
                    "O horário " + horario.getNome() + " é um intervalo e não recebe aula.");
        }
        var segmentoDaTurma = turma.getSerie() == null ? null : turma.getSerie().getSegmento();
        // Horário antigo, sem segmento ou turno, ainda é aceito: a escola o classifica depois.
        if (horario.getSegmento() != null && segmentoDaTurma != null
                && !horario.getSegmento().getId().equals(segmentoDaTurma.getId())) {
            throw ErrosSistema.OperacaoInvalidaException.com("O horário " + horario.getNome() + " é do segmento "
                    + horario.getSegmento().getNome() + ", e a turma é de " + segmentoDaTurma.getNome() + ".");
        }
        if (horario.getTurno() != null && turma.getTurno() != null && horario.getTurno() != turma.getTurno()) {
            throw ErrosSistema.OperacaoInvalidaException.com("O horário " + horario.getNome() + " é do turno "
                    + horario.getTurno().getTipo() + ", e a turma é do " + turma.getTurno().getTipo() + ".");
        }
        var disciplina = aula.getDisciplina();
        if (disciplina.getSerie() != null && turma.getSerie() != null
                && !disciplina.getSerie().getId().equals(turma.getSerie().getId())) {
            throw ErrosSistema.OperacaoInvalidaException.com("A disciplina " + disciplina.getNome() + " é da série "
                    + disciplina.getSerie().getNome() + ", e a turma é do " + turma.getSerie().getNome() + ".");
        }
        long ignorar = aula.getId() == null ? -1L : aula.getId();
        if (repository.existeOutraNoTempo(turma.getId(), aula.getDiaSemana(), horario.getId(), ignorar)) {
            throw ErrosSistema.OperacaoInvalidaException.com("A turma já tem aula neste dia e horário.");
        }
        var professor = aula.getProfessor();
        if (professor == null) {
            return;
        }
        var choques = repository.findChoquesDoProfessor(professor.getId(), turma.getAnoLetivo(),
                aula.getDiaSemana(), horario.getHorarioInicio(), horario.getHorarioFim(), ignorar);
        if (!choques.isEmpty()) {
            var outra = choques.get(0);
            var outraTurma = outra.getTurma();
            throw ErrosSistema.OperacaoInvalidaException.com(professor.getDadosPessoais().getNome()
                    + " já tem aula na turma " + (outraTurma.getSerie() == null ? "" : outraTurma.getSerie().getNome() + " ")
                    + outraTurma.getNome() + " das " + outra.getHorario().getHorarioInicio() + " às "
                    + outra.getHorario().getHorarioFim() + " neste dia.");
        }
    }

    private <T> T exigir(Class<T> tipo, Long id, String nome) {
        var entidade = em.find(tipo, id);
        if (entidade == null) {
            throw ErrosSistema.RecursoNaoEncontradoException.para(nome, id);
        }
        return entidade;
    }

    public Aula detalhar(Long id) {
        return repository.findById(id).get();
    }

    public Page<ListagemAulaDto> recuperarAulasPeloProfessorEData(Long professorId, LocalDate data,
            Pageable paginacao) {
        if (data == null) {
            throw new ErrosSistema.DataInvalidaException("Data não pode ser nula.");
        }
        var diaSemana = data.getDayOfWeek();
        return repository.findByProfessorIdAndTurmaAnoLetivoAndDiaSemana(professorId, anoLetivoService.anoEmContexto(), diaSemana, paginacao).map(ListagemAulaDto::new);
    }

    public Page<ListagemAulaAlunoDto> recuperarAulasPeloAlunoEData(Long turmaId, LocalDate data,
            Pageable paginacao) {
        if (data == null) {
            throw new ErrosSistema.DataInvalidaException("Data não pode ser nula.");
        }
        var diaSemana = data.getDayOfWeek();
        long quantidadeAlunos = matriculaRepository.countAlunosDaTurma(turmaId);
        return repository.findByTurmaIdAndDiaSemana(turmaId, diaSemana, paginacao)
                .map(aula -> new ListagemAulaAlunoDto(aula, quantidadeAlunos));
    }

    public List<Aluno> recuperarAlunos(Long id) {
        var aula = repository.findById(id)
                .orElseThrow(() -> ErrosSistema.RecursoNaoEncontradoException.para("Aula", id));
        return matriculaRepository.findAlunosDaTurma(aula.getTurma().getId());
    }

    public Disciplina recuperarDisciplina(Long aulaId) {
        var aula = repository.findById(aulaId)
                .orElseThrow(() -> ErrosSistema.RecursoNaoEncontradoException.para("Aula", aulaId));
        return aula.getDisciplina();
    }

    public List<Disciplina> recuperarDisciplinasPorProfessorEAno(Long id, Integer ano) {
        LocalDate dataInicio = LocalDate.of(ano, 1, 1);
        LocalDate dataFim = LocalDate.of(ano, 12, 31);
        return repository.findDisciplinasByProfessorIdAndData(id, dataInicio, dataFim);
    }

    public List<Aula> recuperarAulasPorProfessorEAno(Long id, Integer ano) {
        LocalDate dataInicio = LocalDate.of(ano, 1, 1);
        LocalDate dataFim = LocalDate.of(ano, 12, 31);
        return repository.findByProfessorIdAndVigenciaBetween(id, dataInicio, dataFim);
    }

    public List<ListagemAulaAlunoDto> recuperarAulasSemanalAluno(Long turmaId) {
        var diasUteis = List.of(
                DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY);
        var sort = Sort.by(Sort.Direction.ASC, "diaSemana")
                .and(Sort.by(Sort.Direction.ASC, "horario.horarioInicio"));
        long quantidadeAlunos = matriculaRepository.countAlunosDaTurma(turmaId);
        return repository.findByTurmaIdAndDiaSemanaIn(turmaId, diasUteis, sort)
                .stream()
                .map(aula -> new ListagemAulaAlunoDto(aula, quantidadeAlunos))
                .toList();
    }

    public List<ListagemAulaDto> recuperarAulasSemanalProfessor(Long professorId) {
        var diasUteis = List.of(
                DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY);
        var sort = Sort.by(Sort.Direction.ASC, "diaSemana")
                .and(Sort.by(Sort.Direction.ASC, "horario.horarioInicio"));
        return repository.findByProfessorIdAndTurmaAnoLetivoAndDiaSemanaIn(professorId, anoLetivoService.anoEmContexto(), diasUteis, sort)
                .stream()
                .map(ListagemAulaDto::new)
                .toList();
    }

    public List<Turma> recuperarTurmasPorDisciplina(Long id) {
        return repository.findTurmasByDisciplinaIdNoAno(id, anoLetivoService.anoEmContexto());
    }

    public ProximaAulaDto recuperarProximaAula(Long aulaId, LocalDate data, LocalTime horario) {
        var aula = repository.findById(aulaId)
                .orElseThrow(() -> ErrosSistema.RecursoNaoEncontradoException.para("Aula", aulaId));

        var aulasDaDisciplina = repository.findByDisciplinaIdAndTurmaId(
                aula.getDisciplina().getId(), aula.getTurma().getId());

        return aulasDaDisciplina.stream()
                .map(a -> {
                    LocalTime inicioAula = a.getHorario().getHorarioInicio();
                    boolean mesmodia = a.getDiaSemana() == data.getDayOfWeek();
                    LocalDate proximaData = (mesmodia && inicioAula.isAfter(horario))
                            ? data
                            : data.with(TemporalAdjusters.next(a.getDiaSemana()));
                    return new ProximaAulaDto(a.getId(), proximaData, inicioAula, a.getHorario().getHorarioFim());
                })
                .min(Comparator.comparing(ProximaAulaDto::data)
                        .thenComparing(ProximaAulaDto::horarioInicio))
                .orElseThrow(() -> ErrosSistema.RecursoNaoEncontradoException.para("Disciplina",
                        aula.getDisciplina().getId()));
    }
}
