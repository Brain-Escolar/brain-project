package br.com.brain.usuario.gestao;

import br.com.brain.autenticacao.DadosAutenticacao;
import br.com.brain.autenticacao.DadosAutenticacaoRepository;
import br.com.brain.autenticacao.MotivoDesativacao;
import br.com.brain.autenticacao.SituacaoLogin;
import br.com.brain.dadosPessoais.DadosPessoais;
import br.com.brain.dadosPessoais.DadosPessoaisRepository;
import br.com.brain.enums.PerfilNome;
import br.com.brain.exception.ErrosSistema;
import br.com.brain.infra.email.EmailService;
import br.com.brain.perfil.PerfilRepository;
import br.com.brain.permissao.GrupoPadraoService;
import br.com.brain.permissao.GrupoUsuarioService;
import br.com.brain.permissao.dto.AcessosGrupoUsuarioDto;
import br.com.brain.permissao.dto.AtualizacaoGrupoUsuarioDto;
import br.com.brain.permissao.dto.CadastroGrupoUsuarioDto;
import br.com.brain.permissao.dto.AdicaoMembrosDto;
import br.com.brain.usuario.UsuarioService;
import br.com.brain.usuario.gestao.dto.AlteracaoEmailPessoalDto;
import br.com.brain.usuario.gestao.dto.FiltroUsuariosDto;
import br.com.brain.usuario.gestao.dto.GrupoDoUsuarioDto;
import br.com.brain.usuario.gestao.dto.UsuarioListaDto;

import java.util.Arrays;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

/**
 * Tela de Usuários, fatia 1 (docs/permissoes.md, seção 8.7): lista, alcance
 * (RU1, RU2), controle de login e motivo da desativação (RU8). Depois, as
 * ações de login (D53 a D55): ações na linha, redefinição única, e-mail
 * pessoal e último acesso. Cada teste roda numa transação desfeita no fim.
 */
@SpringBootTest
@Transactional
@DisplayName("Tela de Usuários (com banco)")
class GestaoUsuariosIntegracaoTest {

    private static final PageRequest PAGINA = PageRequest.of(0, 50, Sort.by("dadosPessoais.nome"));

    @Autowired
    private GestaoUsuariosService service;
    @Autowired
    private GrupoUsuarioService grupoService;
    @Autowired
    private GrupoPadraoService grupoPadraoService;
    @Autowired
    private UsuarioService usuarioService;
    @Autowired
    private DadosPessoaisRepository dadosPessoaisRepository;
    @Autowired
    private DadosAutenticacaoRepository loginRepository;
    @Autowired
    private PerfilRepository perfilRepository;

    @MockitoBean
    private EmailService emailService;

    /** Quem vê a lista. DIRETOR, e não ADMIN, para não contar no RU7. */
    private DadosAutenticacao gestor;

    @BeforeEach
    void criarGestor() {
        gestor = login("Gestor", PerfilNome.DIRETOR);
    }

    // ------------------------------------------------------------ lista

    @Test
    @DisplayName("a busca acha por nome, nome social e login, e o filtro de perfil restringe")
    void buscaEPerfil() {
        var marca = marca();
        var ana = login("Ana " + marca, PerfilNome.SECRETARIO);
        var bia = login("Beatriz " + marca, PerfilNome.PROFESSOR);
        bia.getDadosPessoais().setNomeSocial("Bia Social " + marca);

        assertThat(nomes(filtro(marca, null, null))).containsExactly("Ana " + marca, "Beatriz " + marca);
        assertThat(nomes(filtro("bia social " + marca.toLowerCase(), null, null))).containsExactly("Beatriz " + marca);
        assertThat(nomes(filtro(ana.getEmail().toUpperCase(), null, null))).containsExactly("Ana " + marca);
        assertThat(nomes(filtro(marca, PerfilNome.PROFESSOR, null))).containsExactly("Beatriz " + marca);
    }

