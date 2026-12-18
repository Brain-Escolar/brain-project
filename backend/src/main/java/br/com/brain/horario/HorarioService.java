package br.com.brain.horario;

import br.com.brain.enums.TipoHorario;
import br.com.brain.enums.Turno;
import br.com.brain.exception.ErrosSistema;
import br.com.brain.horario.dto.AtualizacaoHorarioDto;
import br.com.brain.horario.dto.CadastroHorarioDto;
import br.com.brain.horario.dto.ListagemHorarioDto;
import br.com.brain.segmento.Segmento;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import java.time.LocalTime;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

/**
 * Horários são de um segmento num turno. Dentro do mesmo segmento e turno o
 * nome não se repete (a planilha de implantação e a grade acham o horário por
 * ele) e os horários não se sobrepõem (cada um vira uma linha da grade).
 */
@Service
@RequiredArgsConstructor
public class HorarioService {

    private final HorarioRepository repository;

    @PersistenceContext
    private EntityManager em;

    @Transactional
    public Horario cadastrarHorario(CadastroHorarioDto dados) {
        var horario = new Horario();
        horario.setNome(dados.nome().trim());
        horario.setHorarioInicio(LocalTime.parse(dados.horarioInicio()));
        horario.setHorarioFim(LocalTime.parse(dados.horarioFim()));
        horario.setSegmento(segmento(dados.segmentoId()));
        horario.setTurno(dados.turno());
        horario.setTipo(dados.tipo() == null ? TipoHorario.AULA : dados.tipo());
        validar(horario);
        return repository.save(horario);
    }

    public Page<ListagemHorarioDto> listar(Long segmentoId, Turno turno, Pageable paginacao) {
        return repository.buscar(segmentoId, turno, paginacao).map(ListagemHorarioDto::new);
    }

    @Transactional
    public Horario atualizar(Long id, AtualizacaoHorarioDto dados) {
        var horario = detalhar(id);
        var segmentoAntes = horario.getSegmento() == null ? null : horario.getSegmento().getId();
        var turnoAntes = horario.getTurno();

        if (dados.nome() != null) {
            horario.setNome(dados.nome().trim());
        }
        if (dados.horarioInicio() != null) {
            horario.setHorarioInicio(LocalTime.parse(dados.horarioInicio()));
        }
        if (dados.horarioFim() != null) {
            horario.setHorarioFim(LocalTime.parse(dados.horarioFim()));
        }
        if (dados.segmentoId() != null) {
            horario.setSegmento(segmento(dados.segmentoId()));
        }
        if (dados.turno() != null) {
            horario.setTurno(dados.turno());
        }
        if (dados.tipo() != null) {
            horario.setTipo(dados.tipo());
        }

        // Aula já marcada neste horário é de uma turma deste segmento e turno:
        // trocar um dos dois tiraria a aula da grade da turma. Preencher o que
        // estava em branco (horário de antes da V132) é classificar, não trocar.
        var segmentoDepois = horario.getSegmento() == null ? null : horario.getSegmento().getId();
        boolean mudouDono = (segmentoAntes != null && !Objects.equals(segmentoAntes, segmentoDepois))
                || (turnoAntes != null && horario.getTurno() != turnoAntes);
        boolean virouIntervalo = horario.getTipo() == TipoHorario.INTERVALO;
        if ((mudouDono || virouIntervalo) && repository.contarAulas(id) > 0) {
            throw ErrosSistema.OperacaoInvalidaException.com(mudouDono
                    ? "Este horário já tem aulas marcadas: não dá para mudar o segmento ou o turno dele."
                    : "Este horário já tem aulas marcadas: não dá para torná-lo intervalo.");
        }
        validar(horario);
        return repository.save(horario);
    }

    @Transactional
    public void excluir(Long id) {
        var horario = detalhar(id);
        long aulas = repository.contarAulas(id);
        if (aulas > 0) {
            throw ErrosSistema.OperacaoInvalidaException.com("O horário " + horario.getNome() + " tem " + aulas
                    + " aula(s) marcada(s). Tire as aulas da grade antes de excluir.");
        }
        if (repository.contarDisponibilidades(id) > 0) {
            throw ErrosSistema.OperacaoInvalidaException.com("O horário " + horario.getNome()
                    + " está na disponibilidade de professores. Tire-o de lá antes de excluir.");
        }
        repository.delete(horario);
    }

    public Horario detalhar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> ErrosSistema.RecursoNaoEncontradoException.para("Horario", id));
    }

    private void validar(Horario horario) {
        if (!horario.getHorarioFim().isAfter(horario.getHorarioInicio())) {
            throw ErrosSistema.OperacaoInvalidaException.com("O fim do horário precisa ser depois do início.");
        }
        if (horario.getSegmento() == null || horario.getTurno() == null) {
            return;
        }
        var vizinhos = repository.findBySegmentoIdAndTurnoOrderByHorarioInicioAsc(
                horario.getSegmento().getId(), horario.getTurno());
        for (var outro : vizinhos) {
            if (outro.getId().equals(horario.getId())) {
                continue;
            }
            if (outro.getNome() != null && outro.getNome().trim().equalsIgnoreCase(horario.getNome())) {
                throw ErrosSistema.OperacaoInvalidaException.com("Já existe o horário " + outro.getNome() + " em "
                        + horario.getSegmento().getNome() + " – " + horario.getTurno().getTipo() + ".");
            }
            boolean sobrepoe = horario.getHorarioInicio().isBefore(outro.getHorarioFim())
                    && outro.getHorarioInicio().isBefore(horario.getHorarioFim());
            if (sobrepoe) {
                throw ErrosSistema.OperacaoInvalidaException.com("Este horário se sobrepõe a " + outro.getNome() + " ("
                        + outro.getHorarioInicio() + "–" + outro.getHorarioFim() + ") em "
                        + horario.getSegmento().getNome() + " – " + horario.getTurno().getTipo() + ".");
            }
        }
    }

    private Segmento segmento(Long id) {
        var segmento = em.find(Segmento.class, id);
        if (segmento == null) {
            throw ErrosSistema.RecursoNaoEncontradoException.para("Segmento", id);
        }
        return segmento;
    }
}
