"use client";

import * as React from "react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import {
  AppBar as MuiAppBar,
  Badge,
  Container,
  IconButton,
  Toolbar,
  Typography,
} from "@mui/material";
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
import { DynamicModuleMenu } from "@/components/appBar/dynamicModuleMenu/DynamicModuleMenu";
import { MobileNavDrawer } from "@/components/appBar/mobileNavDrawer/MobileNavDrawer";
import { getMenuOrdenado } from "@/constants/routesConfig";
import { useEscolaAtual } from "@/hooks/useEscolaAtual";
import { MarcaDaEscola } from "@/components/appBar/MarcaDaEscola";

export default function AppBar() {
  const pathname = usePathname();
  const { user } = useAuth();
  const theme = useTheme();
  const [mobileNavOpen, setMobileNavOpen] = React.useState(false);

  const { perfilAtivo } = usePerfilAtivo();
  const { podeVerRota } = usePermissoes();
  // Identidade, não permissão: o seletor de aluno é de quem navega como responsável.
  const atuarPorAlunoVinculado = perfilAtivo === UserRoleEnum.RESPONSAVEL;
  const unreadConversas = useUnreadConversas();
  const { data: escola } = useEscolaAtual();

  // O menu segue o perfil ATIVO, nao a uniao dos perfis: quem acumula troca no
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
  const accent = theme.palette.primary.main; // cor da escola (azul Brain por padrão)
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
        borderBottom: "1px solid",
        borderBottomColor: appBarBorder,
        boxShadow: "var(--shadows-level1)",
      }}
    >
      <Container maxWidth={false} disableGutters sx={{ px: { xs: 2, sm: 3 } }}>
        <Toolbar disableGutters sx={{ minHeight: "4rem" }}>
          <IconButton
            aria-label="Abrir menu"
            onClick={() => setMobileNavOpen(true)}
            sx={{ display: { xs: "inline-flex", md: "none" }, mr: 1, color: appBarText }}
          >
            <MenuRounded />
          </IconButton>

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

          <Box
            sx={{
              display: { xs: "none", md: "flex" },
              alignItems: "center",
              justifyContent: "flex-start",
              // Menu maior que a tela quebra em mais uma linha: sem isso, ele
              // empurrava o sino e o avatar para fora, e não há como rolar até lá.
              flexWrap: "wrap",
              minWidth: 0,
              columnGap: 2.5,
              // Folga para o contador de "Fale conosco" não cortar no topo da tela.
              py: 0.75,
              ml: 3,
            }}
          >
            {itensDoMenu.map((item) => {
              if (item.tipo === "modulo") {
                const mod = item.modulo;
                return (
                  <DynamicModuleMenu
                    key={mod.id}
                    role={perfilAtivo}
                    moduleId={mod.id}
                    moduleText={mod.text}
                    moduleIcon={mod.icon}
                    menuBg={menuBg}
                    menuHoverBg={menuHoverBg}
                    textColor={appBarText}
                    mutedTextColor={appBarTextMuted}
                    borderColor={appBarBorder}
                    accentColor={accent}
                  />
                );
              }
              const route = item.rota;
              const isActive = pathname === route.router;
              const badgeCount = route.showBadge ? unreadConversas : 0;
              return (
                <Link key={route.router} href={route.router} style={{ textDecoration: "none" }}>
                  <Badge badgeContent={badgeCount} color="error" max={99}>
                    <Box
                      sx={{
                        display: "flex",
                        alignItems: "center",
                        gap: 0.75,
                        py: 0.5,
                        color: isActive ? accent : appBarTextMuted,
                        transition: "color 0.15s ease",
                        "&:hover": { color: theme.palette.text.primary },
                      }}
                    >
                      {React.cloneElement(route.icon, { sx: { fontSize: 20, color: "inherit" } })}
                      <Typography
                        variant="caption"
                        sx={{
                          fontWeight: isActive ? 600 : 500,
                          color: "inherit",
                          fontSize: "14px",
                        }}
                      >
                        {route.text}
                      </Typography>
                    </Box>
                  </Badge>
                </Link>
              );
            })}
          </Box>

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
        open={mobileNavOpen}
        onClose={() => setMobileNavOpen(false)}
        role={perfilAtivo}
        itens={itensDoMenu}
        unreadConversas={unreadConversas}
        nomeEscola={escola?.nome}
        logoEscola={escola?.logoUrl}
      />
    </MuiAppBar>
  );
}
