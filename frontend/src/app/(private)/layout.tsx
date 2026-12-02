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
import { Container } from "@mui/material";

function PrivateLayoutContent({ children }: { children: React.ReactNode }) {

  return (
    <S.Container>
      <SincronizaEscola />
      <AppBar />
      <S.Content>
        <Container maxWidth="lg" sx={{ py: 2 }}>
          <Breadcrumbs />
          <AvisoAnoLetivo />
          <GuardaDeTela>{children}</GuardaDeTela>
        </Container>
      </S.Content>
    </S.Container>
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
