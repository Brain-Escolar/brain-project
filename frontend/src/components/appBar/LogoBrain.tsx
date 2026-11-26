import Box from "@mui/material/Box";

const WORDMARK = "/brand/logo/brain-wordmark-azul.svg";
// Proporção do viewBox do SVG (696,4 × 242,1).
const PROPORCAO = 696.4 / 242.1;

/**
 * Wordmark "Brain" na cor da escola. O SVG, de uma cor só, serve de máscara, e
 * a cor vem do token: segue a escola sem um arquivo por cor. No escuro fica
 * branco, como era.
 */
export function LogoBrain({ altura = 28 }: { altura?: number }) {
  const mascara = `url(${WORDMARK}) center / contain no-repeat`;
  return (
    <Box
      role="img"
      aria-label="Brain"
      sx={{
        height: altura,
        width: Math.round(altura * PROPORCAO),
        flexShrink: 0,
        backgroundColor: "var(--colors-primary)",
        mask: mascara,
        WebkitMask: mascara,
        "[data-theme='dark'] &": { backgroundColor: "#FFFFFF" },
      }}
    />
  );
}
