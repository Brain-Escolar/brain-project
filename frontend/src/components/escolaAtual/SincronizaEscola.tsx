"use client";

import { useEffect } from "react";
import { useCorEscola } from "@/contexts/CorEscolaContext";
import { useEscolaAtual } from "@/hooks/useEscolaAtual";

const MARCA = "Brain";
const SUFIXO_DA_MARCA = ` | ${MARCA}`;

/**
 * Troca o " | Brain" do título da aba pelo nome da escola. Os títulos vêm do
 * metadata de cada página (generateTitlePage) e o Next os reescreve a cada
 * navegação; o observador refaz a troca depois dele.
 */
function useNomeDaEscolaNaAba(nome: string | undefined) {
  useEffect(() => {
    if (!nome) return;
    const sufixo = ` | ${nome}`;

    const trocar = () => {
      const titulo = document.title;
      let novo = titulo;
      if (titulo.endsWith(SUFIXO_DA_MARCA)) {
        novo = titulo.slice(0, -SUFIXO_DA_MARCA.length) + sufixo;
      } else if (titulo === MARCA) {
        novo = nome;
      }
      // Sem esta guarda, mudar o título dispara o observador de novo.
      if (novo !== titulo) document.title = novo;
    };

    trocar();
    const observador = new MutationObserver(trocar);
    observador.observe(document.head, { childList: true, subtree: true, characterData: true });

    return () => {
      observador.disconnect();
      // Devolve a marca para a próxima troca achar o sufixo (o nome pode ter mudado).
      const titulo = document.title;
      if (titulo.endsWith(sufixo)) {
        document.title = titulo.slice(0, -sufixo.length) + SUFIXO_DA_MARCA;
      } else if (titulo === nome) {
        document.title = MARCA;
      }
    };
  }, [nome]);
}

/**
 * Liga o sistema à escola de quem está logado: aplica a cor dela (e a guarda
 * para a próxima carga já abrir nela) e põe o nome na aba do navegador.
 * Montado uma vez, no layout das páginas logadas.
 */
export default function SincronizaEscola() {
  const { data: escola } = useEscolaAtual();
  const { aplicarCor } = useCorEscola();

  useEffect(() => {
    if (escola) aplicarCor(escola.cor);
  }, [escola, aplicarCor]);

  useNomeDaEscolaNaAba(escola?.nome);

  return null;
}
