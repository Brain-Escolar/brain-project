import { httpClient } from "@/services/http";
import { IBrainResult } from "@/services/commoResponse";
import {
  EsqueciSenhaRequest,
  FiltroUsuariosParams,
  NovaSenhaRequest,
  VerificarContaRequest,
} from "./request";
import { PerfilNomeEnum } from "@/enums/PerfilNomeEnum";
import {
  AcessosGrupoUsuarioRequest,
  AcessosIndividuaisResponse,
} from "@/services/domains/grupo-usuario";
import {
  AcessoEfetivoResponse,
  GrupoFiltroResponse,
  InformacaoLinkSenhaResponse,
  PreviaPerfilResponse,
  UsuarioDetalheResponse,
  UsuarioListaResponse,
  VerificarContaResponse,
} from "./response";

const BASE_ROUTE = "usuario";
const GESTAO = "usuarios";

export class UsuarioAPI {
  verificarConta(request: VerificarContaRequest): Promise<VerificarContaResponse> {
    return httpClient.get(`${BASE_ROUTE}/verificar-conta`, {
      params: request,
    });
  }

  // ---------- Tela de Usuários (docs/permissoes.md, seção 8.7). O id é o da pessoa.

  listar(params: FiltroUsuariosParams): Promise<IBrainResult<UsuarioListaResponse>> {
    return httpClient.get(GESTAO, { params });
  }

  gruposParaFiltro(): Promise<GrupoFiltroResponse[]> {
    return httpClient.get(`${GESTAO}/grupos`);
  }

  detalhar(dadosPessoaisId: number): Promise<UsuarioDetalheResponse> {
    return httpClient.get(`${GESTAO}/${dadosPessoaisId}`);
  }

  desativar(dadosPessoaisId: number): Promise<UsuarioDetalheResponse> {
    return httpClient.post(`${GESTAO}/${dadosPessoaisId}/login/desativar`);
  }

  reativar(dadosPessoaisId: number): Promise<UsuarioDetalheResponse> {
    return httpClient.post(`${GESTAO}/${dadosPessoaisId}/login/reativar`);
  }

  /** O servidor escolhe o link: primeiro acesso ou redefinição, conforme a situação. */
  redefinirSenha(dadosPessoaisId: number): Promise<void> {
    return httpClient.post(`${GESTAO}/${dadosPessoaisId}/login/redefinir-senha`);
  }

  alterarEmailPessoal(dadosPessoaisId: number, email: string): Promise<UsuarioDetalheResponse> {
    return httpClient.put(`${GESTAO}/${dadosPessoaisId}/email-pessoal`, { email });
  }

  acessoEfetivo(dadosPessoaisId: number): Promise<AcessoEfetivoResponse> {
    return httpClient.get(`${GESTAO}/${dadosPessoaisId}/acessos`);
  }

  /** Aba Acessos individuais (D59): o mesmo formato da página aberta pela tela de grupos. */
  acessosIndividuais(
    dadosPessoaisId: number,
    perfil: PerfilNomeEnum,
  ): Promise<AcessosIndividuaisResponse> {
    return httpClient.get(`${GESTAO}/${dadosPessoaisId}/acessos-individuais`, {
      params: { perfil },
    });
  }

  salvarAcessosIndividuais(
    dadosPessoaisId: number,
    perfil: PerfilNomeEnum,
    dados: AcessosGrupoUsuarioRequest,
  ): Promise<AcessosIndividuaisResponse> {
    return httpClient.put(`${GESTAO}/${dadosPessoaisId}/acessos-individuais`, dados, {
      params: { perfil },
    });
  }

  previaPerfil(dadosPessoaisId: number, perfil: PerfilNomeEnum): Promise<PreviaPerfilResponse> {
    return httpClient.get(`${GESTAO}/${dadosPessoaisId}/perfis/${perfil}/previa`);
  }

  concederPerfil(dadosPessoaisId: number, perfil: PerfilNomeEnum): Promise<UsuarioDetalheResponse> {
    return httpClient.post(`${GESTAO}/${dadosPessoaisId}/perfis/${perfil}`);
  }

  removerPerfil(dadosPessoaisId: number, perfil: PerfilNomeEnum): Promise<UsuarioDetalheResponse> {
    return httpClient.delete(`${GESTAO}/${dadosPessoaisId}/perfis/${perfil}`);
  }

  // ---------- Públicos: esqueci a senha e o link de nova senha (D48).

  esqueciSenha(dados: EsqueciSenhaRequest): Promise<void> {
    return httpClient.post("login/esqueci-minha-senha", dados);
  }

  informacaoLinkSenha(token: string): Promise<InformacaoLinkSenhaResponse> {
    return httpClient.get("login/nova-senha", { params: { token } });
  }

  definirSenha(dados: NovaSenhaRequest): Promise<void> {
    return httpClient.post("login/nova-senha", dados);
  }
}
