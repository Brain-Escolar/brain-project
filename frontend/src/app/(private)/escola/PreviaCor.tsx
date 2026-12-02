"use client";

import { CSSProperties } from "react";
import { darkTheme, lightTheme } from "@/styles/theme";
import { PaletaEscola, tokensDaEscola } from "@/styles/coresEscola";
import * as S from "./styles";

const MODOS = [
  { modo: "claro", rotulo: "Claro", base: lightTheme.colors },
  { modo: "escuro", rotulo: "Escuro", base: darkTheme.colors },
] as const;

/**
 * Amostra da cor nos dois modos, lado a lado com a paleta. As cores são fixas
 * (não os tokens da página) para o escuro aparecer mesmo com o sistema no
 * claro, e vice-versa.
 */
export default function PreviaCor({
  paleta,
  nomeEscola,
  logoUrl,
}: {
  paleta: PaletaEscola;
  nomeEscola: string;
  logoUrl?: string | null;
}) {
  return (
    <S.Previa aria-label={`Prévia da cor ${paleta.claro.primary}`}>
      {MODOS.map(({ modo, rotulo, base }) => {
        const tons = tokensDaEscola(paleta, modo);
        const pilula: CSSProperties = {
          display: "inline-flex",
          alignItems: "center",
          padding: "6px 12px",
          borderRadius: 10,
          fontSize: 13,
          fontWeight: 600,
          lineHeight: 1.2,
        };

        return (
          <div key={modo} style={{ display: "flex", flexDirection: "column", gap: 6 }}>
            <S.PreviaRotulo>{rotulo}</S.PreviaRotulo>
            <div
              aria-hidden
              style={{
                borderRadius: 12,
                overflow: "hidden",
                border: `1px solid ${base.border}`,
                background: base.background,
                color: base.text,
              }}
            >
              {/* Barra do topo */}
              <div
                style={{
                  display: "flex",
                  alignItems: "center",
                  gap: 10,
                  padding: "10px 14px",
                  background: base.backgroundSection,
                  borderBottom: `1px solid ${base.border}`,
                }}
              >
                {logoUrl && (
                  <>
                    {/* eslint-disable-next-line @next/next/no-img-element -- link temporário do S3 */}
                    <img
                      src={logoUrl}
                      alt=""
                      style={{
                        height: 18,
                        width: "auto",
                        maxWidth: 72,
                        objectFit: "contain",
                        flexShrink: 0,
                      }}
                    />
                    <span
                      style={{ width: 1, height: 16, background: base.border, flexShrink: 0 }}
                    />
                  </>
                )}
                <span
                  style={{
                    fontSize: 13,
                    fontWeight: 600,
                    whiteSpace: "nowrap",
                    overflow: "hidden",
                    textOverflow: "ellipsis",
                  }}
                >
                  {nomeEscola || "Nome da escola"}
                </span>
              </div>

              {/* Conteúdo */}
              <div style={{ display: "flex", flexDirection: "column", gap: 12, padding: 14 }}>
                <div style={{ display: "flex", gap: 16, fontSize: 13, fontWeight: 600 }}>
                  <span
                    style={{
                      color: tons.primary,
                      borderBottom: `2px solid ${tons.primary}`,
                      paddingBottom: 4,
                    }}
                  >
                    Aba ativa
                  </span>
                  <span style={{ color: base.textSecondary, paddingBottom: 4 }}>Outra aba</span>
                </div>
                <div style={{ display: "flex", flexWrap: "wrap", alignItems: "center", gap: 8 }}>
                  <span style={{ ...pilula, background: tons.primary, color: "#FFFFFF" }}>
                    Salvar
                  </span>
                  <span
                    style={{
                      ...pilula,
                      border: `1px solid ${tons.primary}`,
                      color: tons.primary,
                      padding: "5px 11px",
                    }}
                  >
                    Cancelar
                  </span>
                  <span
                    style={{
                      ...pilula,
                      background: tons.primarySubtle,
                      color: tons.primary,
                      borderRadius: 999,
                    }}
                  >
                    Destaque
                  </span>
                </div>
                <span style={{ fontSize: 13, fontWeight: 600, color: tons.primary }}>
                  Ver mais ›
                </span>
              </div>
            </div>
          </div>
        );
      })}
    </S.Previa>
  );
}
