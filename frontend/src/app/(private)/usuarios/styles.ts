"use client";
import { cssVarColor, cssVarFontSize, cssVarFontWeight, cssVarRadius } from "@/styles";
import { BrainBoxShadow } from "@/utils/utilsCss";
import styled from "styled-components";

/* Mesmo card de filtros da lista de alunos (components/alunosView). */

export const Stack = styled.div`
  display: flex;
  flex-direction: column;
  gap: 20px;
  width: 100%;
`;

export const FiltrosCard = styled.section`
  display: flex;
  flex-direction: column;
  gap: 14px;
  width: 100%;
  padding: 20px;
  border-radius: ${cssVarRadius("xl")};
  border: 1px solid ${cssVarColor("borderSubtle")};
  background: ${cssVarColor("backgroundSection")};
  ${BrainBoxShadow}
`;

export const FiltrosHeader = styled.div`
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
`;

/* "Limpar filtros" e "Exportar", à direita do resumo. */
export const FiltrosAcoes = styled.div`
  display: inline-flex;
  align-items: center;
  gap: 12px;
`;

export const FiltrosResumo = styled.span`
  font-size: ${cssVarFontSize("body2")};
  color: ${cssVarColor("textSecondary")};
`;

export const FiltroRow = styled.div`
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;

  @media (max-width: 720px) {
    grid-template-columns: minmax(0, 1fr);
  }
`;

export const LinkButton = styled.button`
  display: inline-flex;
  align-items: center;
  gap: 4px;
  border: none;
  background: transparent;
  padding: 0;
  cursor: pointer;
  font-family: inherit;
  font-size: ${cssVarFontSize("body2")};
  font-weight: ${cssVarFontWeight("semibold")};
  color: ${cssVarColor("primary")};
  white-space: nowrap;

  &:hover {
    color: ${cssVarColor("primaryHover")};
    text-decoration: underline;
  }
`;

export const AtalhoRow = styled.div`
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
`;

export const AtalhoChip = styled.button<{ $ativo?: boolean }>`
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  border-radius: ${cssVarRadius("pill")};
  border: 1px solid
    ${({ $ativo }) => ($ativo ? cssVarColor("primary") : cssVarColor("borderSubtle"))};
  background: ${({ $ativo }) =>
    $ativo ? cssVarColor("primarySubtle") : cssVarColor("backgroundSection")};
  color: ${({ $ativo }) => ($ativo ? cssVarColor("primary") : cssVarColor("textSecondary"))};
  font-family: inherit;
  font-size: ${cssVarFontSize("body2")};
  font-weight: ${cssVarFontWeight("medium")};
  cursor: pointer;
  transition:
    background 0.15s ease,
    border-color 0.15s ease;

  &:hover {
    background: ${cssVarColor("primarySubtle")};
    border-color: ${cssVarColor("secondary")};
  }

  svg {
    font-size: 16px;
  }
`;

/* Células da tabela */

export const BadgeRow = styled.div`
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 4px 6px;
`;

export const TextoSecundario = styled.span`
  color: ${cssVarColor("textTertiary")};
`;
