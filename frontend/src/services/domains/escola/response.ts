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
  /** Link temporário (12 horas) da logomarca no S3; nulo sem logomarca. */
  logoUrl: string | null;
}
