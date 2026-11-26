"use client";

import { useEffect, useState } from "react";
import { HexColorPicker } from "react-colorful";
import { InputAdornment, TextField, Tooltip } from "@mui/material";
import CheckRounded from "@mui/icons-material/CheckRounded";
import { normalizarHex, SUGESTOES } from "@/styles/coresEscola";
import * as S from "./styles";

interface SeletorDeCorProps {
  /** #RRGGBB em maiúsculas. */
  cor: string;
  onChange: (cor: string) => void;
}

/**
 * Qualquer cor: a área de cor com a faixa de matiz, o código hex e, abaixo, as
 * sugestões (as cores com tons feitos à mão).
 */
export default function SeletorDeCor({ cor, onChange }: SeletorDeCorProps) {
  // O campo aceita digitar pela metade; a cor só muda quando o código fica completo.
  const [codigo, setCodigo] = useState(cor.slice(1));
  useEffect(() => setCodigo(cor.slice(1)), [cor]);

  const escolher = (valor: string) => onChange(normalizarHex(valor));

  return (
    <S.Escolha>
      <S.Seletor>
        <HexColorPicker color={cor} onChange={escolher} aria-label="Cor do sistema" />
      </S.Seletor>

      <S.LinhaHex>
        <S.Amostra $cor={cor} aria-hidden />
        <TextField
          label="Código da cor"
          size="small"
          value={codigo}
          onChange={(evento) => {
            const limpo = evento.target.value.replace(/[^0-9a-f]/gi, "").slice(0, 6).toUpperCase();
            setCodigo(limpo);
            if (limpo.length === 6) escolher(`#${limpo}`);
          }}
          onBlur={() => setCodigo(cor.slice(1))}
          helperText={codigo.length < 6 ? "Use os 6 caracteres do código (ex.: 1E4BC8)." : " "}
          slotProps={{
            input: { startAdornment: <InputAdornment position="start">#</InputAdornment> },
            htmlInput: { "aria-label": "Código hexadecimal da cor", spellCheck: false },
          }}
          sx={{ width: 200 }}
        />
      </S.LinhaHex>

      <div>
        <S.Rotulo id="sugestoes-de-cor">Sugestões</S.Rotulo>
        <S.Sugestoes role="group" aria-labelledby="sugestoes-de-cor">
          {SUGESTOES.map(({ nome, paleta }) => {
            const hex = paleta.claro.primary;
            const selecionada = hex === cor;
            return (
              <Tooltip key={hex} title={nome} arrow>
                <S.BotaoSugestao
                  type="button"
                  $cor={hex}
                  $selecionada={selecionada}
                  aria-label={nome}
                  aria-pressed={selecionada}
                  onClick={() => escolher(hex)}
                >
                  {selecionada && <CheckRounded sx={{ fontSize: 18 }} />}
                </S.BotaoSugestao>
              </Tooltip>
            );
          })}
        </S.Sugestoes>
      </div>
    </S.Escolha>
  );
}
