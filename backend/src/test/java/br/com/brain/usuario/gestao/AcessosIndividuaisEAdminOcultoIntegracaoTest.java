package br.com.brain.usuario.gestao;

import br.com.brain.autenticacao.DadosAutenticacao;
import br.com.brain.autenticacao.DadosAutenticacaoRepository;
import br.com.brain.dadosPessoais.DadosPessoais;
import br.com.brain.dadosPessoais.DadosPessoaisRepository;
import br.com.brain.enums.PerfilNome;
import br.com.brain.exception.ErrosSistema;
import br.com.brain.infra.email.EmailService;
import br.com.brain.perfil.PerfilRepository;
import br.com.brain.permissao.CatalogoPermissaoService;
import br.com.brain.permissao.GrupoUsuarioService;
import br.com.brain.permissao.PermissoesUsuarioService;
import br.com.brain.permissao.dto.AcessosGrupoUsuarioDto;
import br.com.brain.permissao.dto.TelaCatalogoDto;
import br.com.brain.usuario.gestao.dto.FiltroUsuariosDto;
import br.com.brain.usuario.gestao.dto.UsuarioListaDto;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;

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

/**
 * Administradores escondidos de quem não é administrador (D60), aba Acessos
 * individuais da página da pessoa (D59) e a tela Escola só do ADMIN (D58).
 */
@SpringBootTest
@Transactional
@DisplayName("Usuários: administrador oculto, acessos individuais e tela Escola")
class AcessosIndividuaisEAdminOcultoIntegracaoTest {

    private static final PageRequest PAGINA = PageRequest.of(0, 50, Sort.by("dadosPessoais.nome"));

    @Autowired
    private GestaoUsuariosService service;
    @Autowired
    private PerfisUsuarioService perfisService;
    @Autowired
    private GrupoUsuarioService grupoService;
    @Autowired
    private CatalogoPermissaoService catalogoService;
    @Autowired
    private PermissoesUsuarioService permissoesService;
    @Autowired
    private DadosPessoaisRepository dadosPessoaisRepository;
    @Autowired
    private DadosAutenticacaoRepository loginRepository;
    @Autowired
    private PerfilRepository perfilRepository;

    @MockitoBean
    private EmailService emailService;

    // ------------------------------------------------------------ D60

    @Test
    @DisplayName("o diretor não vê administradores na lista; o ADMIN vê todos")
    void listaSemAdministrador() {
        var marca = marca();
        var diretor = login("Diretor " + marca, PerfilNome.DIRETOR);
        var admin = login("Admin " + marca, PerfilNome.ADMIN);
        login("Ana " + marca, PerfilNome.SECRETARIO, PerfilNome.ADMIN);
        login("Beto " + marca, PerfilNome.PROFESSOR);

        assertThat(nomes(marca, null, diretor)).containsExactly("Beto " + marca, "Diretor " + marca);
        assertThat(nomes(marca, PerfilNome.ADMIN, diretor)).isEmpty();
        assertThat(nomes(marca, null, admin))
                .containsExactly("Admin " + marca, "Ana " + marca, "Beto " + marca, "Diretor " + marca);
    }

    @Test
    @DisplayName("pelo endereço, o administrador não existe para o diretor (404), em nenhuma seção")
    void detalheDoAdministrador() {
        var diretor = login("Diretor", PerfilNome.DIRETOR);
        var admin = login("Admin", PerfilNome.ADMIN);
        var outroAdmin = login("Outro admin", PerfilNome.ADMIN);
        var id = idDe(admin);

        assertThatThrownBy(() -> service.detalhar(id, diretor))
                .isInstanceOf(ErrosSistema.RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> service.acessoEfetivo(id, diretor))
                .isInstanceOf(ErrosSistema.RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> service.desativar(id, diretor))
                .isInstanceOf(ErrosSistema.RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> perfisService.previa(id, PerfilNome.DIRETOR, diretor))
                .isInstanceOf(ErrosSistema.RecursoNaoEncontradoException.class);

        assertThat(service.detalhar(id, outroAdmin).dadosPessoaisId()).isEqualTo(id);
    }

    // ------------------------------------------------------------ D59

    @Test
    @DisplayName("a aba mostra os perfis com grupo da pessoa, e o diretor salva o acesso individual")
    void diretorSalvaAcessoIndividual() {
        var diretor = login("Diretor", PerfilNome.DIRETOR);
        var carla = login("Carla", PerfilNome.SECRETARIO, PerfilNome.PROFESSOR);

        var secao = service.detalhar(idDe(carla), diretor).acessosIndividuais();
        assertThat(secao.perfis()).containsExactly(PerfilNome.PROFESSOR, PerfilNome.SECRETARIO);
        assertThat(secao.bloqueio()).isNull();
        assertThat(service.detalhar(idDe(carla), diretor).secoes().acessosIndividuais()).isTrue();

        var salvo = service.salvarAcessosIndividuais(idDe(carla), PerfilNome.SECRETARIO,
                new AcessosGrupoUsuarioDto(Set.of("CALENDARIO"), Set.of()), diretor);
        assertThat(salvo.telas()).containsExactly("CALENDARIO");
        assertThat(service.acessosIndividuais(idDe(carla), PerfilNome.SECRETARIO, diretor).telas())
                .containsExactly("CALENDARIO");
        assertThat(permissoesService.doUsuario(carla).perfis().get(PerfilNome.SECRETARIO).telas())
                .contains("CALENDARIO");
    }

