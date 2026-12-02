"use client";

import { useEffect, useState } from "react";
import Box from "@mui/material/Box";
import Typography from "@mui/material/Typography";

/**
 * A marca da escola na barra do topo e no menu do celular: a logomarca que a
 * escola enviou na tela Escola, com o nome embaixo. Sem logomarca, só o nome,
 * maior. O nome Brain não aparece aqui (D58). Nome longo corta com
 * reticências e aparece inteiro ao passar o mouse.
 */
export function MarcaDaEscola({ nome, logoUrl }: { nome?: string; logoUrl?: string | null }) {
  // Link vencido ou arquivo apagado: cai para o nome, sem imagem quebrada.
  const [falhou, setFalhou] = useState(false);
  useEffect(() => setFalhou(false), [logoUrl]);
  const comLogo = !!logoUrl && !falhou;

  return (
    <Box
      sx={{
        display: "flex",
        flexDirection: "column",
        alignItems: "flex-start",
        gap: "3px",
        minWidth: 0,
      }}
    >
      {comLogo && (
        <Box
          component="img"
          src={logoUrl}
          alt={nome ? `Logomarca de ${nome}` : "Logomarca da escola"}
          onError={() => setFalhou(true)}
          sx={{ height: 28, width: "auto", maxWidth: 160, objectFit: "contain", display: "block" }}
        />
      )}
      {nome && (
        <Typography
          component="span"
          noWrap
          title={nome}
          sx={{
            display: "block",
            maxWidth: { xs: 170, sm: 200, lg: 240 },
            fontSize: comLogo ? 12 : 15,
            fontWeight: comLogo ? 600 : 700,
            lineHeight: 1.25,
            color: comLogo ? "text.secondary" : "var(--colors-primary)",
            "[data-theme='dark'] &": comLogo ? undefined : { color: "#FFFFFF" },
          }}
        >
          {nome}
        </Typography>
      )}
    </Box>
  );
}
