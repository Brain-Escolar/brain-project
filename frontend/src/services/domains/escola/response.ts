export interface EscolaLoginResponse {
  codigo: string;
  nome: string;
  /** #RRGGBB, a cor que a escola escolheu (sem o ajuste de contraste). */
  cor: string;
}

/** A escola de quem está logado (GET /escola/atual). */
export interface EscolaAtualResponse {
  codigo: string;
  nome: string;
  /** #RRGGBB, a cor que a escola escolheu (sem o ajuste de contraste). */
  cor: string;
}
