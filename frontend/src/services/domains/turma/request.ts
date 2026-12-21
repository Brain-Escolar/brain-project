export interface TurmaPostRequest {
  nome: string;
  anoLetivo: number;
  serieId: number;
  turno: string;
  unidadeId: number;
  sala?: string;
  vagas: number;
  gradeCurricularId: number;
}

export interface TurmaPutRequest {
  id: string;
  nome: string;
  sala?: string;
  gradeCurricularId: number;
}

export interface TurmaVincularAlunosRequest {
  turmaId: string;
  alunoIds: number[];
}
