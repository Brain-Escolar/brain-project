package br.com.brain.usuario.gestao.dto;

/**
 * O que quem está vendo pode fazer com o login desta pessoa agora. A tela usa
 * para mostrar os botões; o servidor confere de novo em cada ação.
 *
 * redefinirSenha manda o link certo para a situação (D53): primeiro acesso a
 * quem ainda não verificou, redefinição a quem já entra. Fica falso no login
 * desativado e sem e-mail pessoal, que alterarEmailPessoal resolve.
 *
 * bloqueio explica por que nada pode ser feito (sem o controle, o próprio
 * login, fora do alcance). Nulo quando as ações dependem só da situação.
 */
public record AcoesLoginDto(
        boolean desativar,
        boolean reativar,
        boolean redefinirSenha,
        boolean alterarEmailPessoal,
        String bloqueio) {
}
