package br.com.brain.implantacao.dto;

import java.util.List;

/**
 * Resposta de validar e de importar.
 *
 * @param valido    sem nenhum erro: a importação pode ser feita
 * @param importado a importação foi gravada (sempre falso em validar)
 * @param ano       o ano letivo da planilha (nulo se não foi informado)
 * @param erros     o que corrigir, aba por aba e linha por linha
 * @param resumo    quantos registros de cada aba são novos e quantos já existiam
 *                  (estes são atualizados com o que está na planilha)
 */
public record ResultadoImplantacaoDto(
        boolean valido,
        boolean importado,
        Integer ano,
        List<Erro> erros,
        List<ResumoAba> resumo) {

    /** @param linha a linha no Excel; nula para erro da aba ou do arquivo inteiro */
    public record Erro(String aba, Integer linha, String mensagem) {
    }

    public record ResumoAba(String aba, int novos, int existentes) {
    }
}