    @Test
    @DisplayName("quem não tem grupo ativo num perfil aparece como sem acesso nele; o ADMIN nunca")
    void semAcesso() {
        var marca = marca();
        var carla = login("Carla " + marca, PerfilNome.SECRETARIO, PerfilNome.ADMIN);
        var davi = login("Davi " + marca, PerfilNome.SECRETARIO);
        grupoPadraoService.vincular(davi.getDadosPessoais(), PerfilNome.SECRETARIO);
        // Só o ADMIN vê outro administrador na lista (D60).
        gestor = login("Gestor admin", PerfilNome.ADMIN);

        var linhaCarla = linha(carla);
        assertThat(linhaCarla.perfisSemAcesso()).containsExactly(PerfilNome.SECRETARIO);
        assertThat(linha(davi).perfisSemAcesso()).isEmpty();
        assertThat(nomes(new FiltroUsuariosDto(marca, null, null, null, true, null))).containsExactly("Carla " + marca);
    }

    @Test
    @DisplayName("grupo inativo aparece marcado e não conta como acesso")
    void grupoInativo() {
        var marca = marca();
        var eva = login("Eva " + marca, PerfilNome.SECRETARIO);
        var grupo = grupoService.cadastrar(new CadastroGrupoUsuarioDto(PerfilNome.SECRETARIO, "Temporário " + marca, null));
        grupoService.adicionarMembros(grupo.id(), new AdicaoMembrosDto(Set.of(idDe(eva))));
        grupoService.atualizar(grupo.id(), new AtualizacaoGrupoUsuarioDto("Temporário " + marca, null, false));

        var linha = linha(eva);

        assertThat(linha.grupos()).extracting(GrupoDoUsuarioDto::nome, GrupoDoUsuarioDto::ativo)
                .containsExactly(org.assertj.core.groups.Tuple.tuple("Temporário " + marca, false));
        assertThat(linha.perfisSemAcesso()).containsExactly(PerfilNome.SECRETARIO);
        assertThat(nomes(new FiltroUsuariosDto(marca, null, grupo.id(), null, null, null))).containsExactly("Eva " + marca);
    }

    @Test
    @DisplayName("o acesso individual não aparece como grupo: vira o selo e o filtro próprio")
    void acessoIndividual() {
        var marca = marca();
        var fabio = login("Fábio " + marca, PerfilNome.SECRETARIO);
        login("Gabi " + marca, PerfilNome.SECRETARIO);
        grupoService.salvarAcessosIndividuais(idDe(fabio), PerfilNome.SECRETARIO,
                new AcessosGrupoUsuarioDto(Set.of("CALENDARIO"), Set.of()));

        var linha = linha(fabio);

        assertThat(linha.grupos()).isEmpty();
        assertThat(linha.perfisComAcessoIndividual()).containsExactly(PerfilNome.SECRETARIO);
        assertThat(linha.perfisSemAcesso()).isEmpty();
        assertThat(nomes(new FiltroUsuariosDto(marca, null, null, null, null, true))).containsExactly("Fábio " + marca);
    }

    @Test
    @DisplayName("situação do login: aguardando verificação, ativo e desativado, com filtro")
    void situacao() {
        var marca = marca();
        var hugo = login("Hugo " + marca, PerfilNome.PROFESSOR);
        var iris = login("Iris " + marca, PerfilNome.PROFESSOR);
        iris.setVerificado(false);
        iris.setAtivo(false);
        var joao = login("João " + marca, PerfilNome.ESTUDANTE);
        usuarioService.revogarPerfil(joao.getDadosPessoais(), PerfilNome.ESTUDANTE);

        assertThat(linha(hugo).situacao()).isEqualTo(SituacaoLogin.ATIVO);
        assertThat(linha(iris).situacao()).isEqualTo(SituacaoLogin.AGUARDANDO_VERIFICACAO);
        assertThat(linha(joao).situacao()).isEqualTo(SituacaoLogin.DESATIVADO);
        assertThat(linha(joao).motivoDesativacao()).isEqualTo(MotivoDesativacao.SEM_PERFIL);
        assertThat(nomes(new FiltroUsuariosDto(marca, null, null, SituacaoLogin.DESATIVADO, null, null)))
                .containsExactly("João " + marca);
        assertThat(nomes(new FiltroUsuariosDto(marca, null, null, SituacaoLogin.AGUARDANDO_VERIFICACAO, null, null)))
                .containsExactly("Iris " + marca);
    }

