"use client";

import {
  Button,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  DialogContentText,
  DialogTitle,
} from "@mui/material";
import { useUsuarioMutations } from "@/hooks/useUsuarios";
import { AcoesLoginResponse, SituacaoLogin } from "@/services/domains/usuario";

/** Ações de login da tela de Usuários, iguais na lista (menu da linha) e no detalhe. */
export type AcaoLogin = "desativar" | "reativar" | "redefinirSenha";

/** O que o diálogo precisa saber da pessoa, que a lista e o detalhe trazem. */
export interface AlvoAcaoLogin {
  dadosPessoaisId: number;
  nome: string;
  situacao: SituacaoLogin;
  emailPessoalMascarado: string | null;
}

const CONFIRMACAO: Record<
  AcaoLogin,
  {
    titulo: string;
    texto: (alvo: AlvoAcaoLogin) => string;
    botao: string;
    pendente: string;
    cor: "primary" | "error" | "success";
  }
> = {
  desativar: {
    titulo: "Desativar login",
    texto: (alvo) =>
      `${alvo.nome} deixa de entrar no sistema na hora, mesmo que esteja com ele aberto. Perfis, grupos e cadastros continuam como estão, e uma rematrícula não reativa um login desativado aqui.`,
    botao: "Desativar",
    pendente: "Desativando...",
    cor: "error",
  },
  reativar: {
    titulo: "Reativar login",
    texto: (alvo) =>
      `${alvo.nome} volta a entrar no sistema com os mesmos perfis e grupos de antes.`,
    botao: "Reativar",
    pendente: "Reativando...",
    cor: "success",
  },
  redefinirSenha: {
    titulo: "Redefinir senha",
    // O servidor escolhe o link pela situação; o texto acompanha.
    texto: (alvo) =>
      alvo.situacao === "AGUARDANDO_VERIFICACAO"
        ? `${alvo.nome} ainda não entrou no sistema. Enviaremos um link de primeiro acesso, válido por 72 horas, para a pessoa definir a senha. Um link enviado antes deixa de valer.`
        : `Enviaremos um link, válido por 1 hora, para ${alvo.nome} criar uma senha nova. A senha atual vale até a pessoa trocar, e um link enviado antes deixa de valer.`,
    botao: "Enviar link",
    pendente: "Enviando...",
    cor: "primary",
  },
};

/**
 * Por que "Redefinir senha" não está disponível, quando a pessoa pode ser
 * gerenciada. Nulo quando está disponível ou quando nada pode ser feito
 * (o motivo geral vem em `acoes.bloqueio`).
 */
export function motivoSemRedefinir(
  acoes: AcoesLoginResponse,
  situacao: SituacaoLogin,
): string | null {
  if (acoes.bloqueio || acoes.redefinirSenha) return null;
  if (situacao === "DESATIVADO") return "Reative o login antes.";
  return "Sem e-mail pessoal no cadastro.";
}

/** Confirmação das ações de login. Fecha sozinho quando a ação dá certo. */
export function DialogoAcaoLogin({
  alvo,
  acao,
  onClose,
}: {
  alvo: AlvoAcaoLogin | null;
  acao: AcaoLogin | null;
  onClose: () => void;
}) {
  const mutacoes = useUsuarioMutations();
  const mutacao = acao ? mutacoes[acao] : null;
  const pendente = mutacao?.isPending ?? false;
  const config = acao ? CONFIRMACAO[acao] : null;

  async function confirmar() {
    if (!mutacao || !alvo) return;
    try {
      await mutacao.mutateAsync(alvo.dadosPessoaisId);
      onClose();
    } catch {
      // O toast com o motivo já saiu no onError da mutação.
    }
  }

  return (
    <Dialog
      open={alvo !== null && acao !== null}
      onClose={pendente ? undefined : onClose}
      aria-labelledby="usuario-acao-titulo"
      aria-describedby="usuario-acao-texto"
    >
      {config && alvo && (
        <>
          <DialogTitle id="usuario-acao-titulo">{config.titulo}</DialogTitle>
          <DialogContent>
            <DialogContentText id="usuario-acao-texto">
              {config.texto(alvo)}
              {acao === "redefinirSenha" && alvo.emailPessoalMascarado && (
                <>
                  <br />
                  <br />
                  Destino: <strong>{alvo.emailPessoalMascarado}</strong>
                </>
              )}
            </DialogContentText>
          </DialogContent>
          <DialogActions>
            <Button variant="outlined" color="inherit" onClick={onClose} disabled={pendente}>
              Cancelar
            </Button>
            <Button
              variant="contained"
              color={config.cor}
              onClick={confirmar}
              disabled={pendente}
              startIcon={pendente ? <CircularProgress size={16} /> : undefined}
            >
              {pendente ? config.pendente : config.botao}
            </Button>
          </DialogActions>
        </>
      )}
    </Dialog>
  );
}
