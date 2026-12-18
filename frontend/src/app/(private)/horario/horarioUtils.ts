import { HorarioFormData } from "@/app/(private)/horario/schema";
import { HorarioPostRequest, HorarioPutRequest } from "@/services/domains/horario/request";
import { HorarioDetalheResponse } from "@/services/domains/horario/response";

export function mapFormDataToHorarioPostRequest(formData: HorarioFormData): HorarioPostRequest {
  return {
    nome: formData.nome,
    horarioInicio: formData.horarioInicio,
    horarioFim: formData.horarioFim,
    segmentoId: Number(formData.segmentoId),
    turno: formData.turno,
    tipo: formData.tipo,
  };
}

export function mapFormDataToHorarioPutRequest(
  formData: HorarioFormData,
  id: string,
): HorarioPutRequest {
  return { id, ...mapFormDataToHorarioPostRequest(formData) };
}

/**
 * Mapeia os dados do horário da API para o formato do formulário
 */
export function mapHorarioResponseToFormData(horario: HorarioDetalheResponse): HorarioFormData {
  return {
    nome: horario.nome || "",
    horarioInicio: horario.horarioInicio || "",
    horarioFim: horario.horarioFim || "",
    segmentoId: horario.segmentoId ? String(horario.segmentoId) : "",
    turno: horario.turno || "",
    tipo: horario.tipo || "AULA",
  };
}
