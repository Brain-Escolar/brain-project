export interface TurmaListaResponse {
  id: number;
  nome: string;
  anoLetivo: number;
  serie: string;
  serieId?: number;
  turno: string;
  unidade: string;
  unidadeId?: number;
  vagasTotais?: number;
  alunosMatriculados: number;
  gradeCurricular: string;
  vagas?: number;
  ocupadas?: number;
  sala?: string;
}

export interface TurmaDetalheResponse {
  id: number;
  nome: string;
  anoLetivo: number;
  serieId: number;
  turno: string;
  unidadeId: number;
  salaFisica?: string;
  vagasTotais?: number;
  alunosMatriculados: number;
  gradeCurricularId?: number | null;
  vagas?: number;
  ocupadas?: number;
  sala?: string;
}

export interface TurmaResponse {
  id: number;
  nome: string;
}

export interface TurmaAlunoResponse {
  id: number;
  alunoId: number;
  nome: string;
  matricula: string;
  dataVinculacao: string;
}

/** GET /turma/{id}/grade-horaria: os horários do segmento e turno da turma e as aulas já marcadas. */
export interface GradeHorariaTurmaResponse {
  turmaId: number;
  turma: string;
  anoLetivo: number;
  serieId: number | null;
  serie: string | null;
  unidade: string | null;
  turno: string | null;
  /** Nulo: a série ainda não tem segmento, e a grade vem sem horários. */
  segmentoId: number | null;
  segmento: string | null;
  horarios: HorarioDaGradeResponse[];
  aulas: AulaDaGradeResponse[];
  disciplinas: { id: number; nome: string }[];
}

export interface HorarioDaGradeResponse {
  id: number;
  nome: string;
  horarioInicio: string;
  horarioFim: string;
  tipo: "AULA" | "INTERVALO";
}

export interface AulaDaGradeResponse {
  id: number;
  diaSemana: string;
  horarioId: number;
  horario: string;
  horarioInicio: string;
  horarioFim: string;
  disciplinaId: number;
  disciplina: string;
  professorId: number | null;
  professor: string | null;
}
