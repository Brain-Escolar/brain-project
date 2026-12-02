"use client";

import * as React from "react";
import { usePathname } from "next/navigation";
import { ClickAwayListener } from "@mui/material";
import Box from "@mui/material/Box";
import { getMenuOrdenado, getRoutesByModule, getSectionsByModule } from "@/constants/routesConfig";
import type { RoutesModuleEnum } from "@/enums";
import { usePerfilAtivo } from "@/contexts/PerfilAtivoContext";
import { useMenuLateral } from "@/contexts/MenuLateralContext";
import { usePermissoes } from "@/hooks/usePermissoes";
import { useUnreadConversas } from "@/hooks/useConversas";
import { ItemDoRail } from "./ItemDoRail";
import { PainelDoModulo } from "./PainelDoModulo";
import { rotaEstaAtiva } from "./rotaAtiva";

export const LARGURA_RAIL = 88;
export const LARGURA_RAIL_EXPANDIDO = 248;

/** Move o foco entre os itens de uma lista com as setas para cima e para baixo. */
function moverFoco(container: HTMLElement | null, seletor: string, passo: 1 | -1) {
  if (!container) return;
  const itens = Array.from(container.querySelectorAll<HTMLElement>(seletor));
  if (itens.length === 0) return;
  const atual = itens.indexOf(document.activeElement as HTMLElement);
  itens[(atual + passo + itens.length) % itens.length].focus();
}

/**
 * Menu lateral do desktop: um rail com as telas soltas e os módulos do perfil
 * ativo, na mesma ordem e com as mesmas permissões do menu de antes
 * (getMenuOrdenado + podeVerRota). Clicar num módulo abre um painel com as
 * telas dele. No celular quem aparece é a gaveta (MobileNavDrawer).
 */
