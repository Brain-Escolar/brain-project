/** Um problema da planilha. `linha` é a linha no Excel; nula para erro da aba inteira. */
export interface ErroImplantacao {
  aba: string;
  linha: number | null;
  mensagem: string;
}

/** Quantos registros da aba são novos e quantos já existiam (estes são atualizados). */
export interface ResumoAbaImplantacao {
  aba: string;
  novos: number;
  existentes: number;
}

/** Resposta de POST /implantacao/validar e /implantacao/importar. */
export interface ResultadoImplantacaoResponse {
  /** Sem nenhum erro: pode importar. */
  valido: boolean;
  /** A importação foi gravada (sempre falso em validar). */
  importado: boolean;
  ano: number | null;
  erros: ErroImplantacao[];
  resumo: ResumoAbaImplantacao[];
}
