/** Tela Escola (PUT /escola/atual). */
export interface AtualizacaoEscolaRequest {
  nome: string;
  /** #RRGGBB, a cor que a escola escolheu (sem o ajuste de contraste). */
  cor: string;
}
