"use client";

import { useState } from "react";
import { Alert, Box, CircularProgress, Typography } from "@mui/material";
import LockOutlinedIcon from "@mui/icons-material/LockOutlined";
import Badge from "@/components/badge";
import ContainerSection from "@/components/containerSection/containerSection";
import SegmentedControl from "@/components/segmentedControl/segmentedControl";
import { PerfilNomeEnum } from "@/enums/PerfilNomeEnum";
import { useAcessoEfetivo } from "@/hooks/useUsuarios";
import { AcessoDoPerfilResponse } from "@/services/domains/usuario";
import { nomeDoPerfil } from "../../../grupos-usuarios/perfisDeGrupo";
import * as S from "../styles";
import { ListaDeAcessos, ListaServidor } from "./ListaDeAcessos";

/**
 * O que a pessoa abre em cada perfil, com a origem de cada item, e o que o
 * perfil abre direto no servidor (USUARIO.ACESSOS.VER).
 */
export default function AbaAcessoEfetivo({ dadosPessoaisId }: { dadosPessoaisId: number }) {
  const { acesso, loading, error } = useAcessoEfetivo(dadosPessoaisId, true);
  const [perfilEscolhido, setPerfilEscolhido] = useState<PerfilNomeEnum | null>(null);

  if (loading) {
    return (
      <Box sx={{ display: "flex", justifyContent: "center", py: 4 }}>
        <CircularProgress />
      </Box>
    );
  }

  if (error || !acesso) {
    return <Alert severity="error">{error ?? "Erro ao carregar o acesso efetivo."}</Alert>;
  }

  if (acesso.perfis.length === 0) {
    return (
      <S.EmptyState>
        <LockOutlinedIcon fontSize="large" />
        <Typography variant="body1" fontWeight={600}>
          Nenhum perfil
        </Typography>
        <Typography variant="body2" color="text.secondary">
          Sem perfil, a pessoa não abre nenhuma tela.
        </Typography>
      </S.EmptyState>
    );
  }

  const bloco =
    acesso.perfis.find((p) => p.perfil === perfilEscolhido) ?? acesso.perfis[0];

  return (
    <S.PageStack>
      {acesso.perfis.length > 1 && (
        <Box>
          <SegmentedControl
            ariaLabel="Perfil"
            value={bloco.perfil}
            options={acesso.perfis.map((p) => ({ value: p.perfil, label: nomeDoPerfil(p.perfil) }))}
            onChange={setPerfilEscolhido}
          />
        </Box>
      )}

      <BlocoDoPerfil bloco={bloco} />

      {acesso.gruposGuardados.length > 0 && (
        <Alert severity="info">
          Grupos guardados de perfis que a pessoa não tem mais:{" "}
          {acesso.gruposGuardados.map((g) => `${g.nome} (${nomeDoPerfil(g.perfil)})`).join(", ")}.
          Voltam a valer se o perfil voltar.
        </Alert>
      )}
    </S.PageStack>
  );
}

function BlocoDoPerfil({ bloco }: { bloco: AcessoDoPerfilResponse }) {
  const gruposAtivos = bloco.grupos.filter((g) => g.ativo);
  const semAcesso = !bloco.tetoDoAdmin && bloco.telas.length === 0 && bloco.controles.length === 0;

  return (
    <S.TwoColumnGrid>
      <div className="col">
        <ContainerSection
          title="Telas e ações"
          description="O que a pessoa abre neste perfil e de onde vem cada item."
        >
          {semAcesso && (
            <Alert severity="warning">
              {gruposAtivos.length === 0
                ? "Sem grupo ativo nem acesso individual: a pessoa não abre nenhuma tela deste perfil."
                : "Os grupos ativos não liberam nenhuma tela neste perfil."}
            </Alert>
          )}
          <ListaDeAcessos telas={bloco.telas} controles={bloco.controles} vazio="Nenhuma tela." />
        </ContainerSection>
      </div>

      <div className="col">
        <ContainerSection title="Grupos">
          {bloco.tetoDoAdmin ? (
            <S.TextoVazio>
              O administrador não passa por grupo: recebe tudo o que o perfil permite.
            </S.TextoVazio>
          ) : bloco.grupos.length === 0 && !bloco.acessoIndividual ? (
            <S.TextoVazio>Nenhum grupo neste perfil.</S.TextoVazio>
          ) : (
            <S.LinhaList>
              {bloco.grupos.map((grupo) => (
                <S.LinhaCard key={grupo.id}>
                  <div className="info">
                    <span className="nome">{grupo.nome}</span>
                    {grupo.padrao && <Badge $tone="primary">Padrão</Badge>}
                  </div>
                  <Badge $tone={grupo.ativo ? "success" : "neutral"}>
                    {grupo.ativo ? "Ativo" : "Inativo"}
                  </Badge>
                </S.LinhaCard>
              ))}
              {bloco.acessoIndividual && (
                <S.LinhaCard>
                  <div className="info">
                    <span className="nome">Acesso individual</span>
                    <Badge $tone="primary">Individual</Badge>
                  </div>
                </S.LinhaCard>
              )}
            </S.LinhaList>
          )}
        </ContainerSection>

        <ContainerSection
          title="Direto no servidor"
          description="Áreas que o perfil abre sem depender de grupo."
        >
          <ListaServidor areas={bloco.servidor} />
        </ContainerSection>
      </div>
    </S.TwoColumnGrid>
  );
}
