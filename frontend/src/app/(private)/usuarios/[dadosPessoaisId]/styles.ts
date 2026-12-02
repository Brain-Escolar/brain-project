"use client";
import { cssVarColor, cssVarRadius, cssVarShadow } from "@/styles";
import styled from "styled-components";

/* Mesmo molde do detalhe do aluno (aluno/detalhe/[id]/styles.ts). */

export const PageStack = styled.div`
  display: flex;
  flex-direction: column;
  gap: 20px;
`;

/* ─── Cabeçalho do perfil ─── */
export const ProfileHeaderCard = styled.div`
  display: flex;
  align-items: center;
  gap: 18px;
  flex-wrap: wrap;
  background-color: ${cssVarColor("backgroundSection")};
  border-radius: ${cssVarRadius("lg")};
  box-shadow: ${cssVarShadow("level1")};
  padding: 24px;
`;

export const ProfileHeaderInfo = styled.div`
  flex: 1;
  min-width: 220px;

  .nome-linha {
    display: flex;
    align-items: center;
    gap: 12px;
    flex-wrap: wrap;

    .nome {
      font-size: 1.3rem;
      font-weight: 700;
      color: ${cssVarColor("text")};
    }
  }
`;

export const ProfileMetaRow = styled.div`
  display: flex;
  gap: 16px;
  flex-wrap: wrap;
  margin-top: 8px;

  span {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    font-size: 0.85rem;
    color: ${cssVarColor("textSecondary")};
    word-break: break-all;

    svg {
      font-size: 16px;
      color: ${cssVarColor("textTertiary")};
    }
  }
`;

export const InitialsAvatar = styled.div`
  width: 64px;
  height: 64px;
  border-radius: 50%;
  background-color: ${cssVarColor("primarySubtle")};
  color: ${cssVarColor("primary")};
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  font-weight: 600;
  font-size: 1.1rem;

  svg {
    width: 34px;
    height: 34px;
  }
`;

/* ─── Layout de 2 colunas ─── */
export const TwoColumnGrid = styled.div`
  display: flex;
  gap: 20px;
  align-items: flex-start;
  flex-wrap: wrap;

  .col {
    flex: 1;
    min-width: 320px;
    display: flex;
    flex-direction: column;
    gap: 20px;

    @media (max-width: 600px) {
      min-width: 100%;
    }
  }
`;

/* ─── Campos (Dados de login) ─── */
export const FieldGrid = styled.div`
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 20px;
`;

export const FieldItem = styled.div`
  min-width: 0;

  .field-label {
    font-size: 0.75rem;
    font-weight: 600;
    color: ${cssVarColor("textSecondary")};
    text-transform: uppercase;
    letter-spacing: 0.4px;
    margin-bottom: 4px;
  }

  .field-value {
    font-size: 0.875rem;
    color: ${cssVarColor("text")};
    word-break: break-word;
  }

  .field-vazio {
    color: ${cssVarColor("textTertiary")};
  }
`;

/* Valor com um link de ação ao lado (ex.: e-mail pessoal + "Alterar"). */
export const ValorComAcao = styled.span`
  display: inline-flex;
  flex-wrap: wrap;
  align-items: baseline;
  gap: 4px 10px;
`;

/* O mesmo botão-link da lista ("Limpar filtros"). */
export { LinkButton } from "../styles";

/* Rótulo de grupo dentro de um card (ex.: módulo, "Ações"). */
export const SubTitulo = styled.div`
  font-size: 0.75rem;
  font-weight: 600;
  color: ${cssVarColor("textSecondary")};
  text-transform: uppercase;
  letter-spacing: 0.5px;
  margin-bottom: 4px;
`;

/* ─── Linhas com borda (Perfis) ─── */
export const LinhaList = styled.div`
  display: flex;
  flex-direction: column;
  gap: 10px;
`;

export const LinhaCard = styled.div`
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  padding: 12px 14px;
  border: 1px solid ${cssVarColor("borderSubtle")};
  border-radius: ${cssVarRadius("sm")};

  .info {
    flex: 1;
    min-width: 0;
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px;

    .nome {
      font-size: 0.875rem;
      font-weight: 600;
      color: ${cssVarColor("text")};
    }
  }
`;

/* ─── Lista de acessos (telas, ações e áreas do servidor) ─── */
export const AcessoBloco = styled.div`
  & + & {
    margin-top: 16px;
  }
`;

export const AcessoRow = styled.div`
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 6px 12px;
  padding: 10px 0;
  border-bottom: 1px dashed ${cssVarColor("borderSubtle")};

  &:last-child {
    border-bottom: none;
  }

  .corpo {
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 2px;

    .nome {
      display: inline-flex;
      align-items: center;
      flex-wrap: wrap;
      gap: 8px;
      font-size: 0.875rem;
      color: ${cssVarColor("text")};
    }

    .detalhe {
      font-size: 0.75rem;
      color: ${cssVarColor("textTertiary")};
    }
  }

  .origens {
    display: flex;
    flex-wrap: wrap;
    gap: 4px;
  }
`;

export const BadgeRow = styled.div`
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
`;

export const TextoVazio = styled.p`
  margin: 0;
  font-size: 0.875rem;
  color: ${cssVarColor("textSecondary")};
`;

/* ─── Estado vazio ─── */
export const EmptyState = styled.div`
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 48px 24px;
  text-align: center;
  background-color: ${cssVarColor("backgroundSection")};
  border-radius: ${cssVarRadius("lg")};
  box-shadow: ${cssVarShadow("level1")};

  svg {
    color: ${cssVarColor("textTertiary")};
  }
`;
