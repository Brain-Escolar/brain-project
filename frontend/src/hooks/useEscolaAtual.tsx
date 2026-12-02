"use client";

import { QUERY_KEYS } from "@/constants/queryKeys";
import { escolaApi } from "@/services/api";
import { AtualizacaoEscolaRequest, EscolaAtualResponse } from "@/services/domains/escola";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

// O link da logomarca vale 12 horas: busca de novo bem antes de vencer.
const RENOVA_LINK_DA_LOGO = 6 * 60 * 60 * 1000;

/**
 * Nome, cor e logomarca da escola de quem está logado. A barra do topo, a aba
 * do navegador e a cor do sistema leem daqui; muda pouco, então só volta ao
 * servidor numa nova carga da página, depois de salvar na tela Escola ou para
 * renovar o link da logomarca.
 */
export function useEscolaAtual() {
  return useQuery({
    queryKey: QUERY_KEYS.escola.atual(),
    queryFn: () => escolaApi.buscarAtual(),
    staleTime: RENOVA_LINK_DA_LOGO,
    refetchInterval: RENOVA_LINK_DA_LOGO,
    refetchOnWindowFocus: false,
  });
}

/** Tela Escola: envia ou tira a logomarca e já põe a resposta no cache. */
export function useLogoEscola() {
  const queryClient = useQueryClient();
  const onSuccess = (escola: EscolaAtualResponse) => {
    queryClient.setQueryData(QUERY_KEYS.escola.atual(), escola);
  };
  const enviar = useMutation({
    mutationFn: (arquivo: File) => escolaApi.enviarLogo(arquivo),
    onSuccess,
  });
  const remover = useMutation({
    mutationFn: () => escolaApi.removerLogo(),
    onSuccess,
  });
  return { enviar, remover };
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
