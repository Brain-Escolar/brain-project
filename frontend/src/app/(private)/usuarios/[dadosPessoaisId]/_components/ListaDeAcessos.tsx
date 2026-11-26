"use client";

import Badge, { BadgeTone } from "@/components/badge";
import {
  AreaDiretaResponse,
  ControleEfetivoResponse,
  OrigemAcessoResponse,
  TelaEfetivaResponse,
} from "@/services/domains/usuario";
import * as S from "../styles";

const TOM_ORIGEM: Record<OrigemAcessoResponse["tipo"], BadgeTone> = {
  GRUPO: "neutral",
  INDIVIDUAL: "primary",
  TETO_ADMIN: "info",
};

/**
 * Telas e ações de um perfil, agrupadas por módulo, com a origem de cada item
 * (grupo, acesso individual ou teto do administrador). Serve à aba "Acesso
 * efetivo" e ao diálogo de conceder ou remover perfil.
 */
export function ListaDeAcessos({
  telas,
  controles,
  vazio,
}: {
  telas: TelaEfetivaResponse[];
  controles: ControleEfetivoResponse[];
  vazio: string;
}) {
  if (telas.length === 0 && controles.length === 0) {
    return <S.TextoVazio>{vazio}</S.TextoVazio>;
  }

  const modulos = new Map<string, TelaEfetivaResponse[]>();
  telas.forEach((tela) => {
    const modulo = tela.modulo ?? "Outras telas";
    modulos.set(modulo, [...(modulos.get(modulo) ?? []), tela]);
  });

  return (
    <div>
      {[...modulos.entries()].map(([modulo, telasDoModulo]) => (
        <S.AcessoBloco key={modulo}>
          <S.SubTitulo>{modulo}</S.SubTitulo>
          {telasDoModulo.map((tela) => (
            <Linha key={tela.codigo} nome={tela.nome} origens={tela.origens} />
          ))}
        </S.AcessoBloco>
      ))}
      {controles.length > 0 && (
        <S.AcessoBloco>
          <S.SubTitulo>Ações</S.SubTitulo>
          {controles.map((controle) => (
            <Linha
              key={controle.codigo}
              nome={controle.nome}
              detalhe={controle.tela ?? undefined}
              sensivel={controle.sensivel}
              origens={controle.origens}
            />
          ))}
        </S.AcessoBloco>
      )}
    </div>
  );
}

function Linha({
  nome,
  detalhe,
  sensivel = false,
  origens,
}: {
  nome: string;
  detalhe?: string;
  sensivel?: boolean;
  origens: OrigemAcessoResponse[];
}) {
  return (
    <S.AcessoRow>
      <div className="corpo">
        <span className="nome">
          {nome}
          {sensivel && <Badge $tone="warning">Dado sensível</Badge>}
        </span>
        {detalhe && <span className="detalhe">{detalhe}</span>}
      </div>
      <div className="origens">
        {origens.map((origem) => (
          <Badge key={`${origem.tipo}-${origem.nome}`} $tone={TOM_ORIGEM[origem.tipo]}>
            {origem.nome}
          </Badge>
        ))}
      </div>
    </S.AcessoRow>
  );
}

/** O que o perfil abre direto no servidor, sem grupo. */
export function ListaServidor({ areas }: { areas: AreaDiretaResponse[] }) {
  if (areas.length === 0) {
    return <S.TextoVazio>Nenhuma área direto no servidor.</S.TextoVazio>;
  }
  return (
    <div>
      {areas.map((area) => (
        <S.AcessoRow key={area.nome}>
          <div className="corpo">
            <span className="nome">
              {area.nome}
              {area.sensivel && <Badge $tone="warning">Dado sensível</Badge>}
            </span>
            <span className="detalhe">{area.detalhe}</span>
          </div>
        </S.AcessoRow>
      ))}
    </div>
  );
}