    // ------------------------------------------------------------ alcance e controle

    @Test
    @DisplayName("o diretor desativa e reativa um professor; a rematrícula não desfaz a desativação (RU8)")
    void diretorDesativaEReativa() {
        var diretor = login("Diretora", PerfilNome.DIRETOR);
        var professor = login("Professor", PerfilNome.PROFESSOR);

        var desativado = service.desativar(idDe(professor), diretor);
        assertThat(desativado.situacao()).isEqualTo(SituacaoLogin.DESATIVADO);
        assertThat(desativado.motivoDesativacao()).isEqualTo(MotivoDesativacao.ADMINISTRATIVA);
        assertThat(desativado.acoes().reativar()).isTrue();

        usuarioService.concederPerfil(professor.getDadosPessoais(), PerfilNome.RESPONSAVEL, "x");
        assertThat(professor.getAtivo()).isFalse();

        var reativado = service.reativar(idDe(professor), diretor);
        assertThat(reativado.situacao()).isEqualTo(SituacaoLogin.ATIVO);
    }

    @Test
    @DisplayName("quem ficou sem perfil não é reativado pela tela")
    void naoReativaSemPerfil() {
        var diretor = login("Diretora", PerfilNome.DIRETOR);
        var aluno = login("Aluno", PerfilNome.ESTUDANTE);
        usuarioService.revogarPerfil(aluno.getDadosPessoais(), PerfilNome.ESTUDANTE);

        assertThatThrownBy(() -> service.reativar(idDe(aluno), diretor))
                .isInstanceOf(ErrosSistema.OperacaoInvalidaException.class)
                .hasMessageContaining("sem nenhum perfil");
    }

    @Test
    @DisplayName("ninguém desativa o próprio login (RU1)")
    void naoAgeSobreSiMesmo() {
        var diretor = login("Diretora", PerfilNome.DIRETOR);

        assertThatThrownBy(() -> service.desativar(idDe(diretor), diretor))
                .isInstanceOf(ErrosSistema.AcessoNegadoException.class)
                .hasMessageContaining("próprio acesso");
        assertThat(service.detalhar(idDe(diretor), diretor).acoes().bloqueio()).contains("próprio acesso");
    }

    @Test
    @DisplayName("dois degraus: o diretor não mexe no ADMIN, e o ADMIN mexe no diretor (RU2)")
    void doisDegraus() {
        var diretor = login("Diretora", PerfilNome.DIRETOR);
        var admin = login("Admin", PerfilNome.ADMIN);
        login("Outro admin", PerfilNome.ADMIN);

        // Para o diretor, o administrador nem aparece (D60). A regra de alcance continua
        // valendo para quem tem DIRETOR e ADMIN ao mesmo tempo.
        assertThatThrownBy(() -> service.desativar(idDe(admin), diretor))
                .isInstanceOf(ErrosSistema.RecursoNaoEncontradoException.class);
        assertThat(AlcanceGestaoUsuarios.motivoForaDoAlcance(Set.of(PerfilNome.DIRETOR), Set.of(PerfilNome.ADMIN)))
                .contains("administrador");
        assertThat(service.desativar(idDe(diretor), admin).situacao()).isEqualTo(SituacaoLogin.DESATIVADO);
    }

