"use client";

import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "react-toastify";
import { QUERY_KEYS } from "@/constants/queryKeys";
import { usuarioApi } from "@/services/api";
import { mensagemDeErro } from "@/hooks/useDocumentoMutations";
import { PerfilNomeEnum } from "@/enums/PerfilNomeEnum";
import { FiltroUsuariosParams, UsuarioDetalheResponse } from "@/services/domains/usuario";
import { AcessosGrupoUsuarioRequest } from "@/services/domains/grupo-usuario";

/** Lista da tela de Usuários, paginada e filtrada no servidor. */
export function useUsuarios(params: FiltroUsuariosParams) {
  const { data, isLoading, isFetching, error, refetch } = useQuery({
    queryKey: QUERY_KEYS.usuarios.list({ ...params }),
    queryFn: () => usuarioApi.listar(params),
    // Mantém a página anterior na tela enquanto a próxima carrega.
    placeholderData: keepPreviousData,
  });

  return {
    usuarios: data?.content ?? [],
    total: data?.totalElements ?? 0,
    loading: isLoading,
    atualizando: isFetching,
    error: error ? "Erro ao carregar os usuários." : null,
    refetch,
  };
}

/** Grupos normais para o filtro. Mudam pouco: ficam em cache por mais tempo. */
export function useGruposParaFiltro() {
  const { data } = useQuery({
    queryKey: QUERY_KEYS.usuarios.grupos(),
    queryFn: () => usuarioApi.gruposParaFiltro(),
    staleTime: 5 * 60 * 1000,
  });
  return data ?? [];
}

export function useUsuario(dadosPessoaisId: number | null) {
  const { data, isLoading, error } = useQuery({
    queryKey: QUERY_KEYS.usuarios.detail(dadosPessoaisId ?? 0),
    queryFn: () => usuarioApi.detalhar(dadosPessoaisId!),
    enabled: dadosPessoaisId != null && !Number.isNaN(dadosPessoaisId),
  });

  return {
    usuario: data ?? null,
    loading: isLoading,
    error: error ? mensagemDeErro(error, "Erro ao carregar o usuário.") : null,
  };
}

/**
 * Ações de login da tela de Usuários. A recusa do servidor (o próprio login,
 * fora do alcance, último administrador...) vem explicada e vai para o toast.
 */
export function useUsuarioMutations() {
  const queryClient = useQueryClient();

  const atualizarDetalhe = (detalhe: UsuarioDetalheResponse) => {
    queryClient.setQueryData(QUERY_KEYS.usuarios.detail(detalhe.dadosPessoaisId), detalhe);
    queryClient.invalidateQueries({ queryKey: QUERY_KEYS.usuarios.all });
  };

  const desativar = useMutation({
    retry: false,
    mutationFn: (dadosPessoaisId: number) => usuarioApi.desativar(dadosPessoaisId),
    onSuccess: (detalhe) => {
      atualizarDetalhe(detalhe);
      toast.success("Login desativado.");
    },
    onError: (error) => toast.error(mensagemDeErro(error, "Erro ao desativar o login.")),
  });

  const reativar = useMutation({
    retry: false,
    mutationFn: (dadosPessoaisId: number) => usuarioApi.reativar(dadosPessoaisId),
    onSuccess: (detalhe) => {
      atualizarDetalhe(detalhe);
      toast.success("Login reativado.");
    },
    onError: (error) => toast.error(mensagemDeErro(error, "Erro ao reativar o login.")),
  });

  const redefinirSenha = useMutation({
    retry: false,
    mutationFn: (dadosPessoaisId: number) => usuarioApi.redefinirSenha(dadosPessoaisId),
    onSuccess: () => toast.success("Enviamos o link de senha para o e-mail pessoal."),
    onError: (error) =>
      toast.error(mensagemDeErro(error, "Erro ao enviar a redefinição de senha.")),
  });

  return { desativar, reativar, redefinirSenha };
}

/** Cadastra ou corrige o e-mail pessoal. O login não muda; um link pendente deixa de valer. */
export function useAlterarEmailPessoal() {
  const queryClient = useQueryClient();
  return useMutation({
    retry: false,
    mutationFn: ({ dadosPessoaisId, email }: { dadosPessoaisId: number; email: string }) =>
      usuarioApi.alterarEmailPessoal(dadosPessoaisId, email),
    onSuccess: (detalhe) => {
      queryClient.setQueryData(QUERY_KEYS.usuarios.detail(detalhe.dadosPessoaisId), detalhe);
      queryClient.invalidateQueries({ queryKey: QUERY_KEYS.usuarios.all });
      toast.success("E-mail pessoal atualizado.");
    },
  });
}

