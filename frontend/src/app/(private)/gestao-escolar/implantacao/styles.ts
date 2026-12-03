"use client";
import { cssVarColor, cssVarFontSize, cssVarFontWeight, cssVarRadius } from "@/styles";
import { BrainBoxShadow } from "@/utils/utilsCss";
import styled, { css } from "styled-components";

const cartao = css`
  border-radius: ${cssVarRadius("xl")};
  border: 1px solid ${cssVarColor("borderSubtle")};
  background: ${cssVarColor("backgroundSection")};
  ${BrainBoxShadow}
`;

export const Passos = styled.div`
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 20px;
  align-items: start;

  @media (max-width: 900px) {
    grid-template-columns: minmax(0, 1fr);
  }
`;

export const Painel = styled.section`
  ${cartao}
  display: flex;
  flex-direction: column;
  gap: 14px;
  padding: 20px;
  min-width: 0;
`;

export const Titulo = styled.h2`
  margin: 0;
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: ${cssVarFontSize("h4")};
  font-weight: ${cssVarFontWeight("semibold")};
  color: ${cssVarColor("text")};
`;

export const Numero = styled.span`
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 26px;
  height: 26px;
  border-radius: ${cssVarRadius("pill")};
  background: ${cssVarColor("infoSubtle")};
  color: ${cssVarColor("infoText")};
  font-size: ${cssVarFontSize("body2")};
  font-weight: ${cssVarFontWeight("bold")};
`;

export const Texto = styled.p`
  margin: 0;
  font-size: ${cssVarFontSize("body2")};
  color: ${cssVarColor("textSecondary")};
  line-height: 1.5;
`;

export const ListaAbas = styled.ul`
  margin: 0;
  padding-left: 18px;
  display: flex;
  flex-direction: column;
  gap: 4px;
  font-size: ${cssVarFontSize("body2")};
  color: ${cssVarColor("textSecondary")};
`;

export const Acoes = styled.div`
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
`;

export const Resultado = styled.section`
  ${cartao}
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding: 20px;
  margin-top: 20px;
`;

type Tom = "sucesso" | "erro" | "info";

const tons: Record<Tom, { bg: string; fg: string }> = {
  sucesso: { bg: cssVarColor("successSubtle"), fg: cssVarColor("successText") },
  erro: { bg: cssVarColor("errorSubtle"), fg: cssVarColor("errorText") },
  info: { bg: cssVarColor("infoSubtle"), fg: cssVarColor("infoText") },
};

export const Faixa = styled.div<{ $tom: Tom }>`
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 14px;
  border-radius: ${cssVarRadius("md")};
  background: ${({ $tom }) => tons[$tom].bg};
  color: ${({ $tom }) => tons[$tom].fg};
  font-size: ${cssVarFontSize("body2")};
  font-weight: ${cssVarFontWeight("semibold")};
`;

export const GrupoErros = styled.div`
  display: flex;
  flex-direction: column;
  gap: 6px;
`;

export const NomeAba = styled.h3`
  margin: 0;
  font-size: ${cssVarFontSize("body1")};
  font-weight: ${cssVarFontWeight("semibold")};
  color: ${cssVarColor("text")};
`;

export const Erro = styled.li`
  display: grid;
  grid-template-columns: 72px minmax(0, 1fr);
  gap: 8px;
  font-size: ${cssVarFontSize("body2")};
  color: ${cssVarColor("text")};

  & > span:first-child {
    color: ${cssVarColor("textTertiary")};
    font-variant-numeric: tabular-nums;
  }
`;

export const ListaErros = styled.ul`
  margin: 0;
  padding: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 4px;
`;

export const Tabela = styled.table`
  width: 100%;
  border-collapse: collapse;
  font-size: ${cssVarFontSize("body2")};

  th,
  td {
    padding: 8px 10px;
    border-bottom: 1px solid ${cssVarColor("borderSubtle")};
    text-align: left;
  }

  th {
    color: ${cssVarColor("textSecondary")};
    font-weight: ${cssVarFontWeight("semibold")};
  }

  td.numero,
  th.numero {
    text-align: right;
    font-variant-numeric: tabular-nums;
  }
`;