    @Test
    @DisplayName("a secretaria só age com o controle, e nunca sobre a direção")
    void secretariaPeloControle() {
        var secretaria = login("Secretária", PerfilNome.SECRETARIO);
        var professor = login("Professor", PerfilNome.PROFESSOR);
        var diretor = login("Diretor", PerfilNome.DIRETOR);

        assertThatThrownBy(() -> service.desativar(idDe(professor), secretaria))
                .isInstanceOf(ErrosSistema.AcessoNegadoException.class);
        assertThat(service.detalhar(idDe(professor), secretaria).acoes().desativar()).isFalse();

        grupoService.salvarAcessosIndividuais(idDe(secretaria), PerfilNome.SECRETARIO,
                new AcessosGrupoUsuarioDto(Set.of("USUARIOS"), Set.of("USUARIO.LOGIN.GERENCIAR")));

        assertThat(service.desativar(idDe(professor), secretaria).situacao()).isEqualTo(SituacaoLogin.DESATIVADO);
        assertThatThrownBy(() -> service.desativar(idDe(diretor), secretaria))
                .isInstanceOf(ErrosSistema.AcessoNegadoException.class)
                .hasMessageContaining("direção");
    }

    @Test
    @DisplayName("a escola nunca fica sem ADMIN ativo e verificado (RU7)")
    void ultimoAdmin() {
        var admin = login("Admin", PerfilNome.ADMIN);
        var outro = login("Outro admin", PerfilNome.ADMIN);
        // Quem age só conta se estiver ativo; aqui ele já foi desligado em outra transação.
        admin.setAtivo(false);
        loginRepository.save(admin);

        assertThatThrownBy(() -> service.desativar(idDe(outro), admin))
                .isInstanceOf(ErrosSistema.OperacaoInvalidaException.class)
                .hasMessageContaining("sem nenhum administrador");
    }

    // ------------------------------------------------------------ e-mails

    @Test
    @DisplayName("sem e-mail pessoal, a redefinição pela gestão é bloqueada, mas o e-mail pode ser cadastrado")
    void redefinicaoSemEmailPessoal() {
        var diretor = login("Diretora", PerfilNome.DIRETOR);
        var professor = login("Professor", PerfilNome.PROFESSOR);
        professor.getDadosPessoais().setEmail(" ");

        var acoes = service.detalhar(idDe(professor), diretor).acoes();
        assertThat(acoes.redefinirSenha()).isFalse();
        assertThat(acoes.alterarEmailPessoal()).isTrue();
        assertThat(service.detalhar(idDe(professor), diretor).emailPessoalMascarado()).isNull();
        assertThatThrownBy(() -> service.redefinirSenha(idDe(professor), diretor))
                .hasMessageContaining("e-mail pessoal");
        verify(emailService, never()).enviarEmailLinkSenha(anyString(), anyString(), anyString(), anyString(),
                anyBoolean(), anyString());
    }

    @Test
    @DisplayName("redefinir senha manda o link certo: redefinição a quem já entra, primeiro acesso a quem não verificou (D53)")
    void redefinirEscolheOLink() {
        var diretor = login("Diretora", PerfilNome.DIRETOR);
        var professor = login("Professor", PerfilNome.PROFESSOR);
        var novato = login("Novato", PerfilNome.PROFESSOR);
        novato.setVerificado(false);
        novato.setAtivo(false);

        service.redefinirSenha(idDe(professor), diretor);
        service.redefinirSenha(idDe(novato), diretor);

        verify(emailService, timeout(2000)).enviarEmailLinkSenha(anyString(), eq(professor.getDadosPessoais().getEmail()),
                eq(professor.getEmail()), anyString(), eq(false), eq("1 hora"));
        verify(emailService, timeout(2000)).enviarEmailLinkSenha(anyString(), eq(novato.getDadosPessoais().getEmail()),
                eq(novato.getEmail()), anyString(), eq(true), eq("72 horas"));
        assertThat(professor.getTokenSenha()).isNotNull();
        assertThat(service.detalhar(idDe(novato), diretor).acoes().redefinirSenha()).isTrue();
        assertThat(service.detalhar(idDe(professor), diretor).emailPessoalMascarado()).startsWith("pe").endsWith("@pessoal.test");
    }

