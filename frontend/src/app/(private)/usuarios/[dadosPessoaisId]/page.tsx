"use client";

import { useState } from "react";
import NextLink from "next/link";
import { useParams } from "next/navigation";
import { Alert, Box, Button, Skeleton, Tab, Tabs } from "@mui/material";
import PersonIcon from "@mui/icons-material/Person";
import MailOutlineIcon from "@mui/icons-material/MailOutline";
import BadgeOutlinedIcon from "@mui/icons-material/BadgeOutlined";
import ChevronRightIcon from "@mui/icons-material/ChevronRight";
import LockResetIcon from "@mui/icons-material/LockReset";
import PersonOffOutlinedIcon from "@mui/icons-material/PersonOffOutlined";
import HowToRegOutlinedIcon from "@mui/icons-material/HowToRegOutlined";
import ContainerSection from "@/components/containerSection/containerSection";
import PageScaffold from "@/components/pageScaffold/PageScaffold";
import { useBreadcrumbOverride } from "@/contexts/BreadcrumbContext";
import { RoutesEnum } from "@/enums";
import { useUsuario } from "@/hooks/useUsuarios";
import { OrigemCadastroResponse, UsuarioDetalheResponse } from "@/services/domains/usuario";
import { iniciais } from "@/utils/utils";
import { nomeDoPerfil } from "../../grupos-usuarios/perfisDeGrupo";
import { AcaoLogin, DialogoAcaoLogin } from "../acoesLogin";
import {
  BadgeSituacao,
  NOME_MOTIVO,
  NOME_SITUACAO,
  ultimoAcessoPorExtenso,
} from "../situacaoLogin";
import AbaAcessoEfetivo from "./_components/AbaAcessoEfetivo";
import AbaAcessosIndividuais from "./_components/AbaAcessosIndividuais";
import DialogoEmailPessoal from "./_components/DialogoEmailPessoal";
import SecaoPerfis from "./_components/SecaoPerfis";
import * as S from "./styles";

// ─── Tipos ────────────────────────────────────────────────────────────────────

type TabKey = "geral" | "acessoEfetivo" | "acessosIndividuais";

const LABEL_ABA: Record<TabKey, string> = {
  geral: "Visão geral",
  acessoEfetivo: "Acesso efetivo",
  acessosIndividuais: "Acessos individuais",
};

const ORIGEM: Record<
  OrigemCadastroResponse["tipo"],
  { rotulo: string; href?: (id: number) => string }
> = {
  ALUNO: { rotulo: "Aluno", href: (id) => `${RoutesEnum.ALUNO_DETALHE}/${id}` },
  PROFESSOR: { rotulo: "Professor", href: (id) => `${RoutesEnum.PROFESSOR_CADASTRO}?id=${id}` },
  SECRETARIO: { rotulo: "Secretário", href: () => RoutesEnum.SECRETARIO_LISTA },
  RESPONSAVEL: { rotulo: "Responsável" },
};

// ─── Helpers ──────────────────────────────────────────────────────────────────

function nomeExibido(usuario: UsuarioDetalheResponse) {
  return usuario.nomeSocial?.trim() || usuario.nome;
}

function situacaoPorExtenso(usuario: UsuarioDetalheResponse) {
  if (usuario.situacao === "DESATIVADO" && usuario.motivoDesativacao) {
    return `Desativado: ${NOME_MOTIVO[usuario.motivoDesativacao]}`;
  }
  return NOME_SITUACAO[usuario.situacao];
}

// ─── Componentes auxiliares ───────────────────────────────────────────────────

function TabPanel({
  children,
  value,
  aba,
}: {
  children?: React.ReactNode;
  value: TabKey;
  aba: TabKey;
}) {
  return (
    <div
      role="tabpanel"
      hidden={value !== aba}
      id={`usuario-painel-${aba}`}
      aria-labelledby={`usuario-aba-${aba}`}
    >
      {value === aba && <Box sx={{ pt: 3 }}>{children}</Box>}
    </div>
  );
}

function InfoField({ label, children }: { label: string; children: React.ReactNode }) {
  return (
    <S.FieldItem>
      <div className="field-label">{label}</div>
      <div className="field-value">{children}</div>
    </S.FieldItem>
  );
}

function LinkOrigem({ origem }: { origem: OrigemCadastroResponse }) {
  const config = ORIGEM[origem.tipo];
  if (!config.href) return <span>{config.rotulo}</span>;
  return (
    <Button
      component={NextLink}
      href={config.href(origem.id)}
      size="small"
      endIcon={<ChevronRightIcon fontSize="small" />}
      sx={{ textTransform: "none", px: 0, minWidth: 0 }}
    >
      {config.rotulo}
    </Button>
  );
}