    @Test
    @DisplayName("ninguém altera o próprio acesso individual, e o perfil precisa ser da pessoa e não ADMIN")
    void travasDoAcessoIndividual() {
        var diretor = login("Diretor", PerfilNome.DIRETOR, PerfilNome.PROFESSOR);
        var admin = login("Admin", PerfilNome.ADMIN, PerfilNome.PROFESSOR);
        var davi = login("Davi", PerfilNome.PROFESSOR);
        var acessos = new AcessosGrupoUsuarioDto(Set.of("CALENDARIO"), Set.of());

        assertThat(service.detalhar(idDe(diretor), diretor).acessosIndividuais().bloqueio())
                .isEqualTo(AcessoGestaoUsuarios.MOTIVO_PROPRIO);
        assertThatThrownBy(() -> service.salvarAcessosIndividuais(idDe(diretor), PerfilNome.PROFESSOR, acessos,
                diretor)).isInstanceOf(ErrosSistema.AcessoNegadoException.class);

        assertThatThrownBy(() -> service.salvarAcessosIndividuais(idDe(davi), PerfilNome.SECRETARIO, acessos,
                diretor)).isInstanceOf(ErrosSistema.OperacaoInvalidaException.class);
        assertThatThrownBy(() -> service.acessosIndividuais(idDe(admin), PerfilNome.ADMIN, login("Outro", PerfilNome.ADMIN)))
                .isInstanceOf(ErrosSistema.OperacaoInvalidaException.class);

        // O diretor nem enxerga o administrador.
        assertThatThrownBy(() -> service.salvarAcessosIndividuais(idDe(admin), PerfilNome.PROFESSOR, acessos,
                diretor)).isInstanceOf(ErrosSistema.RecursoNaoEncontradoException.class);
    }

    @Test
    @DisplayName("quem não é gestor e não tem o controle não abre a aba")
    void semControle() {
        var secretaria = login("Secretaria", PerfilNome.SECRETARIO);
        var davi = login("Davi", PerfilNome.PROFESSOR);

        assertThatThrownBy(() -> service.acessosIndividuais(idDe(davi), PerfilNome.PROFESSOR, secretaria))
                .isInstanceOf(ErrosSistema.AcessoNegadoException.class);
    }

    // ------------------------------------------------------------ D58

    @Test
    @DisplayName("a tela Escola é só do ADMIN: sai do diretor e o acesso individual não a dá")
    void telaEscolaSoDoAdmin() {
        var admin = login("Admin", PerfilNome.ADMIN);
        var diretor = login("Diretora", PerfilNome.DIRETOR);
        grupoService.salvarAcessosIndividuais(idDe(diretor), PerfilNome.DIRETOR,
                new AcessosGrupoUsuarioDto(Set.of("CALENDARIO"), Set.of()));

        assertThat(permissoesService.doUsuario(admin).perfis().get(PerfilNome.ADMIN).telas()).contains("ESCOLA");
        assertThat(permissoesService.doUsuario(diretor).perfis().get(PerfilNome.DIRETOR).telas())
                .doesNotContain("ESCOLA");

        assertThatThrownBy(() -> grupoService.salvarAcessosIndividuais(idDe(diretor), PerfilNome.DIRETOR,
                new AcessosGrupoUsuarioDto(Set.of("ESCOLA"), Set.of())))
                .isInstanceOf(ErrosSistema.OperacaoInvalidaException.class)
                .hasMessageContaining("ESCOLA");

        assertThat(catalogoService.catalogoIndividual(PerfilNome.DIRETOR).telas())
                .extracting(TelaCatalogoDto::codigo).doesNotContain("ESCOLA").contains("CALENDARIO");
        assertThat(catalogoService.catalogo(PerfilNome.DIRETOR).telas())
                .extracting(TelaCatalogoDto::codigo).doesNotContain("ESCOLA");
    }

    // ------------------------------------------------------------ apoio

    private List<String> nomes(String busca, PerfilNome perfil, DadosAutenticacao quemVe) {
        return service.listar(new FiltroUsuariosDto(busca, perfil, null, null, null, null), PAGINA, quemVe)
                .getContent().stream().map(UsuarioListaDto::nome).toList();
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
