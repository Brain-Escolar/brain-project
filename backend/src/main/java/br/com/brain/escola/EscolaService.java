package br.com.brain.escola;
import br.com.brain.usuario.UsuarioService;
import lombok.RequiredArgsConstructor;
import br.com.brain.autenticacao.DadosAutenticacaoRepository;
import br.com.brain.dadosPessoais.DadosPessoais;
import br.com.brain.endereco.Endereco;
import br.com.brain.escola.dto.AtualizacaoEscolaDto;
import br.com.brain.escola.dto.CadastroEscolaDto;
import br.com.brain.escola.dto.CadastroPrimeiroAdminDto;
import br.com.brain.escola.dto.DetalhamentoEscolaDto;
import br.com.brain.escola.dto.EscolaAtualDto;
import br.com.brain.escola.dto.EscolaLoginDto;
import br.com.brain.enums.PerfilNome;
import br.com.brain.exception.ErrosSistema;
import br.com.brain.infra.aws.S3Service;
import br.com.brain.infra.multitenancy.TenantContext;
import br.com.brain.infra.multitenancy.TenantFlywayMigrationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class EscolaService {

    /** O link da logomarca vale o dia de trabalho; a tela busca a escola de novo a cada carga. */
    private static final Duration VALIDADE_LINK_LOGO = Duration.ofHours(12);

    private final S3Service s3Service;

    private final JdbcTemplate jdbcTemplate;

    private final TenantFlywayMigrationService flywayMigrationService;

    private final UsuarioService usuarioService;

    private final DadosAutenticacaoRepository dadosAutenticacaoRepository;

    public DetalhamentoEscolaDto cadastrar(CadastroEscolaDto dto) {
        String schema = gerarNomeSchema(dto.codigo());

        criarSchema(schema);
        flywayMigrationService.migrarTenant(schema);

        LocalDateTime agora = LocalDateTime.now();
        Long id = jdbcTemplate.queryForObject(
                "INSERT INTO public.escolas (nome, cnpj, codigo, schema_name, ativa, criada_em) " +
                        "VALUES (?, ?, ?, ?, true, ?) RETURNING id",
                Long.class,
                dto.nome(), dto.cnpj(), dto.codigo(), schema, agora);

        return new DetalhamentoEscolaDto(id, dto.nome(), dto.cnpj(), dto.codigo(), true, agora);
    }

    public String buscarSchemaPorCodigo(String codigo) {
        try {
            return jdbcTemplate.queryForObject(
                    "SELECT schema_name FROM public.escolas WHERE codigo = ? AND ativa = true",
                    String.class,
                    codigo);
        } catch (EmptyResultDataAccessException e) {
            throw ErrosSistema.RecursoNaoEncontradoException.para("Escola", codigo);
        }
    }

    /** Escola dona do schema (tenant) informado — usada no cabeçalho dos documentos emitidos. */
    public Optional<DetalhamentoEscolaDto> buscarPorSchema(String schema) {
        return jdbcTemplate.queryForList(
                        "SELECT id, nome, cnpj, codigo, ativa, criada_em FROM public.escolas WHERE schema_name = ?",
                        schema)
                .stream()
                .findFirst()
                .map(this::mapToDto);
    }

    public void cadastrarPrimeiroAdmin(String codigoEscola, CadastroPrimeiroAdminDto dto) {
        var schema = buscarSchemaPorCodigo(codigoEscola);
        TenantContext.setTenantId(schema);

        if (dadosAutenticacaoRepository.count() > 0) {
            throw ErrosSistema.OperacaoInvalidaException
                    .com("Esta escola já possui usuários cadastrados. Use o fluxo normal de criação de usuários.");
        }

        var endereco = new Endereco(dto.logradouro(), dto.bairro(), dto.cep(),
                dto.complemento(), dto.numero(), dto.uf(), dto.cidade());

        var dadosPessoais = new DadosPessoais();
        dadosPessoais.setNome(dto.nome());
        dadosPessoais.setNomeSocial(dto.nome());
        dadosPessoais.setEmail(dto.email());
        dadosPessoais.setCpf(dto.cpf());
        dadosPessoais.setDataDeNascimento(dto.dataDeNascimento());
        dadosPessoais.setEndereco(endereco);

        usuarioService.cadastrarUsuario(dadosPessoais, PerfilNome.ADMIN, dto.senha());
    }

    public List<DetalhamentoEscolaDto> listar() {
        return jdbcTemplate.queryForList("SELECT id, nome, cnpj, codigo, ativa, criada_em FROM public.escolas")
                .stream()
                .map(this::mapToDto)
                .toList();
    }

    /** TEMPORARIO: alimenta o seletor de escola do login. Remover junto com ele. */
    public List<EscolaLoginDto> listarAtivasParaLogin() {
        return jdbcTemplate.query(
                "SELECT codigo, nome, cor FROM public.escolas WHERE ativa = true ORDER BY nome",
                (rs, rowNum) -> new EscolaLoginDto(rs.getString("codigo"), rs.getString("nome"),
                        CorEscola.deBanco(rs.getString("cor"))));
    }

    /** A escola de quem está logado, pelo schema do token. */
    public EscolaAtualDto buscarAtual() {
        var schema = TenantContext.getTenantId();
        return jdbcTemplate.query(
                        "SELECT codigo, nome, cor, logo_chave FROM public.escolas WHERE schema_name = ?",
                        (rs, rowNum) -> new EscolaAtualDto(rs.getString("codigo"), rs.getString("nome"),
                                CorEscola.deBanco(rs.getString("cor")), linkDaLogo(rs.getString("logo_chave"))),
                        schema)
                .stream()
                .findFirst()
                .orElseThrow(() -> ErrosSistema.RecursoNaoEncontradoException.para("Escola", schema));
    }

    /**
     * Tela Escola: troca a logomarca (D58). Ela aparece no topo do sistema no
     * lugar do logo Brain. O arquivo antigo é apagado do S3 depois que a troca
     * foi gravada.
     */
    public EscolaAtualDto atualizarLogo(MultipartFile arquivo) {
        var schema = TenantContext.getTenantId();
        var logo = LogoEscola.ler(arquivo);
        var anterior = chaveDaLogo(schema);
        var chave = s3Service.upload(LogoEscola.chave(schema, logo.extensao()), logo.conteudo(), logo.contentType());
        jdbcTemplate.update("UPDATE public.escolas SET logo_chave = ? WHERE schema_name = ?", chave, schema);
        apagarDoS3(anterior);
        return buscarAtual();
    }

    /** Tela Escola: tira a logomarca. O topo passa a mostrar só o nome da escola. */
    public EscolaAtualDto removerLogo() {
        var schema = TenantContext.getTenantId();
        var anterior = chaveDaLogo(schema);
        jdbcTemplate.update("UPDATE public.escolas SET logo_chave = NULL WHERE schema_name = ?", schema);
        apagarDoS3(anterior);
        return buscarAtual();
    }

    private String chaveDaLogo(String schema) {
        return jdbcTemplate.query("SELECT logo_chave FROM public.escolas WHERE schema_name = ?",
                        (rs, rowNum) -> Optional.ofNullable(rs.getString("logo_chave")), schema)
                .stream()
                .findFirst()
                .orElseThrow(() -> ErrosSistema.RecursoNaoEncontradoException.para("Escola", schema))
                .orElse(null);
    }

    private String linkDaLogo(String chave) {
        if (chave == null || chave.isBlank()) {
            return null;
        }
        return s3Service.generatePresignedDownloadUrl(chave, VALIDADE_LINK_LOGO);
    }

    /** O arquivo antigo que sobrar no S3 não aparece em lugar nenhum: a falha só vai para o log. */
    private void apagarDoS3(String chave) {
        if (chave == null || chave.isBlank()) {
            return;
        }
        try {
            s3Service.delete(chave);
        } catch (RuntimeException e) {
            log.warn("Não foi possível apagar a logomarca antiga {} do S3", chave, e);
        }
    }

    /**
     * Tela Escola: nome e cor da escola de quem está logado. Vale para todos os
     * usuários dela, e o nome também sai no login e nos documentos.
     */
    public EscolaAtualDto atualizarAtual(AtualizacaoEscolaDto dto) {
        var schema = TenantContext.getTenantId();
        var alteradas = jdbcTemplate.update(
                "UPDATE public.escolas SET nome = ?, cor = ? WHERE schema_name = ?",
                dto.nome().trim(), CorEscola.normalizar(dto.cor()), schema);
        if (alteradas == 0) {
            throw ErrosSistema.RecursoNaoEncontradoException.para("Escola", schema);
        }
        return buscarAtual();
    }

    private DetalhamentoEscolaDto mapToDto(Map<String, Object> row) {
        return new DetalhamentoEscolaDto(
                ((Number) row.get("id")).longValue(),
                (String) row.get("nome"),
                (String) row.get("cnpj"),
                (String) row.get("codigo"),
                (Boolean) row.get("ativa"),
                row.get("criada_em") != null
                        ? ((java.sql.Timestamp) row.get("criada_em")).toLocalDateTime()
                        : null);
    }

    private void criarSchema(String schema) {
        jdbcTemplate.execute("CREATE SCHEMA IF NOT EXISTS \"" + schema + "\"");
    }

    private String gerarNomeSchema(String codigo) {
        return codigo.toLowerCase().replaceAll("[^a-z0-9]", "_");
    }
}