export function MenuLateral() {
  const pathname = usePathname();
  const { perfilAtivo } = usePerfilAtivo();
  const { podeVerRota } = usePermissoes();
  const unreadConversas = useUnreadConversas();
  const { expandido, painelFixo, alternarPainelFixo } = useMenuLateral();
  const [moduloAberto, setModuloAberto] = React.useState<RoutesModuleEnum | null>(null);
  const [focarPainel, setFocarPainel] = React.useState(false);
  const railRef = React.useRef<HTMLElement>(null);
  const painelRef = React.useRef<HTMLDivElement>(null);

  const itens = React.useMemo(
    () => (perfilAtivo ? getMenuOrdenado(perfilAtivo, podeVerRota) : []),
    [perfilAtivo, podeVerRota],
  );

  // Trocou de tela com o painel solto: ele fecha. Fixado, continua aberto.
  // Lido por ref para soltar o alfinete não fechar o painel na hora.
  const painelFixoRef = React.useRef(painelFixo);
  painelFixoRef.current = painelFixo;
  React.useEffect(() => {
    if (!painelFixoRef.current) setModuloAberto(null);
  }, [pathname]);

  // Trocou de perfil: o módulo aberto pode nem existir no novo menu.
  React.useEffect(() => {
    setModuloAberto(null);
  }, [perfilAtivo]);

  React.useEffect(() => {
    if (!focarPainel || !moduloAberto) return;
    painelRef.current?.querySelector<HTMLElement>("[data-item-painel]")?.focus();
    setFocarPainel(false);
  }, [focarPainel, moduloAberto]);

  if (!perfilAtivo) return null;

  const modulo = itens.find((item) => item.tipo === "modulo" && item.modulo.id === moduloAberto);

  const focarModulo = (id: RoutesModuleEnum) =>
    railRef.current?.querySelector<HTMLElement>(`[data-modulo="${id}"]`)?.focus();

  const fecharPainel = (devolverFoco: boolean) => {
    const id = moduloAberto;
    setModuloAberto(null);
    if (devolverFoco && id) focarModulo(id);
  };

  const onKeyDownRail = (e: React.KeyboardEvent<HTMLElement>) => {
    if (e.key === "ArrowDown" || e.key === "ArrowUp") {
      e.preventDefault();
      moverFoco(railRef.current, "[data-item-rail]", e.key === "ArrowDown" ? 1 : -1);
    }
    if (e.key === "ArrowRight") {
      const id = (document.activeElement as HTMLElement | null)?.dataset.modulo;
      if (id) {
        e.preventDefault();
        setModuloAberto(id as RoutesModuleEnum);
        setFocarPainel(true);
      }
    }
  };

  const onKeyDownPainel = (e: React.KeyboardEvent<HTMLElement>) => {
    if (e.key === "ArrowDown" || e.key === "ArrowUp") {
      e.preventDefault();
      moverFoco(painelRef.current, "[data-item-painel]", e.key === "ArrowDown" ? 1 : -1);
    }
    if (e.key === "ArrowLeft" && moduloAberto) {
      e.preventDefault();
      if (painelFixo) focarModulo(moduloAberto);
      else fecharPainel(true);
    }
  };

  return (
    <ClickAwayListener
      onClickAway={() => {
        if (moduloAberto && !painelFixo) setModuloAberto(null);
      }}
    >
      <Box
        onKeyDown={(e) => {
          if (e.key === "Escape" && moduloAberto) {
            e.stopPropagation();
            fecharPainel(true);
          }
        }}
        sx={{
          display: { xs: "none", md: "flex" },
          position: "relative",
          flex: "none",
          height: "100%",
          zIndex: (theme) => theme.zIndex.appBar - 1,
        }}
      >
        <Box
          component="nav"
          ref={railRef}
          aria-label="Menu principal"
          onKeyDown={onKeyDownRail}
          sx={{
            width: expandido ? LARGURA_RAIL_EXPANDIDO : LARGURA_RAIL,
            flex: "none",
            display: "flex",
            flexDirection: "column",
            gap: expandido ? 0.25 : 0,
            px: expandido ? 1 : 0.5,
            py: 0.75,
            overflowY: "auto",
            scrollbarWidth: "none",
            "&::-webkit-scrollbar": { display: "none" },
            bgcolor: "background.paper",
            transition: "width 0.2s ease",
            "@media (prefers-reduced-motion: reduce)": { transition: "none" },
          }}
        >
          {itens.map((item) => {
            if (item.tipo === "modulo") {
              const mod = item.modulo;
              const ativo = getRoutesByModule(perfilAtivo, mod.id, podeVerRota).some((rota) =>
                rotaEstaAtiva(pathname, rota.router),
              );
              const aberto = moduloAberto === mod.id;
              return (
                <ItemDoRail
                  key={mod.id}
                  texto={mod.text}
                  icone={mod.icon}
                  ativo={ativo}
                  expandido={expandido}
                  moduloId={mod.id}
                  painelAberto={aberto}
                  onAbrirModulo={() => setModuloAberto(aberto ? null : mod.id)}
                />
              );
            }
            const rota = item.rota;
            return (
              <ItemDoRail
                key={rota.router}
                texto={rota.text}
                icone={rota.icon}
                ativo={rotaEstaAtiva(pathname, rota.router)}
                expandido={expandido}
                href={rota.router}
                badge={rota.showBadge ? unreadConversas : 0}
              />
            );
          })}
        </Box>

        {modulo && modulo.tipo === "modulo" && (
          <Box ref={painelRef} sx={{ display: "flex", height: "100%" }}>
            <PainelDoModulo
              modulo={modulo.modulo}
              rotas={getRoutesByModule(perfilAtivo, modulo.modulo.id, podeVerRota)}
              setores={getSectionsByModule(perfilAtivo, modulo.modulo.id, podeVerRota)}
              pathname={pathname}
              fixo={painelFixo}
              onAlternarFixo={alternarPainelFixo}
              onFechar={() => fecharPainel(true)}
              onNavegar={() => {
                if (!painelFixo) setModuloAberto(null);
              }}
              onKeyDown={onKeyDownPainel}
            />
          </Box>
        )}
      </Box>
    </ClickAwayListener>
  );
}
