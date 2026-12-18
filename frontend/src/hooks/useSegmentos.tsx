"use client";

import { QUERY_KEYS } from "@/constants/queryKeys";
import { segmentoApi } from "@/services/api";
import { SegmentoResponse } from "@/services/domains/segmento/response";
import { useQuery } from "@tanstack/react-query";

/** Lista de segmentos de ensino (Educação Infantil, Fundamental I...). */
export function useSegmentos() {
  const { data, isLoading, error, refetch } = useQuery({
    queryKey: QUERY_KEYS.segmentos.lists(),
    queryFn: async () => (await segmentoApi.getListaSegmentos()).content,
    staleTime: 5 * 60 * 1000,
    gcTime: 10 * 60 * 1000,
    retry: 2,
    refetchOnWindowFocus: false,
  });

  return {
    segmentos: (data ?? []) as SegmentoResponse[],
    loading: isLoading,
    error: error ? "Erro ao carregar a lista de segmentos. Tente novamente." : null,
    refetch: () => {
      refetch();
    },
  };
}

export function useSegmento(id: string | null) {
  const { data, isLoading, error } = useQuery({
    queryKey: QUERY_KEYS.segmentos.detail(id || ""),
    queryFn: async () => (id ? segmentoApi.getSegmentoById(id) : null),
    enabled: !!id,
    staleTime: 5 * 60 * 1000,
    retry: 2,
    refetchOnWindowFocus: false,
  });

  return {
    segmento: data ?? null,
    loading: isLoading,
    error: error ? "Erro ao carregar os dados do segmento. Tente novamente." : null,
  };
}
