export interface SegmentoPostRequest {
  nome: string;
}

export interface SegmentoPutRequest extends SegmentoPostRequest {
  id: string;
}
