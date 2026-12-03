"use client";

import { Suspense } from "react";
import AppBar from "@/components/appBar/appBar";
import Breadcrumbs from "@/components/breadcrumbs";
import { BreadcrumbProvider } from "@/contexts/BreadcrumbContext";
import { AlunoSelecionadoProvider } from "@/contexts/AlunoSelecionadoContext";
import { PerfilAtivoProvider } from "@/contexts/PerfilAtivoContext";
import GuardaDeTela from "@/components/guardaDeTela/GuardaDeTela";
import { AnoLetivoProvider } from "@/contexts/AnoLetivoContext";
import AvisoAnoLetivo from "@/components/seletorAnoLetivo/AvisoAnoLetivo";
import SincronizaEscola from "@/components/escolaAtual/SincronizaEscola";
import * as S from "./styles";
import { Box, Container } from "@mui/material";
import { MenuLateral } from "@/components/menuLateral/MenuLateral";
import { MenuLateralProvider } from "@/contexts/MenuLateralContext";

function PrivateLayoutContent({ children }: { children: React.ReactNode }) {
  return (
    <MenuLateralProvider>
      <S.Container>
        <SincronizaEscola />
        <AppBar />
        {/*
          Topo e menu lateral formam uma moldura única (fundo "paper", sem linha
          entre eles); a página fica numa folha de cantos arredondados ao lado.
          No celular não há rail: a folha ocupa a largura toda.
        */}
        <Box
          sx={{
            flex: 1,
            minHeight: 0,
            mt: "4rem",
            display: "flex",
            bgcolor: "background.paper",
          }}
        >
          <MenuLateral />
          <Box
            sx={{
              flex: 1,
              minWidth: 0,
              overflowY: "auto",
              scrollbarGutter: "stable",
              bgcolor: "background.default",
              borderTop: { md: "1px solid" },
              borderLeft: { md: "1px solid" },
              borderColor: { md: "divider" },
              borderTopLeftRadius: { md: 20 },
            }}
          >
            <Container maxWidth="lg" sx={{ py: 2 }}>
              <Breadcrumbs />
              <AvisoAnoLetivo />
              <GuardaDeTela>{children}</GuardaDeTela>
            </Container>
          </Box>
        </Box>
      </S.Container>
    </MenuLateralProvider>
  );
}

export default function PrivateLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <Suspense>
      <BreadcrumbProvider>
        {/*
          O provider e montado para todos os perfis, mas so busca dados quando
          o usuario e RESPONSAVEL — para os demais o hook devolve alunoId null
          e as telas compartilhadas seguem com a fonte de dados de sempre.
        */}
        {/* PerfilAtivo vem primeiro: o AlunoSelecionado decide se busca dados
            olhando qual perfil está ativo. */}
        <PerfilAtivoProvider>
          <AnoLetivoProvider>
            <AlunoSelecionadoProvider>
              <PrivateLayoutContent>{children}</PrivateLayoutContent>
            </AlunoSelecionadoProvider>
          </AnoLetivoProvider>
        </PerfilAtivoProvider>
      </BreadcrumbProvider>
    </Suspense>
  );
}
