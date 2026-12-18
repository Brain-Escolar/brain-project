export type DiaSemana =
  | "MONDAY"
  | "TUESDAY"
  | "WEDNESDAY"
  | "THURSDAY"
  | "FRIDAY"
  | "SATURDAY"
  | "SUNDAY";

export interface AulaPostRequest {
  disciplinaId: number;
  turmaId: number;
  /** Opcional: a aula pode ficar sem professor por enquanto. */
  professorId?: number | null;
  diaSemana: DiaSemana;
  sala?: string;
  horarioId: number;
}

/** Campos ausentes ficam como estão. */
export interface AulaPutRequest {
  id: string;
  disciplinaId?: number;
  turmaId?: number;
  professorId?: number | null;
  diaSemana?: DiaSemana;
  sala?: string;
  horarioId?: number;
  /** Tira o professor da aula (professorId nulo significa "não mexer"). */
  semProfessor?: boolean;
}
