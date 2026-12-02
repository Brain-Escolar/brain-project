"use client";

import * as React from "react";
import Link from "next/link";
import { ButtonBase, IconButton, Tooltip, Typography } from "@mui/material";
import Box from "@mui/material/Box";
import { alpha } from "@mui/material/styles";
import CloseRounded from "@mui/icons-material/CloseRounded";
import PushPinOutlined from "@mui/icons-material/PushPinOutlined";
import PushPin from "@mui/icons-material/PushPin";
import type { MenuModule, MenuSection, RouteConfig } from "@/constants/routesConfig";
import { rotaEstaAtiva } from "./rotaAtiva";

interface PainelDoModuloProps {
  modulo: MenuModule;
  rotas: RouteConfig[];
  setores: MenuSection[];
  pathname: string;
  fixo: boolean;
  onAlternarFixo: () => void;
  onFechar: () => void;
  onNavegar: () => void;
  onKeyDown: (e: React.KeyboardEvent<HTMLElement>) => void;
}

export const LARGURA_PAINEL = 272;
const LARGURA_PAINEL_DUAS_COLUNAS = 540;

/**
 * As telas de um módulo, por setor. Flutuante (o padrão), abre por cima da
 * página e em duas colunas quando o módulo tem setores; fixado, fica ao lado da
 * página numa coluna só.
 */
export function PainelDoModulo({
  modulo,
  rotas,
  setores,
  pathname,
  fixo,
  onAlternarFixo,
  onFechar,
  onNavegar,
  onKeyDown,
}: PainelDoModuloProps) {
  const duasColunas = !fixo && setores.length > 1;

  const renderRota = (rota: RouteConfig) => {
    const ativa = rotaEstaAtiva(pathname, rota.router);
    return (
      <ButtonBase
        key={rota.router}
        LinkComponent={Link}
        href={rota.router}
        data-item-painel=""
        aria-current={ativa ? "page" : undefined}
        onClick={onNavegar}
        sx={(theme) => ({
          display: "flex",
          alignItems: "center",
          justifyContent: "flex-start",
          gap: 1.25,
          width: "100%",
          minHeight: 40,
          px: 1.25,
          borderRadius: "10px",
          color: ativa ? "primary.main" : "text.primary",
          bgcolor: ativa ? alpha(theme.palette.primary.main, 0.12) : "transparent",
          textAlign: "left",
          "&:hover": { bgcolor: ativa ? alpha(theme.palette.primary.main, 0.16) : "action.hover" },
          "&.Mui-focusVisible": {
            outline: `2px solid ${theme.palette.primary.main}`,
            outlineOffset: -2,
          },
        })}
      >
        {React.cloneElement(rota.icon, {
          sx: { fontSize: 20, color: ativa ? "primary.main" : "text.secondary" },
        })}
        <Typography sx={{ fontSize: 14, fontWeight: ativa ? 600 : 500, color: "inherit" }}>
          {rota.text}
        </Typography>
      </ButtonBase>
    );
  };

  return (
    <Box
      role="region"
      aria-label={modulo.text}
      onKeyDown={onKeyDown}
      sx={(theme) => ({
        width: duasColunas ? LARGURA_PAINEL_DUAS_COLUNAS : LARGURA_PAINEL,
        flex: "none",
        display: "flex",
        flexDirection: "column",
        bgcolor: "background.paper",
        ...(fixo
          ? {}
          : {
              position: "absolute",
              left: "100%",
              top: 0,
              bottom: 0,
              zIndex: theme.zIndex.appBar - 1,
              border: "1px solid",
              borderColor: "divider",
              borderLeft: 0,
              borderRadius: "0 20px 20px 0",
              boxShadow: "14px 0 30px -10px rgba(15, 23, 42, 0.28)",
            }),
      })}
    >
      <Box sx={{ display: "flex", alignItems: "center", gap: 0.5, pl: 2, pr: 0.75, pt: 1.25 }}>
        <Typography sx={{ flex: 1, fontSize: 16, fontWeight: 700 }}>{modulo.text}</Typography>
        <Tooltip title={fixo ? "Soltar painel" : "Fixar painel ao lado da página"}>
          <IconButton
            onClick={onAlternarFixo}
            aria-pressed={fixo}
            aria-label={fixo ? "Soltar painel" : "Fixar painel"}
            sx={{ color: fixo ? "primary.main" : "text.secondary" }}
          >
            {fixo ? <PushPin fontSize="small" /> : <PushPinOutlined fontSize="small" />}
          </IconButton>
        </Tooltip>
        <Tooltip title="Fechar (Esc)">
          <IconButton
            onClick={onFechar}
            aria-label="Fechar painel"
            sx={{ color: "text.secondary" }}
          >
            <CloseRounded fontSize="small" />
          </IconButton>
        </Tooltip>
      </Box>

      <Box sx={{ flex: 1, overflowY: "auto", px: 1.25, pb: 1.5 }}>
        {setores.length > 0 ? (
          <Box
            sx={{
              display: "grid",
              gridTemplateColumns: duasColunas ? "repeat(2, minmax(0, 1fr))" : "minmax(0, 1fr)",
              columnGap: 1.5,
            }}
          >
            {setores.map((setor) => (
              <Box key={setor.id}>
                <Typography
                  sx={{
                    fontSize: 12,
                    fontWeight: 600,
                    color: "text.secondary",
                    px: 1.25,
                    pt: 1.5,
                    pb: 0.5,
                  }}
                >
                  {setor.text}
                </Typography>
                {setor.routes.map(renderRota)}
              </Box>
            ))}
          </Box>
        ) : (
          <Box sx={{ pt: 1 }}>{rotas.map(renderRota)}</Box>
        )}
      </Box>
    </Box>
  );
}
