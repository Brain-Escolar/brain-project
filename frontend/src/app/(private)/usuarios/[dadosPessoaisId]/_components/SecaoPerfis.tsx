"use client";

import { useState } from "react";
import {
  Alert,
  Box,
  Button,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Tooltip,
  Typography,
} from "@mui/material";
import AddIcon from "@mui/icons-material/Add";
import RemoveCircleOutlineIcon from "@mui/icons-material/RemoveCircleOutline";
import Badge from "@/components/badge";
import ContainerSection from "@/components/containerSection/containerSection";
import { PerfilNomeEnum } from "@/enums/PerfilNomeEnum";
import { usePerfilMutations, usePreviaPerfil } from "@/hooks/useUsuarios";
import {
  PerfilDeFuncaoResponse,
  PreviaPerfilResponse,
  UsuarioDetalheResponse,
} from "@/services/domains/usuario";
import { nomeDoPerfil } from "../../../grupos-usuarios/perfisDeGrupo";
import * as S from "../styles";
import { ListaDeAcessos, ListaServidor } from "./ListaDeAcessos";

/**
 * Conceder e remover os perfis de função (USUARIO.PERFIS.GERENCIAR). Cada ação
 * abre um diálogo que mostra o que muda antes de confirmar (RU3, RU9, RU10).
 */
export default function SecaoPerfis({ usuario }: { usuario: UsuarioDetalheResponse }) {
  const [alterando, setAlterando] = useState<PerfilNomeEnum | null>(null);

  return (
    <ContainerSection title="Perfis" description="Perfis de função concedidos pela gestão.">
      <S.LinhaList>
        {usuario.perfisDeFuncao.map((linha) => (
          <S.LinhaCard key={linha.perfil}>
            <div className="info">
              <span className="nome">{nomeDoPerfil(linha.perfil)}</span>
              {linha.tem && <Badge $tone="success">Concedido</Badge>}
            </div>
            <AcaoDaLinha linha={linha} onClick={() => setAlterando(linha.perfil)} />
          </S.LinhaCard>
        ))}
      </S.LinhaList>

      {alterando && (
        <DialogoPerfil
          dadosPessoaisId={usuario.dadosPessoaisId}
          nome={usuario.nomeSocial?.trim() || usuario.nome}
          perfil={alterando}
          onClose={() => setAlterando(null)}
        />
      )}
    </ContainerSection>
  );
}

function AcaoDaLinha({ linha, onClick }: { linha: PerfilDeFuncaoResponse; onClick: () => void }) {
  const botao = (
    <Button
      size="small"
      variant="outlined"
      color={linha.tem ? "error" : "primary"}
      startIcon={linha.tem ? <RemoveCircleOutlineIcon /> : <AddIcon />}
      onClick={onClick}
      disabled={!linha.podeAlterar}
    >
      {linha.tem ? "Remover" : "Conceder"}
    </Button>
  );
  if (linha.podeAlterar || !linha.bloqueio) return botao;
  // Botão desabilitado não dispara o tooltip: o span recebe o hover.
  return (
    <Tooltip title={linha.bloqueio}>
      <span>{botao}</span>
    </Tooltip>
  );
}

function DialogoPerfil({
  dadosPessoaisId,
  nome,
  perfil,
  onClose,
}: {
  dadosPessoaisId: number;
  nome: string;
  perfil: PerfilNomeEnum;
  onClose: () => void;
}) {
  const { previa, loading, error } = usePreviaPerfil(dadosPessoaisId, perfil);
  const { conceder, remover } = usePerfilMutations();
  const pendente = conceder.isPending || remover.isPending;
  const nomePerfil = nomeDoPerfil(perfil);
  const removendo = !!previa && !previa.concessao;

  async function confirmar() {
    if (!previa) return;
    const mutacao = previa.concessao ? conceder : remover;
    try {
      await mutacao.mutateAsync({ dadosPessoaisId, perfil });
      onClose();
    } catch {
      // O toast com o motivo já saiu no onError da mutação.
    }
  }

  return (
    <Dialog open onClose={onClose} maxWidth="sm" fullWidth scroll="paper">
      <DialogTitle>{removendo ? `Remover perfil ${nomePerfil}` : `Conceder perfil ${nomePerfil}`}</DialogTitle>
      <DialogContent dividers>
        {loading && (
          <Box sx={{ display: "flex", justifyContent: "center", py: 3 }}>
            <CircularProgress size={22} />
          </Box>
        )}
        {error && <Alert severity="error">{error}</Alert>}
        {previa && <ConteudoPrevia previa={previa} nome={nome} />}
      </DialogContent>
      <DialogActions>
        <Button variant="outlined" color="inherit" onClick={onClose} disabled={pendente}>
          Cancelar
        </Button>
        <Button
          variant="contained"
          color={removendo ? "error" : "primary"}
          onClick={confirmar}
          disabled={!previa || !!previa.bloqueio || pendente}
          startIcon={pendente ? <CircularProgress size={16} /> : undefined}
        >
          {pendente
            ? removendo
              ? "Removendo..."
              : "Concedendo..."
            : removendo
              ? "Remover"
              : "Conceder"}
        </Button>
      </DialogActions>
    </Dialog>
  );
}

