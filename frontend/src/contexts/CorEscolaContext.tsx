"use client";

import {
  createContext,
  PropsWithChildren,
  useCallback,
  useContext,
  useEffect,
  useLayoutEffect,
  useMemo,
  useState,
} from "react";
import {
  CHAVE_COR_ESCOLA,
  CHAVE_CSS_COR_ESCOLA,
  COR_PADRAO,
  CorResolvida,
  cssDaCor,
  ID_ESTILO_COR_ESCOLA,
  normalizarHex,
  resolverCor,
} from "@/styles/coresEscola";

// No servidor o useLayoutEffect não roda; no cliente, roda antes da pintura.
const useEfeitoAntesDaPintura = typeof window === "undefined" ? useEffect : useLayoutEffect;

interface CorEscolaContextValue {
  /** A cor em uso agora (#RRGGBB): a prévia da tela Escola, se houver, ou a aplicada. */
  cor: string;
  /** Os tons da cor em uso, já com o ajuste de contraste. */
  resolvida: CorResolvida;
  /** A cor da escola, sem a prévia. */
  corAplicada: string;
  /** Passa a usar a cor e a guarda neste navegador para a próxima carga. */
  aplicarCor: (cor: string) => void;
  /** Mostra a cor só nesta aba, sem guardar. `null` volta para a aplicada. */
  previsualizarCor: (cor: string | null) => void;
}

const CorEscolaContext = createContext<CorEscolaContextValue | null>(null);

function lerCorGuardada(): string {
  try {
    return normalizarHex(localStorage.getItem(CHAVE_COR_ESCOLA));
  } catch {
    return COR_PADRAO;
  }
}

/** O <style> dos tokens: o que o script do <head> criou, ou um novo. */
function estiloDaCor(): HTMLStyleElement {
  const existente = document.getElementById(ID_ESTILO_COR_ESCOLA);
  if (existente instanceof HTMLStyleElement) return existente;
  const estilo = document.createElement("style");
  estilo.id = ID_ESTILO_COR_ESCOLA;
  document.head.appendChild(estilo);
  return estilo;
}

/**
 * Cor do sistema da escola. Os tokens CSS mudam por um <style> com os tons da
 * cor, que vale com o atributo `data-cor-escola` no <html> (o script do layout
 * já põe os dois antes da primeira pintura); o tema do MUI lê a cor daqui.
 *
 * O primeiro render é sempre no azul, igual ao do servidor, e a cor guardada
 * entra num efeito antes da pintura: ler o localStorage no estado inicial
 * faria o HTML do servidor e o do cliente divergirem na hidratação.
 */
export function CorEscolaProvider({ children }: PropsWithChildren) {
  const [corAplicada, setCorAplicada] = useState(COR_PADRAO);
  const [previa, setPrevia] = useState<string | null>(null);
  const [lida, setLida] = useState(false);

  useEfeitoAntesDaPintura(() => {
    setCorAplicada(lerCorGuardada());
    setLida(true);
  }, []);

  const cor = previa ?? corAplicada;
  const resolvida = useMemo(() => resolverCor(cor), [cor]);

  useEfeitoAntesDaPintura(() => {
    // Antes de ler a guardada, vale o que o script pôs: não pisar nele.
    if (!lida) return;
    estiloDaCor().textContent = cssDaCor(resolvida.paleta);
    document.documentElement.setAttribute("data-cor-escola", resolvida.escolhida);
  }, [resolvida, lida]);

  const aplicarCor = useCallback((nova: string) => {
    const resolvidaNova = resolverCor(nova);
    setCorAplicada(resolvidaNova.escolhida);
    try {
      localStorage.setItem(CHAVE_COR_ESCOLA, resolvidaNova.escolhida);
      localStorage.setItem(CHAVE_CSS_COR_ESCOLA, cssDaCor(resolvidaNova.paleta));
    } catch {
      // Navegador sem armazenamento: a cor vale só até a próxima carga.
    }
  }, []);

  const previsualizarCor = useCallback((nova: string | null) => {
    setPrevia(nova === null ? null : normalizarHex(nova));
  }, []);

  const valor = useMemo(
    () => ({ cor, resolvida, corAplicada, aplicarCor, previsualizarCor }),
    [cor, resolvida, corAplicada, aplicarCor, previsualizarCor],
  );

  return <CorEscolaContext.Provider value={valor}>{children}</CorEscolaContext.Provider>;
}

export function useCorEscola(): CorEscolaContextValue {
  const contexto = useContext(CorEscolaContext);
  if (!contexto) {
    throw new Error("useCorEscola precisa estar dentro do CorEscolaProvider");
  }
  return contexto;
}
