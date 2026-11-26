import { Metadata } from "next";
import { generateTitlePage } from "@/utils/utils";
import EscolaContent from "./EscolaContent";

export const metadata: Metadata = {
  title: generateTitlePage("Escola"),
  description: "Nome da escola e cor do sistema",
};

export default function EscolaPage() {
  return <EscolaContent />;
}
