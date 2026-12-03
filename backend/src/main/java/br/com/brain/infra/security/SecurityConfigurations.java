package br.com.brain.infra.security;

import br.com.brain.permissao.PerfilOuTela;

import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.access.hierarchicalroles.RoleHierarchyImpl;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfigurations {

    private final SecurityFilter securityFilter;
    private final PerfilOuTela perfilOuTela;

    // As regras por perfil daqui sao espelhadas em permissao.AcessoDiretoDoPerfil,
    // que a tela de Usuarios mostra. Mudou uma regra por perfil, mude la tambem.
    //
    // As areas da secretaria abaixo aceitam estes perfis OU quem tem uma das
    // telas que as usam liberada por grupo ou acesso individual
    // (docs/permissoes.md, D26). So libera: ninguem que entra hoje deixa de entrar.
    private static final List<String> GESTAO_DA_SECRETARIA = List.of("SECRETARIO", "COORDENADOR", "DIRETOR", "ADMIN");
    // As areas de dinheiro aceitam tambem o FINANCEIRO. Documentos ficam de fora
    // de proposito: dado pessoal de menor, e cobranca nao e motivo para ler.
    private static final List<String> GESTAO_E_FINANCEIRO = List.of("SECRETARIO", "COORDENADOR", "DIRETOR", "ADMIN",
            "FINANCEIRO");

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http.cors(Customizer.withDefaults()).csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(
                        req -> {
                            // Swagger
                            req.requestMatchers("/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**")
                                    .permitAll();

                            // Paginas de login
                            req.requestMatchers("/login/**", "/atualizar-token", "/usuario/**").permitAll();

                            // Portal do Responsavel - acima do permitAll para ja valer hoje.
                            req.requestMatchers("/portal-responsavel/**").hasRole("RESPONSAVEL");

                            // CRM de matriculas - acima do permitAll para ja valer hoje.
                            req.requestMatchers("/crm/**").access(perfilOuTela.regra(List.of("SECRETARIO"), "SECRETARIA_CRM"));

                            // Configuracao de bolsa - ANTES de /bolsas/** DE PROPOSITO.
                            //
                            // A ordem aqui e a propria regra: o Spring Security
                            // casa o PRIMEIRO matcher que bate. Se /bolsas/**
                            // viesse antes, ele casaria /bolsas/configuracao
                            // tambem e uma secretaria poderia reescrever a matriz
                            // de descontos -- as linhas abaixo nunca seriam
                            // consultadas. Nao reordenar.
                            //
                            // Escrever configuracao decide quanto a escola deixa
                            // de arrecadar no ano: e decisao de direcao. Ler e mais
                            // largo, porque a tela de matricula precisa explicar
                            // qual regra segurou a bolsa.
                            req.requestMatchers(HttpMethod.GET, "/bolsas/configuracao/**")
                                    .hasAnyRole("SECRETARIO", "COORDENADOR", "DIRETOR", "ADMIN",
                                            "FINANCEIRO");
                            req.requestMatchers("/bolsas/configuracao/**")
                                    .hasAnyRole("DIRETOR", "ADMIN");

                            // Contratos e efetivacao de matricula - acima do permitAll.
                            // Efetivar gera cobranca: e operacao de secretaria,
                            // nao de quem so consulta.
                            // Quem chama: a efetivacao no CRM e o carne no financeiro.
                            req.requestMatchers("/contratos/**")
                                    .access(perfilOuTela.regra(GESTAO_E_FINANCEIRO,
                                            "SECRETARIA_CRM", "SECRETARIA_FINANCEIRO"));

                            // Baixa, estorno, caixa e inadimplencia - acima do
                            // permitAll. NAO confundir com /portal-responsavel:
                            // la e a familia vendo a propria conta, aqui e a
                            // escola mexendo no caixa. Prefixos separados de
                            // proposito, para um erro de matcher nao abrir o
                            // financeiro da escola para quem paga.
                            //
                            // Estorno fica de fora de SECRETARIO de proposito: ele
                            // tira dinheiro de um caixa que pode ja estar fechado, e
                            // quem fecha caixa e quem responde por ele. A regra
                            // prometida no comentario anterior era "rever quando
                            // FINANCEIRO existir" -- e esta e a revisao.
                            //
                            // Fora do perfil, so entra quem ganhou o controle, nao
                            // a tela: abrir o financeiro nao da direito a estornar.
                            req.requestMatchers(HttpMethod.POST, "/financeiro/pagamentos/*/estorno")
                                    .access(perfilOuTela.regraDeControle(List.of("FINANCEIRO", "DIRETOR", "ADMIN"),
                                            "PAGAMENTO.ESTORNAR"));
                            req.requestMatchers("/financeiro/**")
                                    .access(perfilOuTela.regra(GESTAO_E_FINANCEIRO, "SECRETARIA_FINANCEIRO"));

                            // Bolsas - acima do permitAll para ja valer hoje.
                            // Quem chama: o bloco de bolsa do CRM e a fila de aprovacao.
                            req.requestMatchers("/bolsas/**")
                                    .access(perfilOuTela.regra(GESTAO_E_FINANCEIRO,
                                            "SECRETARIA_CRM", "SECRETARIA_APROVACAO_BOLSA"));

                            // Simulacoes financeiras - acima do permitAll para ja valer hoje.
                            // Escrita e da secretaria; a leitura inclui o
                            // responsavel, que precisa ver a propria proposta.
                            // Que seja a DELE e regra do servico, nao daqui:
                            // perfil diz quem entra, nao o que e de quem.
                            req.requestMatchers(HttpMethod.GET, "/simulacoes/**")
                                    .access(perfilOuTela.regra(
                                            List.of("SECRETARIO", "COORDENADOR", "DIRETOR", "ADMIN",
                                                    "RESPONSAVEL", "FINANCEIRO"),
                                            "SECRETARIA_CRM"));
                            req.requestMatchers("/simulacoes/**")
                                    .access(perfilOuTela.regra(GESTAO_E_FINANCEIRO, "SECRETARIA_CRM"));

                            // Catalogo e tabela de precos - acima do permitAll.
                            //
                            // A aprovacao de preco e a linha que mais importa aqui:
                            // preco aprovado e o que a proposta usa, entao quem
                            // aprova decide a receita do ano. Cadastrar pode ser de
                            // quem opera o catalogo; aprovar, nao.
                            req.requestMatchers("/produto/precos/*/aprovacao",
                                            "/produto/precos/*/rejeicao")
                                    .access(perfilOuTela.regra(List.of("FINANCEIRO", "DIRETOR", "ADMIN"),
                                            "SECRETARIA_APROVACAO_PRECO"));

                            // ANTES do GET largo abaixo, de proposito: os produtos
                            // comprados por UM aluno aparecem na ficha dele, que
                            // professor e orientador abrem. Trancar isso no mesmo
                            // matcher do catalogo tiraria a secao de produtos da
                            // ficha sem ninguem entender por que.
                            req.requestMatchers(HttpMethod.GET, "/produto/alunos/**")
                                    .access(perfilOuTela.regra(
                                            List.of("SECRETARIO", "COORDENADOR", "DIRETOR", "ADMIN",
                                                    "PROFESSOR", "ORIENTADOR", "FINANCEIRO"),
                                            "ALUNO_DETALHE"));

                            // A fila de aprovacao le GET /produto/precos/pendentes.
                            req.requestMatchers(HttpMethod.GET, "/produto/**")
                                    .access(perfilOuTela.regra(GESTAO_E_FINANCEIRO,
                                            "SECRETARIA_CATALOGO", "SECRETARIA_APROVACAO_PRECO"));
                            req.requestMatchers("/produto/**")
                                    .access(perfilOuTela.regra(
                                            List.of("SECRETARIO", "DIRETOR", "ADMIN", "FINANCEIRO"),
                                            "SECRETARIA_CATALOGO"));

                            // Documentos de matricula - acima do permitAll para ja valer hoje.
                            // Dado pessoal de menor: professor fica de fora. A
                            // familia envia pelo /portal-responsavel.
                            // Telas que chamam: validacao (documentos), matriculas e CRM
                            // (dialogo de documentacao do aluno).
                            req.requestMatchers("/documentos/**")
                                    .access(perfilOuTela.regra(GESTAO_DA_SECRETARIA, "SECRETARIA_DOCUMENTOS",
                                            "SECRETARIA_MATRICULAS", "SECRETARIA_CRM"));

                            // Documentos escolares (boletim/historico) emitidos pela escola.
                            req.requestMatchers("/documentos-escolares/**")
                                    .access(perfilOuTela.regra(GESTAO_DA_SECRETARIA, "SECRETARIA_DOCUMENTOS"));

                            // Grupos de acesso - acima do permitAll para ja valer hoje.
                            // Diretor e Admin montam os grupos. Os acessos configurados
                            // valem no frontend e nas regras "perfil ou tela" acima; o
                            // bloqueio no resto do backend e a fase F3 (docs/permissoes.md).
                            req.requestMatchers("/grupos-usuarios", "/grupos-usuarios/**", "/permissoes/catalogo")
                                    .hasAnyRole("DIRETOR", "ADMIN");
                            // Permissões de quem está logado: qualquer perfil, mas com login.
                            req.requestMatchers("/permissoes/me").authenticated();

                            // Tela de Usuarios: quem tem a tela por grupo, ou ADMIN e
                            // DIRETOR pelo perfil (D44). Cada acao confere o controle
                            // dela no GestaoUsuariosService.
                            req.requestMatchers("/usuarios", "/usuarios/**")
                                    .access(perfilOuTela.regra(List.of("DIRETOR", "ADMIN"), "USUARIOS"));

                            // Cadastro de secretarios - acima do permitAll para ja valer hoje.
                            // Criar secretario gera login com acesso a dados de
                            // alunos: e decisao de direcao.
                            req.requestMatchers("/secretario/**")
                                    .hasAnyRole("DIRETOR", "ADMIN");

                            // Busca de pessoa por CPF/e-mail - acima do permitAll.
                            // Devolve dado pessoal completo: so quem cadastra.
                            req.requestMatchers("/dados-pessoais/**")
                                    .access(perfilOuTela.regra(GESTAO_DA_SECRETARIA, "ALUNO_CADASTRO",
                                            "PROFESSOR_CADASTRO", "SECRETARIO_CADASTRO"));

                            // Telas da Direcao - acima do permitAll para ja valer hoje.
                            // Desempenho e comportamento da escola inteira.
                            req.requestMatchers("/diretor/**")
                                    .hasAnyRole("DIRETOR", "ADMIN");

                            // Anos letivos - acima do permitAll. Todo mundo logado
                            // le (o seletor de ano esta em todas as telas);
                            // abrir, encerrar e mexer no calendario e da Direcao.
                            req.requestMatchers(HttpMethod.GET, "/anos-letivos/**").authenticated();
                            req.requestMatchers("/anos-letivos/**")
                                    .hasAnyRole("DIRETOR", "ADMIN");

                            // Planilha de implantacao - acima do permitAll. Cria
                            // turmas, grade e logins de professor de uma vez: e
                            // decisao de direcao, como o calendario acima.
                            req.requestMatchers("/implantacao/**")
                                    .hasAnyRole("DIRETOR", "ADMIN");

                            // Escola de quem esta logado - acima do permitAll. Todo
                            // mundo logado le (o nome, a cor e a logomarca valem
                            // para o sistema inteiro); alterar e da tela Escola,
                            // que e so do ADMIN (D58): nenhum grupo nem acesso
                            // individual a da a outro perfil.
                            req.requestMatchers(HttpMethod.GET, "/escola/atual").authenticated();
                            req.requestMatchers("/escola/atual", "/escola/atual/**").hasRole("ADMIN");

                            // Remover depois
                            req.requestMatchers("/**").permitAll();

                            // Orientacao
                            req.requestMatchers("/orientacao/**").hasRole("ORIENTADOR");

                            // Comunicado
                            req.requestMatchers(HttpMethod.GET, "/comunicado/**")
                                    .hasAnyRole("ESTUDANTE", "RESPONSAVEL", "PROFESSOR", "SECRETARIO", "ORIENTADOR",
                                            "ADMIN");
                            req.requestMatchers(HttpMethod.POST, "/comunicado/**")
                                    .hasAnyRole("SECRETARIO", "ORIENTADOR");
                            req.requestMatchers(HttpMethod.PUT, "/comunicado/**")
                                    .hasAnyRole("SECRETARIO", "ORIENTADOR");
                            req.requestMatchers(HttpMethod.DELETE, "/comunicado/**")
                                    .hasAnyRole("SECRETARIO", "ORIENTADOR");

                            // Holerite / Informe de rendimentos (contracheque e declarações)
                            req.requestMatchers(HttpMethod.POST, "/holerite/**")
                                    .hasAnyRole("RECURSOS_HUMANOS", "ADMIN");
                            req.requestMatchers(HttpMethod.GET, "/holerite/**").hasRole("PROFESSOR");
                            req.requestMatchers(HttpMethod.POST, "/informe-rendimento/**")
                                    .hasAnyRole("RECURSOS_HUMANOS", "ADMIN");
                            req.requestMatchers(HttpMethod.GET, "/informe-rendimento/**").hasRole("PROFESSOR");

                            // Material complementar
                            req.requestMatchers(HttpMethod.POST, "/material-complementar/**").hasRole("PROFESSOR");
                            req.requestMatchers(HttpMethod.GET, "/material-complementar/**").hasRole("PROFESSOR");
                            req.requestMatchers(HttpMethod.DELETE, "/material-complementar/**").hasRole("PROFESSOR");

                            // Aluno
                            req.requestMatchers(HttpMethod.POST, "/aluno/**").hasRole("SECRETARIO");
                            req.requestMatchers(HttpMethod.GET, "/aluno/**")
                                    .hasAnyRole("SECRETARIO", "PROFESSOR", "ESTUDANTE", "ORIENTADOR");
                            req.requestMatchers(HttpMethod.PUT, "/aluno/**")
                                    .hasAnyRole("SECRETARIO", "ESTUDANTE");
                            req.requestMatchers(HttpMethod.DELETE, "/aluno/**").hasRole("SECRETARIO");
                            // Anotacao
                            // Aula
                            // Autenticacao
                            // Disciplina
                            // GradeHoraria
                            // GrupoDisciplina
                            // Horario
                            // Notas
                            // Professor
                            // Responsavel
                            // Serie
                            // Turma
                            // Unidade

                            // Usuario
                            // req.requestMatchers(HttpMethod.POST, "usuario/**").hasRole("SECRETARIO");
                            // req.requestMatchers(HttpMethod.GET,
                            // "usuario/**").hasAnyRole("SECRETARIO",
                            // "PROFESSOR", "ESTUDANTE");
                            // req.requestMatchers(HttpMethod.PUT,
                            // "usuario/**").hasAnyRole("SECRETARIO",
                            // "ESTUDANTE");
                            // req.requestMatchers(HttpMethod.DELETE,
                            // "usuario/**").hasRole("SECRETARIO");

                            req.anyRequest().authenticated();
                        })
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(securityFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(Arrays.asList("*"));
        configuration.setAllowedMethods(Arrays.asList("*"));
        configuration.setAllowedHeaders(Arrays.asList("*"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration)
            throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public RoleHierarchy roleHierarchy() {
        String hierarquia = "ROLE_ADMIN > ROLE_DIRETOR\n"
                + "ROLE_DIRETOR > ROLE_SECRETARIO\n"
                + "ROLE_SECRETARIO > ROLE_COORDENADOR\n"
                + "ROLE_DIRETOR > ROLE_ORIENTADOR\n"
                + "ROLE_ADMIN > ROLE_PROFESSOR\n"
                + "ROLE_ADMIN > ROLE_ESTUDANTE\n"
                + "ROLE_ADMIN > ROLE_RECURSOS_HUMANOS\n";
        return RoleHierarchyImpl.fromHierarchy(hierarquia);
    }
}
