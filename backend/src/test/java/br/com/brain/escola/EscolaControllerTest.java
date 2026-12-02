package br.com.brain.escola;

import br.com.brain.infra.multitenancy.TenantContext;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import br.com.brain.infra.aws.S3Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tela Escola: quem lê e quem altera o nome e a cor (SecurityConfigurations),
 * e o que o login e o resto do sistema recebem.
 */
@SpringBootTest
@Transactional
@DisplayName("EscolaController")
class EscolaControllerTest {

    private static final String SCHEMA = "escola_teste";

    @Autowired
    private WebApplicationContext context;
    @Autowired
    private JdbcTemplate jdbc;

    private MockMvc mvc;

    @MockitoBean
    private S3Service s3Service;

    @BeforeEach
    void configurar() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        jdbc.update("INSERT INTO public.escolas (nome, cnpj, codigo, schema_name, ativa) VALUES (?, ?, ?, ?, true)",
                "Colégio Teste", "00.000.000/0001-00", "escola-teste", SCHEMA);
    }

    @AfterEach
    void limpar() {
        TenantContext.clear();
    }

    /** O filtro de segurança limpa o tenant ao fim de cada requisição; o token o traria. */
    private ResultActions naEscola(RequestBuilder requisicao) throws Exception {
        TenantContext.setTenantId(SCHEMA);
        return mvc.perform(requisicao);
    }

    private static String corpo(String nome, String cor) {
        return """
                {"nome": %s, "cor": %s}
                """.formatted(nome == null ? "null" : "\"" + nome + "\"", cor == null ? "null" : "\"" + cor + "\"");
    }

    @Test
    @DisplayName("toda escola começa no azul Brain, e qualquer perfil logado lê nome e cor")
    void leituraDeTodoLogado() throws Exception {
        naEscola(get("/escola/atual").with(user("professor").roles("PROFESSOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value("escola-teste"))
                .andExpect(jsonPath("$.nome").value("Colégio Teste"))
                .andExpect(jsonPath("$.cor").value("#1E4BC8"));
        naEscola(get("/escola/atual").with(user("aluno").roles("ESTUDANTE"))).andExpect(status().isOk());
        naEscola(get("/escola/atual")).andExpect(status().is4xxClientError());
    }

    @Test
    @DisplayName("só o ADMIN altera (D58); o diretor, os outros perfis e quem não está logado, não")
    void alteracaoDoAdmin() throws Exception {
        naEscola(put("/escola/atual").with(user("admin").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content(corpo("  Colégio Novo  ", "#f5c518")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Colégio Novo"))
                // Guarda a cor escolhida, em maiúsculas; o ajuste de contraste é do frontend.
                .andExpect(jsonPath("$.cor").value("#F5C518"));
        naEscola(put("/escola/atual").with(user("admin").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content(corpo("Colégio Teste", "#7E22CE")))
                .andExpect(status().isOk());

        naEscola(put("/escola/atual").with(user("diretor").roles("DIRETOR"))
                .contentType(MediaType.APPLICATION_JSON).content(corpo("Outro", "#9F1239")))
                .andExpect(status().isForbidden());

        naEscola(put("/escola/atual").with(user("secretaria").roles("SECRETARIO"))
                .contentType(MediaType.APPLICATION_JSON).content(corpo("Outro", "#9F1239")))
                .andExpect(status().isForbidden());
        naEscola(put("/escola/atual").with(user("professor").roles("PROFESSOR"))
                .contentType(MediaType.APPLICATION_JSON).content(corpo("Outro", "#9F1239")))
                .andExpect(status().isForbidden());
        naEscola(put("/escola/atual")
                .contentType(MediaType.APPLICATION_JSON).content(corpo("Outro", "#9F1239")))
                .andExpect(status().is4xxClientError());

        assertThat(jdbc.queryForMap("SELECT nome, cor FROM public.escolas WHERE schema_name = ?", SCHEMA))
                .containsEntry("NOME", "Colégio Teste").containsEntry("COR", "#7E22CE");
    }

    @Test
    @DisplayName("nome em branco, nome longo e cor fora do formato #RRGGBB são recusados")
    void validacao() throws Exception {
        var diretor = user("admin").roles("ADMIN");
        naEscola(put("/escola/atual").with(diretor)
                .contentType(MediaType.APPLICATION_JSON).content(corpo("   ", "#1E4BC8")))
                .andExpect(status().isBadRequest());
        naEscola(put("/escola/atual").with(diretor)
                .contentType(MediaType.APPLICATION_JSON).content(corpo("x".repeat(121), "#1E4BC8")))
                .andExpect(status().isBadRequest());
        naEscola(put("/escola/atual").with(diretor)
                .contentType(MediaType.APPLICATION_JSON).content(corpo("Colégio", null)))
                .andExpect(status().isBadRequest());
        naEscola(put("/escola/atual").with(diretor)
                .contentType(MediaType.APPLICATION_JSON).content(corpo("Colégio", "AMARELO")))
                .andExpect(status().isBadRequest());
        naEscola(put("/escola/atual").with(diretor)
                .contentType(MediaType.APPLICATION_JSON).content(corpo("Colégio", "#12345")))
                .andExpect(status().isBadRequest());

        assertThat(jdbc.queryForObject("SELECT nome FROM public.escolas WHERE schema_name = ?", String.class, SCHEMA))
                .isEqualTo("Colégio Teste");
    }

    @Test
    @DisplayName("o seletor do login recebe a cor de cada escola, e uma cor fora do formato vira o azul")
    void loginRecebeACor() throws Exception {
        jdbc.update("UPDATE public.escolas SET cor = '#0f766e' WHERE schema_name = ?", SCHEMA);
        jdbc.update("INSERT INTO public.escolas (nome, cnpj, codigo, schema_name, ativa, cor) VALUES (?, ?, ?, ?, true, ?)",
                "Escola Antiga", "11.111.111/0001-11", "escola-antiga", "escola_antiga", "azul");

        mvc.perform(get("/login/escolas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.codigo == 'escola-teste')].cor").value("#0F766E"))
                .andExpect(jsonPath("$[?(@.codigo == 'escola-antiga')].cor").value("#1E4BC8"));
    }

    // ------------------------------------------------------------ logomarca (D58)

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};

    private static MockMultipartFile arquivo(String nome, String tipo, byte[] conteudo) {
        return new MockMultipartFile("arquivo", nome, tipo, conteudo);
    }

    private static org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder enviarLogo(
            MockMultipartFile arquivo) {
        var requisicao = multipart("/escola/atual/logo").file(arquivo);
        requisicao.with(r -> {
            r.setMethod("PUT");
            return r;
        });
        return requisicao;
    }

    @Test
    @DisplayName("o ADMIN envia a logomarca: vai para o S3 e todo logado recebe o link; trocar apaga a antiga")
    void enviaLogo() throws Exception {
        when(s3Service.upload(anyString(), any(byte[].class), anyString())).thenAnswer(inv -> inv.getArgument(0));
        when(s3Service.generatePresignedDownloadUrl(anyString(), any())).thenReturn("https://s3.test/logo.png");

        naEscola(get("/escola/atual").with(user("professor").roles("PROFESSOR")))
                .andExpect(jsonPath("$.logoUrl").doesNotExist());

        naEscola(enviarLogo(arquivo("logo.png", "image/png", PNG)).with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.logoUrl").value("https://s3.test/logo.png"));
        var primeira = jdbc.queryForObject("SELECT logo_chave FROM public.escolas WHERE schema_name = ?",
                String.class, SCHEMA);
        assertThat(primeira).startsWith("escolas/" + SCHEMA + "/logo/").endsWith(".png");
        verify(s3Service).upload(eq(primeira), any(byte[].class), eq("image/png"));

        naEscola(get("/escola/atual").with(user("aluno").roles("ESTUDANTE")))
                .andExpect(jsonPath("$.logoUrl").value("https://s3.test/logo.png"));

        // O nome do arquivo e o tipo que o navegador diz não contam: vale o conteúdo.
        byte[] jpeg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0, 0};
        naEscola(enviarLogo(arquivo("logo.png", "image/png", jpeg)).with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
        verify(s3Service).upload(startsWith("escolas/" + SCHEMA + "/logo/"), any(byte[].class), eq("image/jpeg"));
        verify(s3Service).delete(primeira);

        naEscola(delete("/escola/atual/logo").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.logoUrl").doesNotExist());
        assertThat(jdbc.queryForObject("SELECT logo_chave FROM public.escolas WHERE schema_name = ?",
                String.class, SCHEMA)).isNull();
    }

    @Test
    @DisplayName("só o ADMIN troca a logomarca, e só imagem PNG, JPG ou WebP de até 2 MB")
    void logoRecusada() throws Exception {
        naEscola(enviarLogo(arquivo("logo.png", "image/png", PNG)).with(user("diretor").roles("DIRETOR")))
                .andExpect(status().isForbidden());
        naEscola(delete("/escola/atual/logo").with(user("diretor").roles("DIRETOR")))
                .andExpect(status().isForbidden());
        naEscola(enviarLogo(arquivo("logo.png", "image/png", PNG)).with(user("secretaria").roles("SECRETARIO")))
                .andExpect(status().isForbidden());

        var svg = "<svg xmlns='http://www.w3.org/2000/svg'><script>alert(1)</script></svg>".getBytes();
        naEscola(enviarLogo(arquivo("logo.svg", "image/svg+xml", svg)).with(user("admin").roles("ADMIN")))
                .andExpect(status().is4xxClientError());
        var grande = new byte[(int) (2 * 1024 * 1024) + 1];
        System.arraycopy(PNG, 0, grande, 0, PNG.length);
        naEscola(enviarLogo(arquivo("logo.png", "image/png", grande)).with(user("admin").roles("ADMIN")))
                .andExpect(status().is4xxClientError());

        verify(s3Service, never()).upload(anyString(), any(byte[].class), anyString());
    }
}
