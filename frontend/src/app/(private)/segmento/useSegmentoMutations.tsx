"use client";

import { QUERY_KEYS } from "@/constants/queryKeys";
import { mensagemDeErro } from "@/hooks/useDocumentoMutations";
import { segmentoApi } from "@/services/api";
import { SegmentoPostRequest, SegmentoPutRequest } from "@/services/domains/segmento/request";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { toast } from "react-toastify";

export function useSegmentoMutations() {
  const queryClient = useQueryClient();

  function invalidar() {
    queryClient.invalidateQueries({ queryKey: QUERY_KEYS.segmentos.all });
    // Série e horário mostram o nome do segmento.
    queryClient.invalidateQueries({ queryKey: QUERY_KEYS.series.all });
    queryClient.invalidateQueries({ queryKey: QUERY_KEYS.horarios.all });
  }

  const createSegmento = useMutation({
    mutationFn: (data: SegmentoPostRequest) => segmentoApi.criarSegmento(data),
    onSuccess: () => {
      invalidar();
      toast.success("Segmento criado com sucesso!");
    },
    onError: (error) => toast.error(mensagemDeErro(error, "Erro ao criar o segmento.")),
  });

  const updateSegmento = useMutation({
    mutationFn: (data: SegmentoPutRequest) => segmentoApi.atualizarSegmento(data),
    onSuccess: () => {
      invalidar();
      toast.success("Segmento atualizado com sucesso!");
    },
    onError: (error) => toast.error(mensagemDeErro(error, "Erro ao atualizar o segmento.")),
  });

  const deleteSegmento = useMutation({
    mutationFn: (id: string) => segmentoApi.deleteSegmento(id),
    onSuccess: () => {
      invalidar();
      toast.success("Segmento excluído com sucesso!");
    },
    onError: (error) => toast.error(mensagemDeErro(error, "Erro ao excluir o segmento.")),
  });

  return { createSegmento, updateSegmento, deleteSegmento };
}
