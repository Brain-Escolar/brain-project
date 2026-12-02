"use client";

import * as React from "react";
import Link from "next/link";
import { Badge, ButtonBase, Tooltip, Typography } from "@mui/material";
import Box from "@mui/material/Box";
import { alpha } from "@mui/material/styles";
import ChevronRightRounded from "@mui/icons-material/ChevronRightRounded";

interface ItemDoRailProps {
  texto: string;
  icone: React.JSX.Element;
  /** A tela atual é esta (ou está dentro deste módulo). */
  ativo: boolean;
  /** Rail expandido: ícone e nome lado a lado. Recolhido: nome embaixo do ícone. */
  expandido: boolean;
  badge?: number;
  /** Link direto para uma tela. */
  href?: string;
  /** Módulo: abre o painel com as telas dele. */
  moduloId?: string;
  painelAberto?: boolean;
  onAbrirModulo?: () => void;
}

/**
 * Uma entrada do rail. O nome fica sempre em uma linha; se não couber, termina
 * em reticências e o nome inteiro aparece num tooltip ao passar o mouse ou focar
 * pelo teclado. Sem corte, não há tooltip.
 */
export function ItemDoRail({
  texto,
  icone,
  ativo,
  expandido,
  badge = 0,
  href,
  moduloId,
  painelAberto = false,
  onAbrirModulo,
}: ItemDoRailProps) {
  const rotuloRef = React.useRef<HTMLSpanElement>(null);
  const [cortado, setCortado] = React.useState(false);
  const medir = () => {
    const el = rotuloRef.current;
    setCortado(!!el && el.scrollWidth > el.clientWidth + 1);
  };

  const ehModulo = !!moduloId;
  const destaque = ativo || painelAberto;

  const conteudo = (
    <>
      <Box
        className="pilula"
        sx={(theme) => ({
          width: expandido ? 32 : 48,
          height: expandido ? 32 : 26,
          borderRadius: "13px",
          display: "grid",
          placeItems: "center",
          flex: "none",
          transition: "background-color 0.15s ease, color 0.15s ease",
          ...(!expandido && ativo
            ? { bgcolor: "primary.main", color: "primary.contrastText" }
            : !expandido && painelAberto
              ? { bgcolor: alpha(theme.palette.primary.main, 0.12), color: "primary.main" }
              : {}),
        })}
      >
        <Badge
          badgeContent={badge}
          color="error"
          max={99}
          sx={{ "& .MuiBadge-badge": { fontSize: 10, height: 16, minWidth: 16, px: 0.5 } }}
        >
          {React.cloneElement(icone, { sx: { fontSize: 22, color: "inherit" } })}
        </Badge>
      </Box>
      <Typography
        ref={rotuloRef}
        component="span"
        noWrap
        sx={{
          display: "block",
          width: expandido ? "auto" : "100%",
          flex: expandido ? 1 : "none",
          px: expandido ? 0 : 0.25,
          fontSize: expandido ? 14 : 12,
          lineHeight: 1.2,
          fontWeight: destaque ? 600 : expandido ? 500 : 600,
          color: "inherit",
          textAlign: expandido ? "left" : "center",
        }}
      >
        {texto}
      </Typography>
      {ehModulo && expandido && (
        <ChevronRightRounded sx={{ fontSize: 20, color: "text.secondary", flex: "none" }} />
      )}
    </>
  );

  const raizSx = (theme: import("@mui/material/styles").Theme) => ({
    display: "flex",
    flexDirection: expandido ? ("row" as const) : ("column" as const),
    alignItems: "center",
    gap: expandido ? 1.25 : 0.25,
    width: "100%",
    minHeight: expandido ? 40 : 48,
    px: expandido ? 1 : 0.25,
    py: expandido ? 0 : 0.5,
    borderRadius: "12px",
    flex: "none",
    color: destaque ? "primary.main" : "text.secondary",
    textDecoration: "none",
    "&:hover": {
      color: destaque ? "primary.main" : "text.primary",
      ...(expandido ? { bgcolor: "action.hover" } : {}),
    },
    ...(!expandido && !ativo && !painelAberto
      ? { "&:hover .pilula": { bgcolor: "action.hover" } }
      : {}),
    ...(expandido && destaque ? { bgcolor: alpha(theme.palette.primary.main, 0.12) } : {}),
    "&.Mui-focusVisible": {
      outline: `2px solid ${theme.palette.primary.main}`,
      outlineOffset: -2,
    },
  });

  const comum = {
    "data-item-rail": "",
    "aria-label": badge > 0 ? `${texto} (${badge} não lidas)` : texto,
    onMouseEnter: medir,
    onFocus: medir,
    sx: raizSx,
  };

  return (
    <Tooltip title={cortado ? texto : ""} placement="right" arrow enterDelay={150}>
      {ehModulo ? (
        <ButtonBase
          {...comum}
          data-modulo={moduloId}
          aria-haspopup="true"
          aria-expanded={painelAberto}
          onClick={onAbrirModulo}
        >
          {conteudo}
        </ButtonBase>
      ) : (
        <ButtonBase
          {...comum}
          LinkComponent={Link}
          href={href ?? "#"}
          aria-current={ativo ? "page" : undefined}
        >
          {conteudo}
        </ButtonBase>
      )}
    </Tooltip>
  );
}
