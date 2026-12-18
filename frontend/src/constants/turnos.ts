/** Turnos como o backend grava (enum Turno), com o rótulo da tela. */
export const TURNOS = [
  { key: "MATUTINO", value: "Matutino" },
  { key: "VESPERTINO", value: "Vespertino" },
  { key: "NOTURNO", value: "Noturno" },
  { key: "INTEGRAL", value: "Integral" },
];

export function rotuloTurno(turno?: string | null): string {
  return TURNOS.find((t) => t.key === turno)?.value ?? turno ?? "—";
}

/** Tipos de horário (enum TipoHorario): intervalo aparece na grade, mas não recebe aula. */
export const TIPOS_HORARIO = [
  { key: "AULA", value: "Aula" },
  { key: "INTERVALO", value: "Intervalo" },
];
