package br.com.brain.usuario.gestao.dto;

import br.com.brain.enums.PerfilNome;

import java.util.List;

/**
 * Aba Acessos individuais da página da pessoa (D59): os perfis em que ela pode
 * ter acesso individual (todos os dela, menos o ADMIN, que não passa por
 * grupos) e, quando quem vê não pode alterar, o motivo (o próprio acesso ou
 * fora do alcance). Com bloqueio, a aba só mostra.
 */
public record AcessosIndividuaisSecaoDto(List<PerfilNome> perfis, String bloqueio) {
}
