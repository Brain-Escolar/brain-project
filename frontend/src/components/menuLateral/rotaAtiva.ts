import { RoutesEnum } from "@/enums";

/** A tela aberta é esta rota ou uma página dentro dela (ex.: /turma/lista/123). */
export function rotaEstaAtiva(pathname: string, rota: string): boolean {
  if (rota === RoutesEnum.HOME) return pathname === RoutesEnum.HOME;
  return pathname === rota || pathname.startsWith(rota + "/");
}
