"use client";

import { implantacaoApi } from "@/services/api";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { toast } from "react-toastify";

/** O httpClient embrulha o erro como "HTTP Error: <mensagem>"; a útil vem daí. */
function mensagemDoBackend(erro: unknown, fallback: string): string {
  const mensagem = erro instanceof Error ? erro.message.replace(/^HTTP Error: /, "") : "";
  return mensagem || fallback;
}

/** Baixa o template e entrega ao navegador como arquivo. */
export function useBaixarTemplateImplantacao() {
  return useMutation({
    mutationFn: () => implantacaoApi.baixarTemplate(),
    onSuccess: (blob) => {
      const url = URL.createObjectURL(blob);
      const link = document.createElement("a");
      link.href = url;
      link.download = "implantacao-brain.xlsx";
      link.click();
      URL.revokeObjectURL(url);
    },
    onError: (erro) => toast.error(mensagemDoBackend(erro, "Não foi possível baixar a planilha.")),
  });
}

/**
 * Validar e importar. Erro de preenchimento vem no resultado (200), não como
 * falha: só problema de rede ou permissão cai no onError.
 */
export function useImplantacaoMutations() {
  const queryClient = useQueryClient();

  const validar = useMutation({
    mutationFn: (arquivo: File) => implantacaoApi.validar(arquivo),
    onError: (erro) =>
      toast.error(mensagemDoBackend(erro, "Não foi possível conferir a planilha.")),
  });

  const importar = useMutation({
    mutationFn: (arquivo: File) => implantacaoApi.importar(arquivo),
    onSuccess: (resultado) => {
      if (resultado.importado) {
        // A importação mexe em quase tudo (turmas, grade, professores,
        // calendário): mais simples e seguro recarregar o que estiver em cache.
        queryClient.invalidateQueries();
        toast.success("Planilha importada.");
      }
    },
    onError: (erro) =>
      toast.error(mensagemDoBackend(erro, "Não foi possível importar a planilha.")),
  });

  return { validar, importar };
}
