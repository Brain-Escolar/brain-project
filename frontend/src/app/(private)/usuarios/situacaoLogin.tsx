import Badge, { BadgeTone } from "@/components/badge";
import { MotivoDesativacao, SituacaoLogin } from "@/services/domains/usuario";

export const NOME_SITUACAO: Record<SituacaoLogin, string> = {
  AGUARDANDO_VERIFICACAO: "Aguardando verificação",
  ATIVO: "Ativo",
  DESATIVADO: "Desativado",
};

export const NOME_MOTIVO: Record<MotivoDesativacao, string> = {
  SEM_PERFIL: "ficou sem perfil",
  ADMINISTRATIVA: "pela gestão",
};

const TOM: Record<SituacaoLogin, BadgeTone> = {
  AGUARDANDO_VERIFICACAO: "warning",
  ATIVO: "success",
  DESATIVADO: "neutral",
};

export function BadgeSituacao({
  situacao,
  motivo,
}: {
  situacao: SituacaoLogin;
  motivo?: MotivoDesativacao | null;
}) {
  const titulo =
    situacao === "DESATIVADO" && motivo ? `Desativado: ${NOME_MOTIVO[motivo]}` : undefined;
  return (
    <Badge $tone={TOM[situacao]} title={titulo}>
      {NOME_SITUACAO[situacao]}
    </Badge>
  );
}

/**
 * "26/11/2026" e "14:32" de um LocalDateTime do servidor, que já vem no
 * horário da escola. Sem new Date(): a string não tem fuso, e o navegador a
 * leria no fuso de quem vê.
 */
export function partesDataHora(iso: string): { data: string; hora: string } {
  const [data, hora = ""] = iso.split("T");
  const [ano, mes, dia] = data.split("-");
  return { data: `${dia}/${mes}/${ano}`, hora: hora.slice(0, 5) };
}

/** Último acesso por extenso, ou o aviso de que não há registro. */
export function ultimoAcessoPorExtenso(iso: string | null): string {
  if (!iso) return "Sem registro";
  const { data, hora } = partesDataHora(iso);
  return hora ? `${data} às ${hora}` : data;
}