/** Seção "Acesso efetivo": só busca quando quem vê tem o controle. */
export function useAcessoEfetivo(dadosPessoaisId: number, habilitado: boolean) {
  const { data, isLoading, error } = useQuery({
    queryKey: QUERY_KEYS.usuarios.acessos(dadosPessoaisId),
    queryFn: () => usuarioApi.acessoEfetivo(dadosPessoaisId),
    enabled: habilitado,
  });
  return {
    acesso: data ?? null,
    loading: isLoading,
    error: error ? mensagemDeErro(error, "Erro ao carregar o acesso efetivo.") : null,
  };
}

/** Prévia do diálogo de conceder ou remover perfil. Sem cache: o grupo pode ter mudado. */
export function usePreviaPerfil(dadosPessoaisId: number, perfil: PerfilNomeEnum | null) {
  const { data, isLoading, error } = useQuery({
    queryKey: QUERY_KEYS.usuarios.previaPerfil(dadosPessoaisId, perfil ?? ""),
    queryFn: () => usuarioApi.previaPerfil(dadosPessoaisId, perfil!),
    enabled: perfil != null,
    staleTime: 0,
    gcTime: 0,
  });
  return {
    previa: data ?? null,
    loading: isLoading,
    error: error ? mensagemDeErro(error, "Erro ao carregar o que muda com o perfil.") : null,
  };
}

export function usePerfilMutations() {
  const queryClient = useQueryClient();

  const atualizar = (detalhe: UsuarioDetalheResponse) => {
    queryClient.setQueryData(QUERY_KEYS.usuarios.detail(detalhe.dadosPessoaisId), detalhe);
    queryClient.invalidateQueries({ queryKey: QUERY_KEYS.usuarios.all });
    queryClient.invalidateQueries({ queryKey: QUERY_KEYS.gruposUsuarios.all });
  };

  const conceder = useMutation({
    retry: false,
    mutationFn: ({
      dadosPessoaisId,
      perfil,
    }: {
      dadosPessoaisId: number;
      perfil: PerfilNomeEnum;
    }) => usuarioApi.concederPerfil(dadosPessoaisId, perfil),
    onSuccess: (detalhe) => {
      atualizar(detalhe);
      toast.success("Perfil concedido. O menu da pessoa muda no próximo login.");
    },
    onError: (error) => toast.error(mensagemDeErro(error, "Erro ao conceder o perfil.")),
  });

  const remover = useMutation({
    retry: false,
    mutationFn: ({
      dadosPessoaisId,
      perfil,
    }: {
      dadosPessoaisId: number;
      perfil: PerfilNomeEnum;
    }) => usuarioApi.removerPerfil(dadosPessoaisId, perfil),
    onSuccess: (detalhe) => {
      atualizar(detalhe);
      toast.success("Perfil removido. Os grupos ficam guardados caso ele volte.");
    },
    onError: (error) => toast.error(mensagemDeErro(error, "Erro ao remover o perfil.")),
  });

  return { conceder, remover };
}

/** Aba Acessos individuais (D59): o que a pessoa tem além dos grupos, num perfil. */
export function useAcessosIndividuaisDoUsuario(
  dadosPessoaisId: number,
  perfil: PerfilNomeEnum | null,
) {
  const { data, isLoading, error } = useQuery({
    queryKey: QUERY_KEYS.usuarios.individuais(dadosPessoaisId, perfil ?? ""),
    queryFn: () => usuarioApi.acessosIndividuais(dadosPessoaisId, perfil!),
    enabled: perfil != null,
  });
  return {
    acessos: data ?? null,
    loading: isLoading,
    error: error ? mensagemDeErro(error, "Erro ao carregar os acessos individuais.") : null,
  };
}

/**
 * Salva os acessos individuais pela página da pessoa. A lista, o detalhe, o
 * acesso efetivo e a tela de grupos mostram o resultado, então todos recarregam.
 */
export function useSalvarAcessosIndividuaisDoUsuario() {
  const queryClient = useQueryClient();
  return useMutation({
    retry: false,
    mutationFn: ({
      dadosPessoaisId,
      perfil,
      dados,
    }: {
      dadosPessoaisId: number;
      perfil: PerfilNomeEnum;
      dados: AcessosGrupoUsuarioRequest;
    }) => usuarioApi.salvarAcessosIndividuais(dadosPessoaisId, perfil, dados),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: QUERY_KEYS.usuarios.all });
      queryClient.invalidateQueries({ queryKey: QUERY_KEYS.gruposUsuarios.all });
      queryClient.invalidateQueries({ queryKey: QUERY_KEYS.permissoes.all });
      toast.success("Acessos individuais salvos.");
    },
    onError: (error) =>
      toast.error(mensagemDeErro(error, "Erro ao salvar os acessos individuais.")),
  });
}