    @Test
    @DisplayName("login desativado não recebe link de senha")
    void desativadoNaoRedefine() {
        var diretor = login("Diretora", PerfilNome.DIRETOR);
        var professor = login("Professor", PerfilNome.PROFESSOR);
        service.desativar(idDe(professor), diretor);

        assertThat(service.detalhar(idDe(professor), diretor).acoes().redefinirSenha()).isFalse();
        assertThatThrownBy(() -> service.redefinirSenha(idDe(professor), diretor))
                .hasMessageContaining("Reative o login");
    }

    // ------------------------------------------------------------ e-mail pessoal

    @Test
    @DisplayName("corrigir o e-mail pessoal troca o destino dos links, invalida o link pendente e não mexe no login")
    void alteraEmailPessoal() {
        var diretor = login("Diretora", PerfilNome.DIRETOR);
        var professor = login("Professor", PerfilNome.PROFESSOR);
        var loginAntes = professor.getEmail();
        service.redefinirSenha(idDe(professor), diretor);
        assertThat(professor.getTokenSenha()).isNotNull();
        var novo = "novo-" + marca().toLowerCase() + "@gmail.test";

        var detalhe = service.alterarEmailPessoal(idDe(professor), new AlteracaoEmailPessoalDto("  " + novo + " "),
                diretor);

        var salvo = loginRepository.findByDadosPessoaisId(idDe(professor)).orElseThrow();
        assertThat(salvo.getDadosPessoais().getEmail()).isEqualTo(novo);
        assertThat(salvo.getTokenSenha()).isNull();
        assertThat(salvo.getEmail()).isEqualTo(loginAntes);
        assertThat(detalhe.emailPessoalMascarado()).startsWith("no").endsWith("@gmail.test");
    }

    @Test
    @DisplayName("o e-mail pessoal não repete o de outra pessoa nem o atual")
    void emailPessoalRepetido() {
        var diretor = login("Diretora", PerfilNome.DIRETOR);
        var professor = login("Professor", PerfilNome.PROFESSOR);
        var outra = login("Outra", PerfilNome.PROFESSOR);

        assertThatThrownBy(() -> service.alterarEmailPessoal(idDe(professor),
                new AlteracaoEmailPessoalDto(outra.getDadosPessoais().getEmail().toUpperCase()), diretor))
                .hasMessageContaining("outra pessoa");
        assertThatThrownBy(() -> service.alterarEmailPessoal(idDe(professor),
                new AlteracaoEmailPessoalDto(professor.getDadosPessoais().getEmail()), diretor))
                .hasMessageContaining("já é o e-mail pessoal");
    }

    @Test
    @DisplayName("o e-mail pessoal segue as travas do login: o próprio, o alcance e o controle")
    void emailPessoalComTravas() {
        var diretor = login("Diretora", PerfilNome.DIRETOR);
        var admin = login("Admin", PerfilNome.ADMIN);
        var secretaria = login("Secretária", PerfilNome.SECRETARIO);
        var professor = login("Professor", PerfilNome.PROFESSOR);
        var dados = new AlteracaoEmailPessoalDto("qualquer-" + marca().toLowerCase() + "@gmail.test");

        assertThatThrownBy(() -> service.alterarEmailPessoal(idDe(diretor), dados, diretor))
                .isInstanceOf(ErrosSistema.AcessoNegadoException.class);
        assertThatThrownBy(() -> service.alterarEmailPessoal(idDe(admin), dados, diretor))
                .isInstanceOf(ErrosSistema.RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> service.alterarEmailPessoal(idDe(professor), dados, secretaria))
                .isInstanceOf(ErrosSistema.AcessoNegadoException.class);
        assertThat(service.detalhar(idDe(professor), secretaria).acoes().alterarEmailPessoal()).isFalse();
    }

