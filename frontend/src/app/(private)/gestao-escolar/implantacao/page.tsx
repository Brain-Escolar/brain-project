export const dynamic = "force-dynamic";

import { Metadata } from "next";
import { generateTitlePage } from "@/utils/utils";
import ImplantacaoContent from "./ImplantacaoContent";

export const metadata: Metadata = {
  title: generateTitlePage("Implantação"),
  description:
    "Cadastro da estrutura da escola por planilha: unidades, séries, turmas, professores e grade",
};

export default function ImplantacaoPage() {
  return <ImplantacaoContent />;
}
