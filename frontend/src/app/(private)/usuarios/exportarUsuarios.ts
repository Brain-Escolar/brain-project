import { exportarCsv } from "@/app/(private)/relatorios/acompanhamento-turma/_components/exportar";
import { usuarioApi } from "@/services/api";
import { FiltroUsuariosParams, UsuarioListaResponse } from "@/services/domains/usuario";
import { nomeDoPerfil } from "../grupos-usuarios/perfisDeGrupo";
import { NOME_MOTIVO, NOME_SITUACAO, partesDataHora } from "./situacaoLogin";

/** Linhas por chamada: abaixo do teto de página do Spring (2000). */
const POR_PAGINA = 200;

const CABECALHO = [
  "Nome",
  "Nome social",
  "E-mail de login",
  "Perfis",
  "Grupos",
  "Acesso individual",
  "Sem acesso em",
  "Situação do login",
  "Último acesso",
];

function situacao(u: UsuarioListaResponse): string {
  const nome = NOME_SITUACAO[u.situacao];
  return u.situacao === "DESATIVADO" && u.motivoDesativacao
    ? `${nome} (${NOME_MOTIVO[u.motivoDesativacao]})`
    : nome;
}

function ultimoAcesso(iso: string | null): string {
  if (!iso) return "";
  const { data, hora } = partesDataHora(iso);
  return `${data} ${hora}`.trim();
}

function linha(u: UsuarioListaResponse): string[] {
  return [
    u.nome,
    u.nomeSocial ?? "",
    u.email,
    u.perfis.map(nomeDoPerfil).join(", "),
    u.grupos.map((g) => (g.ativo ? g.nome : `${g.nome} (inativo)`)).join(", "),
    u.perfisComAcessoIndividual.map(nomeDoPerfil).join(", "),
    u.perfisSemAcesso.map(nomeDoPerfil).join(", "),
    situacao(u),
    ultimoAcesso(u.ultimoAcesso),
  ];
}

/**
 * Exporta todos os usuários do filtro aplicado, e não só a página da tela,
 * em CSV que abre no Excel. Sem e-mail pessoal: a lista só o tem mascarado.
 */
export async function exportarUsuarios(
  filtro: Omit<FiltroUsuariosParams, "page" | "size">,
): Promise<number> {
  const usuarios: UsuarioListaResponse[] = [];
  for (let page = 0; ; page++) {
    const resposta = await usuarioApi.listar({ ...filtro, page, size: POR_PAGINA });
    usuarios.push(...resposta.content);
    if (resposta.content.length < POR_PAGINA || usuarios.length >= resposta.totalElements) break;
  }
  const agora = new Date();
  const doisDigitos = (n: number) => String(n).padStart(2, "0");
  const hoje = `${agora.getFullYear()}-${doisDigitos(agora.getMonth() + 1)}-${doisDigitos(agora.getDate())}`;
  exportarCsv(`Usuários ${hoje}`, [CABECALHO, ...usuarios.map(linha)]);
  return usuarios.length;
}
