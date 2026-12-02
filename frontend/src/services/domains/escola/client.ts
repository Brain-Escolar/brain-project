import { httpClient } from "@/services/http";
import { AtualizacaoEscolaRequest } from "./request";
import { EscolaAtualResponse, EscolaLoginResponse } from "./response";

export class EscolaApi {
  // TEMPORÁRIO: rota pública do seletor de escola do login. Por estar sob
  // "login", o interceptor não envia o token (que pode estar vencido).
  listarParaLogin(): Promise<EscolaLoginResponse[]> {
    return httpClient.get("login/escolas");
  }

  /** Nome, cor e logomarca da escola de quem está logado. */
  buscarAtual(): Promise<EscolaAtualResponse> {
    return httpClient.get("escola/atual");
  }

  atualizarAtual(dados: AtualizacaoEscolaRequest): Promise<EscolaAtualResponse> {
    return httpClient.put("escola/atual", dados);
  }

  /** Logomarca da escola: PNG, JPG ou WebP, até 2 MB. Só o ADMIN. */
  enviarLogo(arquivo: File): Promise<EscolaAtualResponse> {
    const formData = new FormData();
    formData.append("arquivo", arquivo);
    return httpClient.put("escola/atual/logo", formData);
  }

  removerLogo(): Promise<EscolaAtualResponse> {
    return httpClient.delete("escola/atual/logo");
  }
}
