import { IBrainResult } from "@/services/commoResponse";
import { httpClient } from "@/services/http";
import { SegmentoPostRequest, SegmentoPutRequest } from "./request";
import { SegmentoResponse } from "./response";

const BASE_ROUTE = "segmento";

export class SegmentoApi {
  getListaSegmentos(): Promise<IBrainResult<SegmentoResponse>> {
    return httpClient.get(`${BASE_ROUTE}`, { params: { size: 200 } });
  }

  getSegmentoById(id: string): Promise<SegmentoResponse> {
    return httpClient.get(`${BASE_ROUTE}/${id}`);
  }

  criarSegmento(request: SegmentoPostRequest): Promise<SegmentoResponse> {
    return httpClient.post(`${BASE_ROUTE}`, request);
  }

  atualizarSegmento(request: SegmentoPutRequest): Promise<SegmentoResponse> {
    return httpClient.put(`${BASE_ROUTE}/${request.id}`, { nome: request.nome });
  }

  deleteSegmento(id: string): Promise<void> {
    return httpClient.delete(`${BASE_ROUTE}/${id}`);
  }
}
