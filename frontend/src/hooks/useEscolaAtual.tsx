"use client";

import { QUERY_KEYS } from "@/constants/queryKeys";
import { escolaApi } from "@/services/api";
import { AtualizacaoEscolaRequest } from "@/services/domains/escola";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

/**
 * Nome e cor da escola de quem está logado. A barra do topo, a aba do
 * navegador e a cor do sistema leem daqui; muda pouco, então só volta ao
 * servidor numa nova carga da página ou depois de salvar na tela Escola.
 */
export function useEscolaAtual() {
  return useQuery({
    queryKey: QUERY_KEYS.escola.atual(),
    queryFn: () => escolaApi.buscarAtual(),
    staleTime: Infinity,
    refetchOnWindowFocus: false,
  });
}

/** Tela Escola: salva e já põe a resposta no cache de quem lê a escola. */
export function useAtualizarEscola() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (dados: AtualizacaoEscolaRequest) => escolaApi.atualizarAtual(dados),
    onSuccess: (escola) => {
      queryClient.setQueryData(QUERY_KEYS.escola.atual(), escola);
    },
  });
}