    // ------------------------------------------------------------ lista e último acesso

    @Test
    @DisplayName("a linha da lista traz as ações de quem vê, com o mesmo bloqueio do detalhe (D53)")
    void acoesNaLinha() {
        var marca = marca();
        var professor = login("Professor " + marca, PerfilNome.PROFESSOR);
        var desativado = login("Desativado " + marca, PerfilNome.PROFESSOR);
        service.desativar(idDe(desativado), gestor);
        var secretaria = login("Secretária " + marca, PerfilNome.SECRETARIO);

        var linhaProfessor = linha(professor);
        assertThat(linhaProfessor.acoes().redefinirSenha()).isTrue();
        assertThat(linhaProfessor.acoes().desativar()).isTrue();
        assertThat(linhaProfessor.emailPessoalMascarado()).endsWith("@pessoal.test");
        assertThat(linha(desativado).acoes().reativar()).isTrue();
        assertThat(linha(desativado).acoes().redefinirSenha()).isFalse();
        assertThat(linha(gestor).acoes().bloqueio()).contains("próprio acesso");

        var vistaPelaSecretaria = service.listar(filtro(professor.getEmail(), null, null), PAGINA, secretaria)
                .getContent().getFirst().acoes();
        assertThat(vistaPelaSecretaria.bloqueio()).contains("não alterá-lo");
    }

    @Test
    @DisplayName("o último acesso aparece na lista e no detalhe; quem não entrou fica sem registro (D55)")
    void ultimoAcesso() {
        var professor = login("Professor", PerfilNome.PROFESSOR);
        assertThat(linha(professor).ultimoAcesso()).isNull();

        usuarioService.registrarAcesso(professor);

        assertThat(linha(professor).ultimoAcesso()).isNotNull();
        assertThat(service.detalhar(idDe(professor), gestor).ultimoAcesso()).isNotNull();
    }

    @Test
    @DisplayName("e-mail mascarado mostra só o começo e o domínio")
    void mascara() {
        assertThat(GestaoUsuariosService.mascarar("ana.souza@gmail.com")).isEqualTo("an*******@gmail.com");
        assertThat(GestaoUsuariosService.mascarar("ab@x.com")).isEqualTo("a***@x.com");
        assertThat(GestaoUsuariosService.mascarar(null)).isNull();
    }

    // ------------------------------------------------------------ apoio

    private java.util.List<String> nomes(FiltroUsuariosDto filtro) {
        return service.listar(filtro, PAGINA, gestor).getContent().stream().map(UsuarioListaDto::nome).toList();
    }

    private static FiltroUsuariosDto filtro(String busca, PerfilNome perfil, Long grupoId) {
        return new FiltroUsuariosDto(busca, perfil, grupoId, null, null, null);
    }

    private UsuarioListaDto linha(DadosAutenticacao login) {
        return service.listar(filtro(login.getEmail(), null, null), PAGINA, gestor).getContent().getFirst();
    }

    private static String marca() {
        return "Marca" + UUID.randomUUID().toString().substring(0, 6);
    }

    private static Long idDe(DadosAutenticacao login) {
        return login.getDadosPessoais().getId();
    }

    private DadosAutenticacao login(String nome, PerfilNome... perfis) {
        var sufixo = UUID.randomUUID().toString().substring(0, 8);
        var dados = new DadosPessoais();
        dados.setNome(nome);
        dados.setEmail("pessoa-" + sufixo + "@pessoal.test");
        Arrays.stream(perfis).forEach(perfil -> dados.getPerfis().add(perfilRepository.findByNome(perfil)));
        var salvo = dadosPessoaisRepository.save(dados);

        var login = new DadosAutenticacao();
        login.setEmail("login-" + sufixo + "@escola.test");
        login.setSenha("nao-usada");
        login.setVerificado(true);
        login.setAtivo(true);
        login.setDadosPessoais(salvo);
        return loginRepository.save(login);
    }
}