function ConteudoPrevia({ previa, nome }: { previa: PreviaPerfilResponse; nome: string }) {
  const temSensivel =
    previa.controles.some((c) => c.sensivel) || previa.servidor.some((a) => a.sensivel);

  return (
    <Box sx={{ display: "flex", flexDirection: "column", gap: 2 }}>
      {previa.bloqueio && <Alert severity="info">{previa.bloqueio}</Alert>}

      {previa.concessao ? (
        <>
          {previa.tetoDoAdmin && (
            <Alert severity="warning">
              O administrador não passa por grupo: {nome} vai abrir tudo o que o perfil permite,
              inclusive a gestão de acessos de todo mundo.
            </Alert>
          )}
          {previa.gruposQueVoltam.length > 0 && (
            <Alert severity="info">
              {nome} volta aos grupos de antes:{" "}
              <strong>{previa.gruposQueVoltam.map((g) => g.nome).join(", ")}</strong>. Não entra no
              grupo padrão, para a restrição de antes não se perder.
              {previa.acessoIndividualVolta && " O acesso individual antigo também volta."}
            </Alert>
          )}
          {previa.gruposQueVoltam.length === 0 && previa.grupoPadrao && (
            <Typography variant="body2">
              {nome} entra no grupo <strong>{previa.grupoPadrao.nome}</strong>
              {previa.grupoPadrao.ativo ? "." : ", que está inativo e não dá acesso por enquanto."}
              {previa.acessoIndividualVolta && " O acesso individual antigo volta a valer."}
            </Typography>
          )}
          {!previa.tetoDoAdmin && previa.gruposQueVoltam.length === 0 && !previa.grupoPadrao && (
            <Alert severity="warning">
              O perfil não tem grupo padrão: {nome} fica sem nenhuma tela dele até entrar num grupo.
            </Alert>
          )}
          {previa.criaCadastroSecretario && (
            <Typography variant="body2">
              {nome} passa a fazer parte da equipe do CRM e pode receber leads da fila.
            </Typography>
          )}
          {temSensivel && (
            <Alert severity="warning">
              Este perfil dá acesso a dado sensível de alunos ou famílias (itens marcados abaixo).
            </Alert>
          )}
        </>
      ) : (
        <>
          <Typography variant="body2">
            Os grupos de {nome} neste perfil ficam guardados e voltam se o perfil for concedido de
            novo.
          </Typography>
          {previa.ultimaComPerfil && (
            <Alert severity="warning">
              Ninguém mais com login ativo fica com este perfil. Conversas e alertas endereçados a
              ele ficam sem quem os leia.
            </Alert>
          )}
          {previa.leadsAtivos != null && previa.leadsAtivos > 0 && (
            <Alert severity="warning">
              {previa.leadsAtivos === 1
                ? "1 lead ativo do CRM continua com a pessoa"
                : `${previa.leadsAtivos} leads ativos do CRM continuam com a pessoa`}{" "}
              até serem reatribuídos. Ela sai da distribuição da fila.
            </Alert>
          )}
        </>
      )}

      <Box>
        <Typography variant="subtitle2" sx={{ fontWeight: 600, mb: 1.5 }}>
          {previa.concessao ? "O que vai abrir" : "O que deixa de abrir"}
        </Typography>
        <ListaDeAcessos
          telas={previa.telas}
          controles={previa.controles}
          vazio={previa.concessao ? "Nenhuma tela pelos grupos." : "Nada pelos grupos."}
        />
      </Box>
      <Box>
        <Typography variant="subtitle2" sx={{ fontWeight: 600, mb: 0.5 }}>
          Direto no servidor, pelo perfil
        </Typography>
        <ListaServidor areas={previa.servidor} />
      </Box>
    </Box>
  );
}
