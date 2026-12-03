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
  /** Rail expandido: ícone e nome lado a lado. Recolhido: só o ícone. */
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
 * Uma entrada do rail. Recolhido, mostra só o ícone, e o nome aparece num
 * tooltip ao passar o mouse ou focar pelo teclado. Expandido, o nome fica em
 * uma linha; se não couber, termina em reticências e ganha o mesmo tooltip.
 * Módulo leva um "›" para se diferenciar de uma tela.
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

  // Medido depois de desenhar (e não ao passar o mouse): o tooltip decide se
  // abre no mesmo evento, então o título já precisa estar certo antes.
  React.useEffect(() => {
    const el = rotuloRef.current;
    if (!expandido || !el) return;
    const medir = () => setCortado(el.scrollWidth > el.clientWidth + 1);
    medir();
    const observador = new ResizeObserver(medir);
    observador.observe(el);
    return () => observador.disconnect();
  }, [expandido, texto]);

  const ehModulo = !!moduloId;
  const destaque = ativo || painelAberto;

  const conteudo = (
    <>
      <Box
        className="pilula"
        sx={(theme) => ({
          position: "relative",
          width: expandido ? 32 : 48,
          height: expandido ? 32 : 40,
          borderRadius: "12px",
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
        {ehModulo && !expandido && (
          <ChevronRightRounded
            aria-hidden
            sx={{ position: "absolute", right: -1, fontSize: 16, color: "inherit", opacity: 0.8 }}
          />
        )}
      </Box>
      {expandido && (
        <Typography
          ref={rotuloRef}
          component="span"
          noWrap
          sx={{
            display: "block",
            flex: 1,
            fontSize: 14,
            lineHeight: 1.2,
            fontWeight: destaque ? 600 : 500,
            color: "inherit",
            textAlign: "left",
          }}
        >
          {texto}
        </Typography>
      )}
      {ehModulo && expandido && (
        <ChevronRightRounded sx={{ fontSize: 20, color: "text.secondary", flex: "none" }} />
      )}
    </>
  );

  const raizSx = (theme: import("@mui/material/styles").Theme) => ({
    display: "flex",
    alignItems: "center",
    justifyContent: expandido ? "flex-start" : "center",
    gap: 1.25,
    width: "100%",
    minHeight: expandido ? 40 : 44,
    px: expandido ? 1 : 0,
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
    sx: raizSx,
  };

  return (
    <Tooltip
      title={!painelAberto && (!expandido || cortado) ? texto : ""}
      placement="right"
      arrow
      enterDelay={150}
    >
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
