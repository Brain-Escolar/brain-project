interface HorarioBase {
  id: number;
  nome: string;
  horarioInicio: string;
  horarioFim: string;
  /** Nulos nos horários anteriores aos segmentos, até a escola classificá-los. */
  segmentoId?: number | null;
  segmento?: string | null;
  turno?: string | null;
  tipo?: "AULA" | "INTERVALO" | null;
}

export type HorarioListaResponse = HorarioBase;
export type HorarioDetalheResponse = HorarioBase;
export type HorarioResponse = HorarioBase;
