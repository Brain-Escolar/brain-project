"use client";

import * as React from "react";
import Link from "next/link";
import { AppBar as MuiAppBar, Container, IconButton, Toolbar, useMediaQuery } from "@mui/material";
import Box from "@mui/material/Box";
import MenuRounded from "@mui/icons-material/MenuRounded";
import { useAuth } from "@/hooks/useAuth";
import { useUnreadConversas } from "@/hooks/useConversas";
import { NotificationMenu } from "@/components/appBar/notificationMenu";
import SeletorAluno from "@/components/seletorAluno";
import SeletorPerfil from "@/components/seletorPerfil";
import SeletorAnoLetivo from "@/components/seletorAnoLetivo";
import { usePerfilAtivo } from "@/contexts/PerfilAtivoContext";
import { usePermissoes } from "@/hooks/usePermissoes";
import { UserRoleEnum } from "@/enums";
import { useTheme } from "@mui/material/styles";
import { UserMenu } from "@/components/appBar/userMenu";
import { MobileNavDrawer } from "@/components/appBar/mobileNavDrawer/MobileNavDrawer";
import { getMenuOrdenado } from "@/constants/routesConfig";
import { useEscolaAtual } from "@/hooks/useEscolaAtual";
import { MarcaDaEscola } from "@/components/appBar/MarcaDaEscola";
import { LARGURA_RAIL } from "@/components/menuLateral/MenuLateral";
import { useMenuLateral } from "@/contexts/MenuLateralContext";

export default function AppBar() {
  const { user } = useAuth();
  const theme = useTheme();
  const desktop = useMediaQuery(theme.breakpoints.up("md"));
  const { expandido, alternarExpandido, gavetaAberta, setGavetaAberta } = useMenuLateral();

  const { perfilAtivo } = usePerfilAtivo();
  const { podeVerRota } = usePermissoes();
  // Identidade, não permissão: o seletor de aluno é de quem navega como responsável.
  const atuarPorAlunoVinculado = perfilAtivo === UserRoleEnum.RESPONSAVEL;
  const unreadConversas = useUnreadConversas();
  const { data: escola } = useEscolaAtual();

  // A gaveta do celular segue o perfil ATIVO, nao a uniao dos perfis: quem acumula troca no
  // SeletorPerfil e ve um mundo por vez. E so mostra as telas liberadas nos
  // grupos da pessoa (podeVerRota).
  // Início primeiro, depois o trabalho do perfil, a comunicação e a administração.
  const itensDoMenu = React.useMemo(
    () => (perfilAtivo ? getMenuOrdenado(perfilAtivo, podeVerRota) : []),
    [perfilAtivo, podeVerRota],
  );

  // perfilAtivo resolve no primeiro efeito; ate la nao ha menu a montar.
  if (!user || !perfilAtivo) {
    return null;
  }

  // Cores derivadas do Design System Brain (tema MUI: claro/escuro automático).
  const appBarBg = theme.palette.background.paper;
  const appBarBorder = theme.palette.divider;
  const appBarText = theme.palette.text.primary;
  const appBarTextMuted = theme.palette.text.secondary;
  const menuBg = theme.palette.background.paper;
  const menuHoverBg = theme.palette.action.hover;

  return (
    <MuiAppBar
      position="fixed"
      color="default"
      sx={{
        width: "100%",
        bgcolor: appBarBg,
        color: appBarText,
        // No desktop o topo emenda no menu lateral (mesma moldura, sem linha);
        // no celular continua separado da página por uma linha.
        borderBottom: { xs: "1px solid", md: "none" },
        borderBottomColor: appBarBorder,
        boxShadow: { xs: "var(--shadows-level1)", md: "none" },
      }}
    >
      <Container
        maxWidth={false}
        disableGutters
        sx={{ pl: { xs: 2, sm: 3, md: 0 }, pr: { xs: 2, sm: 3 } }}
      >
        <Toolbar disableGutters sx={{ minHeight: "4rem" }}>
          {/* No desktop o botão fica centrado na coluna do rail, alinhado aos ícones. */}
          <Box
            sx={{
              width: { md: LARGURA_RAIL },
              display: "flex",
              justifyContent: { md: "center" },
              flex: "none",
              mr: { xs: 1, md: 0.5 },
            }}
          >
            <IconButton
              aria-label={desktop ? (expandido ? "Recolher menu" : "Expandir menu") : "Abrir menu"}
              aria-expanded={desktop ? expandido : gavetaAberta}
              onClick={() => (desktop ? alternarExpandido() : setGavetaAberta(true))}
              sx={{ color: appBarText }}
            >
              <MenuRounded />
            </IconButton>
          </Box>

          {/* Logo com o nome da escola embaixo, em todas as telas. */}
          <Link
            href="/"
            aria-label={escola?.nome ? `${escola.nome}: ir para o início` : "Ir para o início"}
            style={{
              display: "inline-flex",
              alignItems: "center",
              textDecoration: "none",
              minWidth: 0,
            }}
          >
            <MarcaDaEscola nome={escola?.nome} logoUrl={escola?.logoUrl} />
          </Link>

          <Box sx={{ flexGrow: 1 }} />

          {/*
            `ml` porque o espacador flex acima colapsa para zero quando o grupo
            ocupa a largura toda -- no celular o nome do aluno encostava no logo.
          */}
          <Box
            sx={{
              flexGrow: 0,
              flexShrink: 0,
              display: "flex",
              alignItems: "center",
              gap: 1.5,
              ml: 2,
            }}
          >
            <SeletorAnoLetivo />
            <SeletorPerfil />
            {atuarPorAlunoVinculado && <SeletorAluno />}
            <NotificationMenu />
            <UserMenu
              user={{ email: user.email, name: user.name, role: perfilAtivo }}
              menuBg={menuBg}
              menuHoverBg={menuHoverBg}
              textColor={appBarText}
              mutedTextColor={appBarTextMuted}
              dividerColor={appBarBorder}
              avatarSrc="/static/images/avatar/2.jpg"
            />
          </Box>
        </Toolbar>
      </Container>

      <MobileNavDrawer
        open={gavetaAberta && !desktop}
        onClose={() => setGavetaAberta(false)}
        role={perfilAtivo}
        itens={itensDoMenu}
        unreadConversas={unreadConversas}
        nomeEscola={escola?.nome}
        logoEscola={escola?.logoUrl}
      />
    </MuiAppBar>
  );
}
