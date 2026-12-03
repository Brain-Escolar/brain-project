import axios, { AxiosInstance, AxiosRequestConfig } from "axios";
import { HttpClient, RequestOptions } from "./";
import { logout } from "@/utils/auth";
import { CABECALHO_ANO_LETIVO, lerAnoLetivoSelecionado } from "./anoLetivoSelecionado";

/** Resposta do servidor quando o login foi desativado com a sessão aberta (D54). */
const LOGIN_DESATIVADO = "LOGIN_DESATIVADO";

export class AxiosHttpClient implements HttpClient {
  private readonly client: AxiosInstance;

  constructor(baseURL: string, config?: AxiosRequestConfig) {
    this.client = axios.create({
      baseURL,
      ...config,
    });

    // Interceptor para adicionar automaticamente o Bearer token em todas as requisições
    this.client.interceptors.request.use(
      (config) => {
        // Não adicionar token para rotas de login
        const isLoginRoute = config.url?.includes("login");

        // Verifica se existe token no localStorage e não é uma rota de login
        if (typeof window !== "undefined" && !isLoginRoute) {
          const token = localStorage.getItem("access_token");
          if (token) {
            config.headers.Authorization = `Bearer ${token}`;
          }
          const ano = lerAnoLetivoSelecionado();
          if (ano != null) {
            config.headers[CABECALHO_ANO_LETIVO] = String(ano);
          }
        }
        return config;
      },
      (error) => {
        return Promise.reject(error);
      },
    );

    // Login desativado com a sessão aberta: o servidor já recusa tudo, então
    // a sessão acaba aqui, com o aviso na tela de login.
    this.client.interceptors.response.use(
      (response) => response,
      (error) => {
        if (
          typeof window !== "undefined" &&
          axios.isAxiosError(error) &&
          error.response?.status === 401 &&
          error.response.data?.code === LOGIN_DESATIVADO
        ) {
          logout("/login?sessao=desativada");
        }
        return Promise.reject(error);
      },
    );
  }

  async get<TResponse, TParams = Record<string, unknown>>(
    url: string,
    options?: RequestOptions<TParams>,
  ): Promise<TResponse> {
    try {
      const response = await this.client.get<TResponse>(url, {
        params: options?.params,
        headers: options?.headers,
        responseType: options?.responseType,
      });
      return response.data;
    } catch (error) {
      throw this.handleError(error);
    }
  }

  async post<TRequest, TResponse>(
    url: string,
    data?: TRequest,
    options?: RequestOptions,
  ): Promise<TResponse> {
    try {
      const response = await this.client.post<TResponse>(url, data, {
        headers: options?.headers,
        params: options?.params,
      });
      return response.data;
    } catch (error) {
      throw this.handleError(error);
    }
  }

  async put<TRequest, TResponse>(
    url: string,
    data?: TRequest,
    options?: RequestOptions,
  ): Promise<TResponse> {
    try {
      const response = await this.client.put<TResponse>(url, data, {
        headers: options?.headers,
        params: options?.params,
      });
      return response.data;
    } catch (error) {
      throw this.handleError(error);
    }
  }

  async patch<TRequest, TResponse>(
    url: string,
    data?: TRequest,
    options?: RequestOptions,
  ): Promise<TResponse> {
    try {
      const response = await this.client.patch<TResponse>(url, data, {
        headers: options?.headers,
        params: options?.params,
      });
      return response.data;
    } catch (error) {
      throw this.handleError(error);
    }
  }

  async delete<TResponse, TParams = Record<string, unknown>>(
    url: string,
    options?: RequestOptions<TParams>,
  ): Promise<TResponse> {
    try {
      const response = await this.client.delete<TResponse>(url, {
        headers: options?.headers,
        params: options?.params,
      });
      return response.data;
    } catch (error) {
      throw this.handleError(error);
    }
  }

  private handleError(error: unknown): Error {
    if (axios.isAxiosError(error)) {
      const status = error.response?.status;
      const message = error.response?.data?.message || error.response?.statusText || error.message;
      return Object.assign(new Error(`HTTP Error: ${message}`), { status });
    }

    return new Error("Unexpected error");
  }
}
