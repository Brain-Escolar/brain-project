"use client";

import { useState } from "react";
import NextLink from "next/link";
import { Alert, Box, Chip, CircularProgress, Typography } from "@mui/material";
import TuneOutlinedIcon from "@mui/icons-material/TuneOutlined";
import SegmentedControl from "@/components/segmentedControl/segmentedControl";
import { RoutesEnum } from "@/enums";
import { PerfilNomeEnum } from "@/enums/PerfilNomeEnum";
import {
  useAcessosIndividuaisDoUsuario,
  useSalvarAcessosIndividuaisDoUsuario,
} from "@/hooks/useUsuarios";
import { AcessosIndividuaisSecaoResponse } from "@/services/domains/usuario";
import EditorAcessos from "../../../grupos-usuarios/_components/EditorAcessos";
import { nomeDoPerfil } from "../../../grupos-usuarios/perfisDeGrupo";
import * as S from "../styles";

/**
 * Aba Acessos individuais (docs/permissoes.md, D59): telas e ações que a
 * pessoa recebe além dos grupos dela, um perfil por vez. É o mesmo editor da
 * página que se abre pela aba Pessoas de um grupo, agora a partir da pessoa.
 * Com bloqueio (o próprio acesso, ou fora do alcance), a aba só explica.
 */
export default function AbaAcessosIndividuais({
  dadosPessoaisId,
  secao,
}: {
  dadosPessoaisId: number;
  secao: AcessosIndividuaisSecaoResponse;
}) {
  const [perfilEscolhido, setPerfilEscolhido] = useState<PerfilNomeEnum | null>(null);
  const perfil = secao.perfis.find((p) => p === perfilEscolhido) ?? secao.perfis[0] ?? null;
  const bloqueado = !!secao.bloqueio;
  const { acessos, loading, error } = useAcessosIndividuaisDoUsuario(
    dadosPessoaisId,
    bloqueado ? null : perfil,
  );
  const salvar = useSalvarAcessosIndividuaisDoUsuario();

  if (secao.perfis.length === 0) {
    return (
      <S.EmptyState>
        <TuneOutlinedIcon fontSize="large" />
        <Typography variant="body1" fontWeight={600}>
          Sem perfil para configurar
        </Typography>
        <Typography variant="body2" color="text.secondary">
          O administrador recebe tudo o que o perfil permite e não tem acesso individual.
        </Typography>
      </S.EmptyState>
    );
  }

  if (bloqueado) {
    return (
      <Alert severity="info">
        {secao.bloqueio} O que a pessoa abre hoje aparece na aba Acesso efetivo.
      </Alert>
    );
  }

  return (
    <S.PageStack>
      {secao.perfis.length > 1 && (
        <Box>
          <SegmentedControl
            ariaLabel="Perfil"
            value={perfil!}
            options={secao.perfis.map((p) => ({ value: p, label: nomeDoPerfil(p) }))}
            onChange={setPerfilEscolhido}
          />
        </Box>
      )}

      {loading || !perfil ? (
        <Box sx={{ display: "flex", justifyContent: "center", py: 4 }}>
          <CircularProgress />
        </Box>
      ) : error || !acessos ? (
        <Alert severity="error">{error ?? "Erro ao carregar os acessos individuais."}</Alert>
      ) : (
        <>
          <Box>
            <Typography variant="subtitle2" component="h2" sx={{ mb: 0.5 }}>
              Grupos no perfil {nomeDoPerfil(perfil)}
            </Typography>
            {acessos.grupos.length > 0 ? (
              <Box sx={{ display: "flex", gap: 1, flexWrap: "wrap" }}>
                {acessos.grupos.map((g) => (
                  <Chip
                    key={g.id}
                    size="small"
                    clickable
                    component={NextLink}
                    href={`${RoutesEnum.GRUPOS_USUARIOS}/${g.id}`}
                    label={g.ativo ? g.nome : `${g.nome} (inativo)`}
                    variant={g.ativo ? "filled" : "outlined"}
                  />
                ))}
              </Box>
            ) : (
              <Typography variant="body2" color="text.secondary">
                Nenhum grupo neste perfil.
              </Typography>
            )}
          </Box>

          <Alert severity="info">
            {acessos.grupos.some((g) => g.ativo)
              ? "Os acessos individuais somam aos dos grupos. O que já vem de um grupo aparece marcado e travado; para mudar, edite o grupo."
              : `Sem nenhum grupo ativo no perfil ${nomeDoPerfil(perfil)}, só os acessos individuais valem para esta pessoa.`}
          </Alert>

          <EditorAcessos
            key={perfil}
            perfil={perfil}
            salvos={[...acessos.telas, ...acessos.controles]}
            herdados={acessos.herdados}
            salvando={salvar.isPending}
            onSalvar={(dados) => salvar.mutate({ dadosPessoaisId, perfil, dados })}
          />
        </>
      )}
    </S.PageStack>
  );
}
