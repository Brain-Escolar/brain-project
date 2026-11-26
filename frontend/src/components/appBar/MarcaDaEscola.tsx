import Box from "@mui/material/Box";
import Typography from "@mui/material/Typography";
import { LogoBrain } from "@/components/appBar/LogoBrain";

/**
 * O logo Brain com o nome da escola embaixo, na barra do topo e no menu do
 * celular. Nome longo corta com reticências e aparece inteiro ao passar o mouse.
 */
export function MarcaDaEscola({ nome }: { nome?: string }) {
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
      <LogoBrain altura={24} />
      {nome && (
        <Typography
          component="span"
          noWrap
          title={nome}
          sx={{
            display: "block",
            maxWidth: { xs: 170, sm: 200, lg: 240 },
            fontSize: 12,
            fontWeight: 600,
            lineHeight: 1.25,
            color: "text.secondary",
          }}
        >
          {nome}
        </Typography>
      )}
    </Box>
  );
}
