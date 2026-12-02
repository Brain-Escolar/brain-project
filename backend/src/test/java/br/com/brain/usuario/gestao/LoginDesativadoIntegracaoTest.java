package br.com.brain.usuario.gestao;

import br.com.brain.autenticacao.DadosAutenticacao;
import br.com.brain.autenticacao.DadosAutenticacaoRepository;
import br.com.brain.autenticacao.TokenService;
import br.com.brain.dadosPessoais.DadosPessoais;
import br.com.brain.dadosPessoais.DadosPessoaisRepository;
import br.com.brain.enums.PerfilNome;
import br.com.brain.perfil.PerfilRepository;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * A desativação vale na hora (D54): o token que a pessoa já tinha deixa de
 * servir, e o refresh não renova a sessão. Usa tokens de verdade, que passam
 * pelo SecurityFilter.
 */
@SpringBootTest
@Transactional
@DisplayName("Login desativado perde a sessão (com banco)")
class LoginDesativadoIntegracaoTest {

    private static final String ESCOLA = "escola_teste";

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private GestaoUsuariosService service;
    @Autowired
    private TokenService tokenService;
    @Autowired
    private DadosPessoaisRepository dadosPessoaisRepository;
    @Autowired
    private DadosAutenticacaoRepository loginRepository;
    @Autowired
    private PerfilRepository perfilRepository;

    private MockMvc mvc;

    @BeforeEach
    void configurar() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    @DisplayName("o token de quem foi desativado responde 401 LOGIN_DESATIVADO, e volta a valer ao reativar")
    void tokenDeixaDeValer() throws Exception {
        var diretor = login(PerfilNome.DIRETOR);
        var professor = login(PerfilNome.PROFESSOR);
        var token = "Bearer " + tokenService.gerarAutenticationToken(professor, ESCOLA);

        mvc.perform(get("/permissoes/me").header("Authorization", token)).andExpect(status().isOk());

        service.desativar(professor.getDadosPessoais().getId(), diretor);
        loginRepository.flush();

        mvc.perform(get("/permissoes/me").header("Authorization", token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("LOGIN_DESATIVADO"));

        service.reativar(professor.getDadosPessoais().getId(), diretor);
        loginRepository.flush();

        mvc.perform(get("/permissoes/me").header("Authorization", token)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("o refresh não renova a sessão de um login desativado")
    void refreshRecusado() throws Exception {
        var diretor = login(PerfilNome.DIRETOR);
        var professor = login(PerfilNome.PROFESSOR);
        var corpo = "{\"refreshToken\":\"" + tokenService.gerarRefreshToken(professor, ESCOLA) + "\"}";

        mvc.perform(post("/login/atualizar-token").contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isOk());

        service.desativar(professor.getDadosPessoais().getId(), diretor);
        loginRepository.flush();

        mvc.perform(post("/login/atualizar-token").contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("LOGIN_DESATIVADO"));
    }

    private DadosAutenticacao login(PerfilNome perfil) {
        var sufixo = UUID.randomUUID().toString().substring(0, 8);
        var dados = new DadosPessoais();
        dados.setNome("Pessoa " + sufixo);
        dados.setEmail("pessoa-" + sufixo + "@pessoal.test");
        dados.getPerfis().add(perfilRepository.findByNome(perfil));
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
