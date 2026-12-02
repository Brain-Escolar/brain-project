"use client";
import { cssVarColor, cssVarFontSize, cssVarFontWeight, cssVarRadius } from "@/styles";
import styled, { css } from "styled-components";

export const CampoNome = styled.div`
  max-width: 520px;
`;

/** Escolha à esquerda, prévia à direita; empilha no tablet e no celular. */
export const CorLayout = styled.div`
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(280px, 360px);
  gap: 24px;
  align-items: start;

  @media (max-width: 900px) {
    grid-template-columns: minmax(0, 1fr);
  }
`;

export const Escolha = styled.div`
  display: flex;
  flex-direction: column;
  gap: 16px;
  max-width: 420px;
  min-width: 0;
`;

/** O seletor do react-colorful, com os cantos e o tamanho do design system. */
export const Seletor = styled.div`
  .react-colorful {
    width: 100%;
    height: 220px;
  }

  .react-colorful__saturation {
    border-radius: ${cssVarRadius("md")} ${cssVarRadius("md")} 0 0;
    border-bottom: none;
  }

  .react-colorful__hue {
    height: 18px;
    border-radius: 0 0 ${cssVarRadius("md")} ${cssVarRadius("md")};
  }

  .react-colorful__pointer {
    width: 22px;
    height: 22px;
  }

  .react-colorful__interactive:focus .react-colorful__pointer {
    transform: translate(-50%, -50%) scale(1.15);
  }
`;

export const LinhaHex = styled.div`
  display: flex;
  align-items: center;
  gap: 12px;
`;

export const Amostra = styled.span<{ $cor: string; $tamanho?: number }>`
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  width: ${({ $tamanho = 40 }) => $tamanho}px;
  height: ${({ $tamanho = 40 }) => $tamanho}px;
  border-radius: ${cssVarRadius("md")};
  background: ${({ $cor }) => $cor};
  box-shadow: inset 0 0 0 1px rgba(0, 0, 0, 0.1);
  vertical-align: middle;
`;

export const Rotulo = styled.span`
  display: block;
  margin-bottom: 8px;
  font-size: ${cssVarFontSize("body2")};
  font-weight: ${cssVarFontWeight("semibold")};
  color: ${cssVarColor("textSecondary")};
`;

export const Sugestoes = styled.div`
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
`;

export const BotaoSugestao = styled.button<{ $cor: string; $selecionada: boolean }>`
  all: unset;
  box-sizing: border-box;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  border-radius: ${cssVarRadius("pill")};
  background: ${({ $cor }) => $cor};
  color: #fff;
  cursor: pointer;
  box-shadow: inset 0 0 0 1px rgba(0, 0, 0, 0.1);
  transition: transform 0.12s ease;

  &:hover {
    transform: scale(1.08);
  }

  &:focus-visible {
    outline: 2px solid ${({ $cor }) => $cor};
    outline-offset: 3px;
  }

  ${({ $selecionada, $cor }) =>
    $selecionada &&
    css`
      box-shadow:
        0 0 0 2px ${cssVarColor("backgroundSection")},
        0 0 0 4px ${$cor};
    `}

  @media (max-width: 600px) {
    width: 44px;
    height: 44px;
  }
`;

export const Aviso = styled.p`
  margin: 16px 0 0;
  padding: 10px 14px;
  border-radius: ${cssVarRadius("md")};
  background: ${cssVarColor("primarySubtle")};
  color: ${cssVarColor("text")};
  font-size: ${cssVarFontSize("body2")};
`;

export const Rodape = styled.div`
  display: flex;
  justify-content: flex-end;
  gap: 12px;

  @media (max-width: 600px) {
    flex-direction: column-reverse;

    & > * {
      width: 100%;
    }
  }
`;

// ── Logomarca ─────────────────────────────────────────────────────────────

export const LogoLayout = styled.div`
  display: flex;
  align-items: flex-start;
  gap: 24px;

  @media (max-width: 600px) {
    flex-direction: column;
  }
`;

/** Fundo xadrez discreto: mostra se a logomarca tem fundo transparente. */
export const LogoMoldura = styled.div`
  display: flex;
  align-items: center;
  justify-content: center;
  width: 220px;
  height: 110px;
  flex-shrink: 0;
  padding: 12px;
  border: 1px dashed ${cssVarColor("border")};
  border-radius: ${cssVarRadius("md")};
  background: ${cssVarColor("surfaceSunken")};

  img {
    max-width: 100%;
    max-height: 100%;
    object-fit: contain;
  }

  .vazio {
    color: ${cssVarColor("textTertiary")};
    font-size: ${cssVarFontSize("body2")};
  }

  @media (max-width: 600px) {
    width: 100%;
  }
`;

export const LogoAcoes = styled.div`
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-width: 0;
`;

export const LogoBotoes = styled.div`
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
`;

export const LogoDica = styled.p`
  margin: 0;
  color: ${cssVarColor("textSecondary")};
  font-size: ${cssVarFontSize("body2")};
`;

// ── Prévia ────────────────────────────────────────────────────────────────

export const Previa = styled.div`
  display: flex;
  flex-direction: column;
  gap: 12px;
`;

export const PreviaRotulo = styled.span`
  font-size: 11px;
  font-weight: ${cssVarFontWeight("semibold")};
  letter-spacing: 0.06em;
  text-transform: uppercase;
  color: ${cssVarColor("textSecondary")};
`;