// ─── Cards da aba "Visão geral" ───────────────────────────────────────────────

function DadosLoginCard({
  usuario,
  onAlterarEmail,
}: {
  usuario: UsuarioDetalheResponse;
  onAlterarEmail: () => void;
}) {
  const { acoes } = usuario;
  const semEmailPessoal =
    !usuario.emailPessoalMascarado && !acoes.bloqueio && usuario.situacao !== "DESATIVADO";

  return (
    <ContainerSection title="Dados de login">
      <S.FieldGrid>
        <InfoField label="E-mail de login">{usuario.email}</InfoField>
        <InfoField label="E-mail pessoal">
          <S.ValorComAcao>
            {usuario.emailPessoalMascarado ?? <span className="field-vazio">Não cadastrado</span>}
            {acoes.alterarEmailPessoal && (
              <S.LinkButton type="button" onClick={onAlterarEmail}>
                {usuario.emailPessoalMascarado ? "Alterar" : "Cadastrar"}
              </S.LinkButton>
            )}
          </S.ValorComAcao>
        </InfoField>
        <InfoField label="Situação">{situacaoPorExtenso(usuario)}</InfoField>
        <InfoField label="Último acesso">
          {usuario.ultimoAcesso ? (
            ultimoAcessoPorExtenso(usuario.ultimoAcesso)
          ) : (
            <span className="field-vazio">Sem registro</span>
          )}
        </InfoField>
        {nomeExibido(usuario) !== usuario.nome && (
          <InfoField label="Nome civil">{usuario.nome}</InfoField>
        )}
        <InfoField label="Cadastro de origem">
          {usuario.origens.length === 0 ? (
            <span className="field-vazio">—</span>
          ) : (
            <S.BadgeRow>
              {usuario.origens.map((origem) => (
                <LinkOrigem key={`${origem.tipo}-${origem.id}`} origem={origem} />
              ))}
            </S.BadgeRow>
          )}
        </InfoField>
      </S.FieldGrid>

      {acoes.bloqueio && <Alert severity="info">{acoes.bloqueio}</Alert>}
      {semEmailPessoal && (
        <Alert severity="warning">
          Sem e-mail pessoal no cadastro: não há para onde enviar o link de senha.
          {acoes.alterarEmailPessoal && " Cadastre um para poder redefinir a senha."}
        </Alert>
      )}
      {usuario.motivoDesativacao === "SEM_PERFIL" && !acoes.bloqueio && (
        <Alert severity="info">
          O login volta sozinho quando a pessoa for cadastrada de novo na área de origem.
        </Alert>
      )}
    </ContainerSection>
  );
}

// ─── Ações de login (topo da página) ──────────────────────────────────────────

function AcoesLogin({
  usuario,
  onAcao,
}: {
  usuario: UsuarioDetalheResponse;
  onAcao: (acao: AcaoLogin) => void;
}) {
  const { acoes } = usuario;
  if (acoes.bloqueio) return null;
  if (!acoes.desativar && !acoes.reativar && !acoes.redefinirSenha) return null;
  return (
    <Box sx={{ display: "flex", flexWrap: "wrap", gap: 1 }}>
      {acoes.redefinirSenha && (
        <Button
          variant="outlined"
          size="small"
          startIcon={<LockResetIcon />}
          onClick={() => onAcao("redefinirSenha")}
        >
          Redefinir senha
        </Button>
      )}
      {acoes.desativar && (
        <Button
          variant="outlined"
          color="error"
          size="small"
          startIcon={<PersonOffOutlinedIcon />}
          onClick={() => onAcao("desativar")}
        >
          Desativar login
        </Button>
      )}
      {acoes.reativar && (
        <Button
          variant="contained"
          color="success"
          size="small"
          startIcon={<HowToRegOutlinedIcon />}
          onClick={() => onAcao("reativar")}
        >
          Reativar login
        </Button>
      )}
    </Box>
  );
}

// ─── Página ───────────────────────────────────────────────────────────────────

