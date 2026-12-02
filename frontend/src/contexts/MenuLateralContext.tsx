"use client";

import * as React from "react";

/**
 * Estado do menu lateral, dividido entre o botão de menu (no topo) e o próprio
 * menu. No desktop o botão expande ou recolhe o rail; no celular abre a gaveta.
 * Recolhido é o padrão. Expandido e painel fixado ficam salvos no navegador.
 */
interface MenuLateralContextValue {
  expandido: boolean;
  alternarExpandido: () => void;
  painelFixo: boolean;
  alternarPainelFixo: () => void;
  gavetaAberta: boolean;
  setGavetaAberta: (aberta: boolean) => void;
}

const CHAVE_EXPANDIDO = "brain.menuLateral.expandido";
const CHAVE_PAINEL_FIXO = "brain.menuLateral.painelFixo";

const MenuLateralContext = React.createContext<MenuLateralContextValue | null>(null);

function lerPreferencia(chave: string): boolean {
  try {
    return window.localStorage.getItem(chave) === "1";
  } catch {
    return false;
  }
}

function salvarPreferencia(chave: string, valor: boolean) {
  try {
    window.localStorage.setItem(chave, valor ? "1" : "0");
  } catch {
    // Sem localStorage (modo privado, cota): a preferência vale só nesta aba.
  }
}

export function MenuLateralProvider({ children }: { children: React.ReactNode }) {
  const [expandido, setExpandido] = React.useState(false);
  const [painelFixo, setPainelFixo] = React.useState(false);
  const [gavetaAberta, setGavetaAberta] = React.useState(false);

  // Lido depois da montagem para o HTML do servidor e o do cliente baterem.
  React.useEffect(() => {
    setExpandido(lerPreferencia(CHAVE_EXPANDIDO));
    setPainelFixo(lerPreferencia(CHAVE_PAINEL_FIXO));
  }, []);

  const alternarExpandido = React.useCallback(() => {
    setExpandido((atual) => {
      salvarPreferencia(CHAVE_EXPANDIDO, !atual);
      return !atual;
    });
  }, []);

  const alternarPainelFixo = React.useCallback(() => {
    setPainelFixo((atual) => {
      salvarPreferencia(CHAVE_PAINEL_FIXO, !atual);
      return !atual;
    });
  }, []);

  const value = React.useMemo(
    () => ({
      expandido,
      alternarExpandido,
      painelFixo,
      alternarPainelFixo,
      gavetaAberta,
      setGavetaAberta,
    }),
    [expandido, alternarExpandido, painelFixo, alternarPainelFixo, gavetaAberta],
  );

  return <MenuLateralContext.Provider value={value}>{children}</MenuLateralContext.Provider>;
}

export function useMenuLateral(): MenuLateralContextValue {
  const ctx = React.useContext(MenuLateralContext);
  if (!ctx) throw new Error("useMenuLateral precisa estar dentro de MenuLateralProvider");
  return ctx;
}
