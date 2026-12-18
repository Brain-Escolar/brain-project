package br.com.brain.implantacao;

import br.com.brain.aula.Aula;
import br.com.brain.configuracaoAcademica.AnoLetivo;
import br.com.brain.configuracaoAcademica.EscalaAvaliacao;
import br.com.brain.configuracaoAcademica.PeriodoLetivo;
import br.com.brain.disciplina.Disciplina;
import br.com.brain.grupo.GrupoDisciplina;
import br.com.brain.enums.Turno;
import br.com.brain.horario.Horario;
import br.com.brain.professor.Professor;
import br.com.brain.segmento.Segmento;
import br.com.brain.serie.Serie;
import br.com.brain.turma.Turma;
import br.com.brain.unidade.Unidade;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * O que a escola já tem cadastrado, indexado pela mesma chave natural que a
 * planilha usa (ver {@link Chave}). A validação consulta; a importação também
 * registra aqui o que cria, para as abas seguintes acharem.
 *
 * Turmas e aulas são só as do ano da planilha.
 */
final class CadastroAtual {

    final int ano;
    AnoLetivo anoLetivo;
    EscalaAvaliacao escala;
    List<PeriodoLetivo> periodos = new ArrayList<>();
    final Map<String, Unidade> unidades = new LinkedHashMap<>();
    final Map<String, Segmento> segmentos = new LinkedHashMap<>();
    final Map<String, Serie> series = new LinkedHashMap<>();
    final Map<String, GrupoDisciplina> grupos = new LinkedHashMap<>();
    /** Chave: série + disciplina. */
    final Map<String, Disciplina> disciplinas = new LinkedHashMap<>();
    /**
     * Chave: segmento + turno + nome ({@link #chaveHorario}). Horário sem
     * segmento ou turno (anterior à V132) fica de fora: a planilha não tem
     * como citá-lo, e a escola o classifica antes.
     */
    final Map<String, Horario> horarios = new LinkedHashMap<>();
    /** Chave: a identificação da turma (série, turma e unidade). */
    final Map<String, Turma> turmas = new LinkedHashMap<>();
    /** Por CPF, ativos e inativos: inativo não é recriado, é reativado pela tela. */
    final Map<String, Professor> professores = new LinkedHashMap<>();
    /** Chave: turma + dia + horário — um tempo da turma tem uma aula só. */
    final Map<String, Aula> aulas = new LinkedHashMap<>();

    CadastroAtual(int ano) {
        this.ano = ano;
    }

    void adicionar(Unidade unidade) {
        unidades.put(Chave.de(unidade.getNome()), unidade);
    }

    void adicionar(Segmento segmento) {
        segmentos.put(Chave.de(segmento.getNome()), segmento);
    }

    void adicionar(Serie serie) {
        series.put(Chave.de(serie.getNome()), serie);
    }

    void adicionar(GrupoDisciplina grupo) {
        grupos.put(Chave.de(grupo.getNome()), grupo);
    }

    void adicionar(Disciplina disciplina) {
        disciplinas.put(chaveDisciplina(disciplina.getSerie().getNome(), disciplina.getNome()), disciplina);
    }

    void adicionar(Horario horario) {
        if (horario.getSegmento() == null || horario.getTurno() == null) {
            return;
        }
        horarios.put(chaveHorario(horario.getSegmento().getNome(), horario.getTurno(), horario.getNome()), horario);
    }

    void adicionar(Turma turma) {
        turmas.put(Chave.de(identificacao(turma)), turma);
    }

    void adicionar(Professor professor) {
        var cpf = professor.getDadosPessoais().getCpf();
        if (cpf != null) {
            professores.put(cpf, professor);
        }
    }

    void adicionar(Aula aula) {
        if (aula.getHorario() == null || aula.getTurma() == null) {
            return;
        }
        aulas.put(chaveAula(identificacao(aula.getTurma()), aula.getDiaSemana(), aula.getHorario().getNome()), aula);
    }

    static String identificacao(Turma turma) {
        return PlanilhaImplantacao.identificacaoTurma(
                turma.getSerie().getNome(), turma.getNome(), turma.getUnidade().getNome());
    }

    static String chaveDisciplina(String serie, String disciplina) {
        return Chave.de(serie, disciplina);
    }

    static String chaveHorario(String segmento, Turno turno, String nome) {
        return turno == null ? null : Chave.de(segmento, turno.name(), nome);
    }

    static String chaveAula(String turma, DayOfWeek dia, String horario) {
        return dia == null ? null : Chave.de(turma, dia.name(), horario);
    }
}
