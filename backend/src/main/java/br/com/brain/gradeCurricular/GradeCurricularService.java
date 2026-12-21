package br.com.brain.gradeCurricular;

import br.com.brain.disciplina.Disciplina;
import br.com.brain.disciplinaGrade.DisciplinaGrade;
import br.com.brain.disciplinaGrade.DisciplinaGradeId;
import br.com.brain.disciplinaGrade.DisciplinaGradeRepository;
import br.com.brain.gradeCurricular.dto.AtualizacaoGradeCurricularDto;
import br.com.brain.gradeCurricular.dto.CadastroDisciplinaGradeDto;
import br.com.brain.gradeCurricular.dto.CadastroGradeCurricularDto;
import br.com.brain.gradeCurricular.dto.DetalheGradeCurricularDto;
import br.com.brain.gradeCurricular.dto.ListagemGradeCurricularDto;
import br.com.brain.exception.ErrosSistema;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GradeCurricularService {

    private final DisciplinaGradeRepository disciplinaGradeRepository;
    private final GradeCurricularRepository repository;

    @PersistenceContext
    private EntityManager em;

    @Transactional
    public GradeCurricular cadastrarGradeCurricular(CadastroGradeCurricularDto dados) {

        var gradeCurricular = new GradeCurricular();
        gradeCurricular.setNome(dados.nome());
        gradeCurricular.setVersao(dados.versao());
        gradeCurricular.setAtivo(dados.ativo() != null ? dados.ativo() : true);

        repository.save(gradeCurricular);

        if (dados.disciplinaIds() != null && !dados.disciplinaIds().isEmpty()) {
            dados.disciplinaIds().forEach(disciplinaId -> {
                var disciplina = em.find(Disciplina.class, disciplinaId);
                if (disciplina != null) {
                    var disciplinaGrade = new DisciplinaGrade();
            disciplinaGrade.setId(new DisciplinaGradeId(gradeCurricular, disciplina));
                    disciplinaGrade.setId(new DisciplinaGradeId(gradeCurricular, disciplina));
                    disciplinaGrade.setDisciplina(disciplina);
                    disciplinaGrade.setGradeCurricular(gradeCurricular);
                    disciplinaGrade.setCargaHoraria(0);
                    disciplinaGrade.setObrigatoria(false);
                    disciplinaGradeRepository.save(disciplinaGrade);
                }
            });
        }

        return gradeCurricular;
    }

    public Page<ListagemGradeCurricularDto> listar(Pageable paginacao) {
        return repository.findAll(paginacao).map(ListagemGradeCurricularDto::new);
    }

    @Transactional
    public GradeCurricular atualizar(Long id, AtualizacaoGradeCurricularDto dados) {
        var gradeCurricular = repository
                .findById(id)
                .orElseThrow(
                        () -> ErrosSistema.RecursoNaoEncontradoException.para("GradeCurricular", id));

        if (dados.nome() != null) {
            gradeCurricular.setNome(dados.nome());
        }
        repository.save(gradeCurricular);

        return gradeCurricular;
    }

    @Transactional
    public GradeCurricular desativar(Long id) {
        var gradeCurricular = repository
                .findById(id)
                .orElseThrow(
                        () -> ErrosSistema.RecursoNaoEncontradoException.para("GradeCurricular", id));
        gradeCurricular.setAtivo(false);
        repository.save(gradeCurricular);
        return gradeCurricular;
    }

    public GradeCurricular detalhar(Long id) {
        return repository
                .findById(id)
                .orElseThrow(() -> ErrosSistema.RecursoNaoEncontradoException.para("GradeCurricular", id));
    }

    public DetalheGradeCurricularDto detalharComDisciplinas(Long id) {
        var gradeCurricular = detalhar(id);
        var disciplinas = disciplinaGradeRepository.findDetalhesByGradeCurricularId(id).stream()
                .map(vinculo -> new DetalheGradeCurricularDto.DisciplinaDto(
                        vinculo.getDisciplina().getId(),
                        vinculo.getDisciplina().getNome(),
                        vinculo.getCargaHoraria(),
                        vinculo.getObrigatoria()))
                .toList();

        return new DetalheGradeCurricularDto(
                gradeCurricular.getId(),
                gradeCurricular.getNome(),
                gradeCurricular.getVersao(),
                gradeCurricular.getAtivo(),
                disciplinas);
    }

    public GradeCurricular adicionarDisciplinas(CadastroDisciplinaGradeDto dados) {
        var gradeCurricular = repository
                .findById(dados.gradeCurricularId())
                .orElseThrow(() -> ErrosSistema.RecursoNaoEncontradoException.para("GradeCurricular",
                        dados.gradeCurricularId()));

        dados.disciplinasId().forEach(disciplinaId -> {
            var disciplina = em.find(Disciplina.class, disciplinaId);

            var disciplinaGrade = new DisciplinaGrade();
            disciplinaGrade.setId(new DisciplinaGradeId(gradeCurricular, disciplina));
            disciplinaGrade.setDisciplina(disciplina);
            disciplinaGrade.setGradeCurricular(gradeCurricular);
            disciplinaGrade.setCargaHoraria(dados.cargaHoraria());
            disciplinaGrade.setObrigatoria(dados.obrigatoria());

            disciplinaGradeRepository.save(disciplinaGrade);
        });

        repository.save(gradeCurricular);
        return gradeCurricular;
    }
}
