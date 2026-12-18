package br.com.brain.implantacao;

import br.com.brain.enums.TipoHorario;
import br.com.brain.enums.Turno;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * O que foi lido da planilha, aba por aba. Cada linha guarda o número dela no
 * Excel (para o erro apontar onde corrigir). Campo com valor inválido chega
 * nulo — o leitor já registrou o erro — e a validação não reclama dele de novo.
 */
record DadosImplantacao(
        AnoLetivoLinha anoLetivo,
        List<PeriodoLinha> periodos,
        List<UnidadeLinha> unidades,
        List<SegmentoLinha> segmentos,
        List<SerieLinha> series,
        List<GrupoLinha> grupos,
        List<DisciplinaLinha> disciplinas,
        List<HorarioLinha> horarios,
        List<TurmaLinha> turmas,
        List<ProfessorLinha> professores,
        List<AulaLinha> aulas) {

    record AnoLetivoLinha(int linha, Integer ano, BigDecimal notaMinima, BigDecimal notaMaxima,
            BigDecimal mediaAprovacao, Integer casasDecimais) {

        boolean temEscala() {
            return notaMinima != null || notaMaxima != null || mediaAprovacao != null || casasDecimais != null;
        }
    }

    record PeriodoLinha(int linha, String nome, LocalDate inicio, LocalDate fim) {
    }

    record UnidadeLinha(int linha, String nome) {
    }

    record SegmentoLinha(int linha, String nome) {
    }

    record SerieLinha(int linha, String nome, String segmento) {
    }

    record GrupoLinha(int linha, String nome, String area) {
    }

    record DisciplinaLinha(int linha, String serie, String nome, Integer cargaHoraria, String grupo) {
    }

    /** {@code tipo} nulo: a coluna veio em branco (vale AULA) ou inválida (o leitor já apontou). */
    record HorarioLinha(int linha, String segmento, Turno turno, String nome, LocalTime inicio, LocalTime fim,
            TipoHorario tipo) {
    }

    record TurmaLinha(int linha, String unidade, String serie, String nome, Turno turno, String sala,
            Integer vagas) {

        /** Nulo se faltar unidade, série ou nome (o leitor já apontou o erro). */
        String identificacao() {
            if (unidade == null || serie == null || nome == null) {
                return null;
            }
            return PlanilhaImplantacao.identificacaoTurma(serie, nome, unidade);
        }
    }

    record ProfessorLinha(int linha, String nome, String cpf, String email, LocalDate dataNascimento,
            String telefone, String grupo) {
    }

    record AulaLinha(int linha, String turma, DayOfWeek dia, String horario, String disciplina,
            String professor) {
    }
}
