export interface HorarioPostRequest {
  nome: string;
  horarioInicio: string;
  horarioFim: string;
  segmentoId: number;
  turno: string;
  tipo: string;
}

export interface HorarioPutRequest extends HorarioPostRequest {
  id: string;
}
