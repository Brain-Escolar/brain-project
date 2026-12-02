import { RoutesEnum } from "@/enums";

/**
 * Telas que abrem um cadastro de outra área e querem a volta para elas
 * (`?origem=usuarios`). Só os destinos desta lista valem: o parâmetro vem da
 * URL e não pode virar um redirecionamento para qualquer lugar.
 */
const ORIGENS = {
  usuarios: RoutesEnum.USUARIOS,
} as const satisfies Record<string, RoutesEnum>;

export type OrigemDeNavegacao = keyof typeof ORIGENS;

/** A rota com `origem` na query, para a tela aberta saber para onde voltar. */
export function comOrigem(rota: string, origem: OrigemDeNavegacao): string {
  return `${rota}${rota.includes("?") ? "&" : "?"}origem=${origem}`;
}

/**
 * Para onde o cadastro volta ao salvar ou cancelar: a tela de origem, se veio
 * de uma conhecida, ou o padrão da área. Lê a URL na hora do clique, e por
 * isso não precisa de Suspense como o useSearchParams.
 */
export function destinoDeVolta(padrao: string): string {
  if (typeof window === "undefined") return padrao;
  const origem = new URLSearchParams(window.location.search).get("origem");
  return origem && Object.hasOwn(ORIGENS, origem)
    ? ORIGENS[origem as OrigemDeNavegacao]
    : padrao;
}