export default function UsuarioDetalhePage() {
  const params = useParams<{ dadosPessoaisId: string }>();
  const dadosPessoaisId = Number(params.dadosPessoaisId);
  const idValido = !Number.isNaN(dadosPessoaisId);
  const { usuario, loading, error } = useUsuario(idValido ? dadosPessoaisId : null);
  useBreadcrumbOverride(usuario ? nomeExibido(usuario) : undefined);

  const [confirmando, setConfirmando] = useState<AcaoLogin | null>(null);
  const [editandoEmail, setEditandoEmail] = useState(false);
  const [activeTab, setActiveTab] = useState<TabKey>("geral");

  if (error || (!loading && !usuario) || !idValido) {
    return (
      <PageScaffold title="Usuário">
        <Alert severity="error">{error ?? "Usuário não encontrado."}</Alert>
      </PageScaffold>
    );
  }

  const abas: TabKey[] = [
    "geral",
    ...(usuario?.secoes.acessoEfetivo ? ["acessoEfetivo" as const] : []),
    ...(usuario?.acessosIndividuais ? ["acessosIndividuais" as const] : []),
  ];
  const mostraPerfis = !!usuario?.secoes.perfis && usuario.perfisDeFuncao.length > 0;

  return (
    <PageScaffold
      title={loading || !usuario ? "Carregando..." : nomeExibido(usuario)}
      description="Login, perfis e acessos da pessoa"
      actions={usuario ? <AcoesLogin usuario={usuario} onAcao={setConfirmando} /> : undefined}
    >
      <S.PageStack>
        <S.ProfileHeaderCard>
          <S.InitialsAvatar>
            {loading || !usuario ? <PersonIcon /> : iniciais(nomeExibido(usuario))}
          </S.InitialsAvatar>

          <S.ProfileHeaderInfo>
            {loading || !usuario ? (
              <>
                <Skeleton variant="text" width={200} height={32} />
                <Skeleton variant="text" width={280} />
              </>
            ) : (
              <>
                <div className="nome-linha">
                  <span className="nome">{nomeExibido(usuario)}</span>
                  <BadgeSituacao situacao={usuario.situacao} motivo={usuario.motivoDesativacao} />
                </div>
                <S.ProfileMetaRow>
                  <span>
                    <MailOutlineIcon fontSize="small" />
                    {usuario.email}
                  </span>
                  <span>
                    <BadgeOutlinedIcon fontSize="small" />
                    {usuario.perfis.length > 0
                      ? usuario.perfis.map(nomeDoPerfil).join(" · ")
                      : "Sem perfil"}
                  </span>
                </S.ProfileMetaRow>
              </>
            )}
          </S.ProfileHeaderInfo>
        </S.ProfileHeaderCard>

        {usuario && (
          <Box>
            <Box sx={{ borderBottom: 1, borderColor: "divider" }}>
              <Tabs value={activeTab} onChange={(_e, v: TabKey) => setActiveTab(v)}>
                {abas.map((aba) => (
                  <Tab
                    key={aba}
                    value={aba}
                    label={LABEL_ABA[aba]}
                    id={`usuario-aba-${aba}`}
                    aria-controls={`usuario-painel-${aba}`}
                    sx={{ textTransform: "none" }}
                  />
                ))}
              </Tabs>
            </Box>

            <TabPanel value={activeTab} aba="geral">
              <S.TwoColumnGrid>
                <div className="col">
                  <DadosLoginCard usuario={usuario} onAlterarEmail={() => setEditandoEmail(true)} />
                </div>
                {mostraPerfis && (
                  <div className="col">
                    <SecaoPerfis usuario={usuario} />
                  </div>
                )}
              </S.TwoColumnGrid>
            </TabPanel>

            {usuario.secoes.acessoEfetivo && (
              <TabPanel value={activeTab} aba="acessoEfetivo">
                <AbaAcessoEfetivo dadosPessoaisId={usuario.dadosPessoaisId} />
              </TabPanel>
            )}

            {usuario.acessosIndividuais && (
              <TabPanel value={activeTab} aba="acessosIndividuais">
                <AbaAcessosIndividuais
                  dadosPessoaisId={usuario.dadosPessoaisId}
                  secao={usuario.acessosIndividuais}
                />
              </TabPanel>
            )}
          </Box>
        )}
      </S.PageStack>

      <DialogoAcaoLogin
        alvo={
          usuario
            ? {
                dadosPessoaisId: usuario.dadosPessoaisId,
                nome: nomeExibido(usuario),
                situacao: usuario.situacao,
                emailPessoalMascarado: usuario.emailPessoalMascarado,
              }
            : null
        }
        acao={confirmando}
        onClose={() => setConfirmando(null)}
      />
      {usuario && (
        <DialogoEmailPessoal
          usuario={usuario}
          aberto={editandoEmail}
          onClose={() => setEditandoEmail(false)}
        />
      )}
    </PageScaffold>
  );
}
