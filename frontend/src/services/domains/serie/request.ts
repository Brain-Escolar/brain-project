export interface SeriePostRequest {
  nome: string;
  segmentoId: number;
}

export interface SeriePutRequest extends SeriePostRequest {
  id: string;
}
