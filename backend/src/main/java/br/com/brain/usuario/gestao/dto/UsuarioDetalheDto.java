package br.com.brain.usuario.gestao.dto;

import br.com.brain.autenticacao.MotivoDesativacao;
import br.com.brain.autenticacao.SituacaoLogin;
import br.com.brain.enums.PerfilNome;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Cabeçalho e login da página da pessoa na tela de Usuários.
 *
 * O e-mail pessoal vai mascarado: é para onde seguem os links de senha (D48),
 * e a tela só precisa mostrar que ele existe e reconhecível.
 *
 * secoes diz o que mais quem vê pode abrir. perfisDeFuncao vem vazio para
 * quem não tem USUARIO.PERFIS.GERENCIAR. acessosIndividuais vem nulo para
 * quem não tem USUARIO.ACESSOS_INDIVIDUAIS.GERENCIAR.
 */
public record UsuarioDetalheDto(
        Long dadosPessoaisId,
        String nome,
        String nomeSocial,
        String email,
        String emailPessoalMascarado,
        List<PerfilNome> perfis,
        SituacaoLogin situacao,
        MotivoDesativacao motivoDesativacao,
        LocalDateTime ultimoAcesso,
        List<OrigemCadastroDto> origens,
        AcoesLoginDto acoes,
        SecoesDto secoes,
        List<PerfilDeFuncaoDto> perfisDeFuncao,
        AcessosIndividuaisSecaoDto acessosIndividuais) {
}
