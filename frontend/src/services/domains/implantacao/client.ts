import { httpClient } from "@/services/http";
import { ResultadoImplantacaoResponse } from "./response";

const BASE_ROUTE = "implantacao";

function comArquivo(arquivo: File): FormData {
  const formData = new FormData();
  formData.append("arquivo", arquivo);
  return formData;
}

/** Planilha de implantação da escola (Gestão Escolar › Implantação). Direção e Admin. */
export class ImplantacaoApi {
  /** O .xlsx do ano em vista, já preenchido com o que a escola tem cadastrado. */
  baixarTemplate(): Promise<Blob> {
    return httpClient.get(`${BASE_ROUTE}/template`, { responseType: "blob" });
  }

  /** Confere a planilha sem gravar nada. */
  validar(arquivo: File): Promise<ResultadoImplantacaoResponse> {
    return httpClient.post(`${BASE_ROUTE}/validar`, comArquivo(arquivo));
  }

  /** Grava tudo de uma vez; com qualquer erro, nada é gravado. */
  importar(arquivo: File): Promise<ResultadoImplantacaoResponse> {
    return httpClient.post(`${BASE_ROUTE}/importar`, comArquivo(arquivo));
  }
}
