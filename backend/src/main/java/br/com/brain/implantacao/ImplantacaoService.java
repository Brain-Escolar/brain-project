package br.com.brain.implantacao;

import static br.com.brain.implantacao.PlanilhaImplantacao.ANO_LETIVO;
import static br.com.brain.implantacao.PlanilhaImplantacao.DISCIPLINAS;
import static br.com.brain.implantacao.PlanilhaImplantacao.GRADE;
import static br.com.brain.implantacao.PlanilhaImplantacao.GRUPOS;
import static br.com.brain.implantacao.PlanilhaImplantacao.HORARIOS;
import static br.com.brain.implantacao.PlanilhaImplantacao.PERIODOS;
import static br.com.brain.implantacao.PlanilhaImplantacao.PROFESSORES;
import static br.com.brain.implantacao.PlanilhaImplantacao.SEGMENTOS;
import static br.com.brain.implantacao.PlanilhaImplantacao.SERIES;
import static br.com.brain.implantacao.PlanilhaImplantacao.TURMAS;
import static br.com.brain.implantacao.PlanilhaImplantacao.UNIDADES;

import br.com.brain.aula.Aula;
import br.com.brain.aula.AulaRepository;
import br.com.brain.configuracaoAcademica.AnoLetivoRepository;
import br.com.brain.configuracaoAcademica.AnoLetivoService;
import br.com.brain.configuracaoAcademica.ConfiguracaoEscola;
import br.com.brain.configuracaoAcademica.ConfiguracaoEscolaRepository;
import br.com.brain.configuracaoAcademica.EscalaAvaliacao;
import br.com.brain.configuracaoAcademica.PeriodoLetivoRepository;
import br.com.brain.configuracaoAcademica.dto.PeriodosLetivosRequest;
import br.com.brain.dadosPessoais.DadosPessoais;
import br.com.brain.dadosPessoais.DadosPessoaisService;
import br.com.brain.disciplina.Disciplina;
import br.com.brain.disciplina.DisciplinaRepository;
import br.com.brain.enums.PerfilNome;
import br.com.brain.enums.TipoEscala;
import br.com.brain.exception.ErrosSistema;
import br.com.brain.grupo.GrupoDisciplina;
import br.com.brain.grupo.GrupoDisciplinaRepository;
import br.com.brain.enums.TipoHorario;
import br.com.brain.horario.Horario;
import br.com.brain.horario.HorarioRepository;
import br.com.brain.implantacao.DadosImplantacao.ProfessorLinha;
import br.com.brain.implantacao.PlanilhaImplantacao.Aba;
import br.com.brain.implantacao.dto.ResultadoImplantacaoDto;
import br.com.brain.implantacao.dto.ResultadoImplantacaoDto.Erro;
import br.com.brain.professor.Professor;
import br.com.brain.professor.ProfessorRepository;
import br.com.brain.segmento.Segmento;
import br.com.brain.segmento.SegmentoRepository;
import br.com.brain.serie.Serie;
import br.com.brain.serie.SerieRepository;
import br.com.brain.turma.Turma;
import br.com.brain.turma.TurmaRepository;
import br.com.brain.unidade.Unidade;
import br.com.brain.unidade.UnidadeRepository;
import br.com.brain.usuario.UsuarioService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

/**
 * Implantação da escola por planilha: gera o template, valida o preenchido e
 * importa tudo de uma vez.
 *
 * A importação é tudo ou nada: valida de novo dentro da transação (o banco pode
 * ter mudado desde a validação da tela) e só grava sem nenhum erro; se algo
 * falhar no meio, nada fica gravado. Nunca apaga: o que já existe é achado pela
 * chave natural (nome; série + disciplina; turma + dia + horário; CPF) e
 * atualizado com o que está na planilha. A única substituição é o calendário de
 * períodos, quando a aba vem preenchida — é a mesma regra da tela de ano letivo.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ImplantacaoService {

    private final AnoLetivoService anoLetivoService;
    private final AnoLetivoRepository anoLetivoRepository;
    private final PeriodoLetivoRepository periodoLetivoRepository;
    private final ConfiguracaoEscolaRepository configuracaoEscolaRepository;
    private final UnidadeRepository unidadeRepository;
    private final SegmentoRepository segmentoRepository;
    private final SerieRepository serieRepository;
    private final GrupoDisciplinaRepository grupoRepository;
    private final DisciplinaRepository disciplinaRepository;
    private final HorarioRepository horarioRepository;
    private final TurmaRepository turmaRepository;
    private final ProfessorRepository professorRepository;
    private final AulaRepository aulaRepository;
    private final DadosPessoaisService dadosPessoaisService;
    private final UsuarioService usuarioService;
    private final PlatformTransactionManager transactionManager;

    @PersistenceContext
    private EntityManager em;

    // ----------------------------------------------------------------- template

    /** Template do ano que a tela está olhando, já com o que a escola tem cadastrado. */
    public byte[] gerarTemplate() {
        int ano = anoLetivoService.anoEmContexto();
        return somenteLeitura().execute(status -> GeradorTemplateImplantacao.gerar(carregar(ano)));
    }

    // ----------------------------------------------------------------- validar

    public ResultadoImplantacaoDto validar(MultipartFile arquivo) {
        var leitura = ler(arquivo);
        if (leitura.dados() == null) {
            return resultado(leitura.erros(), null, List.of(), false);
        }
        return somenteLeitura().execute(status -> {
            // Validar nunca grava. E a conferência de pessoa, quando recusa,
            // marca a transação para desfazer: sem o rollback local o fim
            // dela viraria UnexpectedRollbackException em vez da lista de erros.
            status.setRollbackOnly();
            var dados = leitura.dados();
            var atual = carregar(anoDa(dados));
            var validacao = validar(dados, atual, leitura.erros());
            return resultado(validacao.erros(), anoInformado(dados), validacao.resumo(), false);
        });
    }

    // ----------------------------------------------------------------- importar

    public ResultadoImplantacaoDto importar(MultipartFile arquivo) {
        var leitura = ler(arquivo);
        if (leitura.dados() == null || !leitura.erros().vazio()) {
            return resultado(leitura.erros(), leitura.dados() == null ? null : anoInformado(leitura.dados()),
                    List.of(), false);
        }
        var dados = leitura.dados();
        return new TransactionTemplate(transactionManager).execute(status -> {
            var atual = carregar(anoDa(dados));
            var validacao = validar(dados, atual, leitura.erros());
            if (!validacao.erros().vazio()) {
                status.setRollbackOnly();
                return resultado(validacao.erros(), anoInformado(dados), validacao.resumo(), false);
            }
            var gravacao = new Gravacao(dados, atual);
            try {
                gravacao.gravar();
            } catch (RuntimeException e) {
                // Tudo volta: o e-mail dos professores só sai depois do commit
                // (ver UsuarioService), então ninguém recebe acesso que não existe.
                status.setRollbackOnly();
                log.warn("Importação da planilha de implantação desfeita em {} linha {}",
                        gravacao.aba.nome(), gravacao.linha, e);
                var erros = new ErrosImplantacao();
                var mensagem = mensagemDe(e);
                if (gravacao.linha != null) {
                    erros.naLinha(gravacao.aba, gravacao.linha, mensagem);
                } else {
                    erros.naAba(gravacao.aba.nome(), mensagem);
                }
                return resultado(erros, anoInformado(dados), validacao.resumo(), false);
            }
            return resultado(validacao.erros(), anoInformado(dados), validacao.resumo(), true);
        });
    }

    private static String mensagemDe(RuntimeException e) {
        if (e instanceof ErrosSistema.OperacaoInvalidaException
                || e instanceof ErrosSistema.RecursoJaExisteException
                || e instanceof ErrosSistema.RecursoNaoEncontradoException) {
            return e.getMessage();
        }
        return "Não foi possível gravar esta linha. Nada foi importado; confira os dados e tente de novo.";
    }

    // ---------------------------------------------------------------- internos

    private TransactionTemplate somenteLeitura() {
        var template = new TransactionTemplate(transactionManager);
        template.setReadOnly(true);
        return template;
    }

    private static LeitorPlanilhaImplantacao.Leitura ler(MultipartFile arquivo) {
        if (arquivo == null || arquivo.isEmpty()) {
            var erros = new ErrosImplantacao();
            erros.naAba("Arquivo", "Envie a planilha preenchida.");
            return new LeitorPlanilhaImplantacao.Leitura(null, erros);
        }
        try (InputStream entrada = arquivo.getInputStream()) {
            return LeitorPlanilhaImplantacao.ler(entrada);
        } catch (IOException e) {
            var erros = new ErrosImplantacao();
            erros.naAba("Arquivo", "Não foi possível ler o arquivo enviado.");
            return new LeitorPlanilhaImplantacao.Leitura(null, erros);
        }
    }

    private static Integer anoInformado(DadosImplantacao dados) {
        return dados.anoLetivo() == null ? null : dados.anoLetivo().ano();
    }

    /** Sem ano na planilha o resto ainda é conferido contra o ano em contexto. */
    private int anoDa(DadosImplantacao dados) {
        var ano = anoInformado(dados);
        return ano != null ? ano : anoLetivoService.anoEmContexto();
    }

    private ValidadorImplantacao.Validacao validar(DadosImplantacao dados, CadastroAtual atual,
            ErrosImplantacao erros) {
        var validacao = ValidadorImplantacao.validar(dados, atual, erros);
        conferirPessoas(dados, atual, erros);
        return validacao;
    }

    /**
     * O professor novo pode já ser alguém no sistema (um responsável, por
     * exemplo) — e aí CPF e e-mail precisam fechar com essa pessoa. Mesma regra
     * do cadastro manual, conferida antes de gravar para apontar a linha.
     */
    private void conferirPessoas(DadosImplantacao dados, CadastroAtual atual, ErrosImplantacao erros) {
        for (ProfessorLinha linha : dados.professores()) {
            if (linha.cpf() == null || linha.email() == null || atual.professores.containsKey(linha.cpf())) {
                continue;
            }
            try {
                dadosPessoaisService.conferirReaproveitamento(linha.cpf(), linha.email().trim(), linha.nome());
            } catch (ErrosSistema.OperacaoInvalidaException e) {
                erros.naLinha(PROFESSORES, linha.linha(), e.getMessage());
            }
        }
    }

    private CadastroAtual carregar(int ano) {
        var atual = new CadastroAtual(ano);
        atual.anoLetivo = anoLetivoRepository.findById(ano).orElse(null);
        atual.escala = configuracaoEscolaRepository.findById(ConfiguracaoEscola.ID_UNICO)
                .map(ConfiguracaoEscola::getEscala)
                .orElse(null);
        atual.periodos = periodoLetivoRepository.findByAnoLetivoOrderBySequenciaAsc(ano);
        unidadeRepository.findAll().forEach(atual::adicionar);
        segmentoRepository.findAll().forEach(atual::adicionar);
        serieRepository.findAll().forEach(atual::adicionar);
        grupoRepository.findAll().forEach(atual::adicionar);
        disciplinaRepository.findAllComSerieEGrupo().forEach(atual::adicionar);
        horarioRepository.findAll().forEach(atual::adicionar);
        turmaRepository.findDoAnoLetivoComUnidadeESerie(ano).forEach(atual::adicionar);
        professorRepository.findAllComDadosPessoais().forEach(atual::adicionar);
        aulaRepository.findTodasDoAnoLetivo(ano).forEach(atual::adicionar);
        return atual;
    }

    private static ResultadoImplantacaoDto resultado(ErrosImplantacao erros, Integer ano,
            List<ResultadoImplantacaoDto.ResumoAba> resumo, boolean importado) {
        List<Erro> lista = erros.lista();
        return new ResultadoImplantacaoDto(lista.isEmpty(), importado, ano, lista, resumo);
    }

    // ----------------------------------------------------------------- gravação

    /**
     * Grava a planilha já validada, aba por aba, na ordem de dependência.
     * Guarda em {@link #aba}/{@link #linha} onde está, para um erro inesperado
     * apontar o lugar.
     */
    private final class Gravacao {
        private final DadosImplantacao dados;
        private final CadastroAtual atual;
        private Aba aba = ANO_LETIVO;
        private Integer linha;

        Gravacao(DadosImplantacao dados, CadastroAtual atual) {
            this.dados = dados;
            this.atual = atual;
        }

        private void posicionar(Aba aba, Integer linha) {
            this.aba = aba;
            this.linha = linha;
        }

        /** Grava o pendente da aba: erro de banco aparece nela, não na seguinte. */
        private void fecharAba() {
            linha = null;
            em.flush();
        }

        void gravar() {
            anoLetivo();
            periodos();
            unidades();
            segmentos();
            series();
            grupos();
            disciplinas();
            horarios();
            turmas();
            professores();
            grade();
        }

        private void anoLetivo() {
            var linhaAno = dados.anoLetivo();
            posicionar(ANO_LETIVO, linhaAno.linha());
            atual.anoLetivo = anoLetivoService.garantir(atual.ano);
            if (linhaAno.temEscala()) {
                var configuracao = configuracaoEscolaRepository.findById(ConfiguracaoEscola.ID_UNICO)
                        .orElseGet(ConfiguracaoEscola::new);
                var label = configuracao.getEscala() != null ? configuracao.getEscala().getLabel() : null;
                var novaEscala = new EscalaAvaliacao(TipoEscala.NUMERIC, linhaAno.notaMinima(),
                        linhaAno.notaMaxima(), linhaAno.mediaAprovacao(), linhaAno.casasDecimais(),
                        rotuloEscala(linhaAno, label));
                configuracao.setEscala(novaEscala);
                configuracaoEscolaRepository.save(configuracao);
            }
            fecharAba();
        }

        /** Mantém o rótulo que a escola deu, a menos que ele cite os limites antigos. */
        private String rotuloEscala(DadosImplantacao.AnoLetivoLinha linhaAno, String atualRotulo) {
            var gerado = "Escala de " + linhaAno.notaMinima().stripTrailingZeros().toPlainString() + " a "
                    + linhaAno.notaMaxima().stripTrailingZeros().toPlainString();
            return atualRotulo == null || atualRotulo.startsWith("Escala de ") ? gerado : atualRotulo;
        }

        private void periodos() {
            if (dados.periodos().isEmpty()) {
                return;
            }
            posicionar(PERIODOS, null);
            var pedido = new PeriodosLetivosRequest(dados.periodos().stream()
                    .map(p -> new PeriodosLetivosRequest.Periodo(p.nome().trim(), p.inicio(), p.fim()))
                    .toList());
            anoLetivoService.salvarPeriodos(atual.ano, pedido);
            fecharAba();
        }

        private void unidades() {
            for (var l : dados.unidades()) {
                posicionar(UNIDADES, l.linha());
                if (!atual.unidades.containsKey(Chave.de(l.nome()))) {
                    var unidade = new Unidade();
                    unidade.setNome(l.nome());
                    atual.adicionar(unidadeRepository.save(unidade));
                }
            }
            fecharAba();
        }

        private void segmentos() {
            for (var l : dados.segmentos()) {
                posicionar(SEGMENTOS, l.linha());
                if (!atual.segmentos.containsKey(Chave.de(l.nome()))) {
                    var segmento = new Segmento();
                    segmento.setNome(l.nome().trim());
                    atual.adicionar(segmentoRepository.save(segmento));
                }
            }
            fecharAba();
        }

        private void series() {
            for (var l : dados.series()) {
                posicionar(SERIES, l.linha());
                var serie = atual.series.get(Chave.de(l.nome()));
                if (serie == null) {
                    serie = new Serie();
                    serie.setNome(l.nome());
                }
                serie.setSegmento(atual.segmentos.get(Chave.de(l.segmento())));
                atual.adicionar(serieRepository.save(serie));
            }
            fecharAba();
        }

        private void grupos() {
            for (var l : dados.grupos()) {
                posicionar(GRUPOS, l.linha());
                var grupo = atual.grupos.get(Chave.de(l.nome()));
                if (grupo == null) {
                    grupo = new GrupoDisciplina();
                    grupo.setNome(l.nome());
                }
                grupo.setArea(l.area());
                atual.adicionar(grupoRepository.save(grupo));
            }
            fecharAba();
        }

        private void disciplinas() {
            for (var l : dados.disciplinas()) {
                posicionar(DISCIPLINAS, l.linha());
                var disciplina = atual.disciplinas.get(CadastroAtual.chaveDisciplina(l.serie(), l.nome()));
                if (disciplina == null) {
                    disciplina = new Disciplina();
                    disciplina.setNome(l.nome());
                    disciplina.setSerie(atual.series.get(Chave.de(l.serie())));
                }
                disciplina.setCargaHoraria(l.cargaHoraria());
                disciplina.setGrupo(atual.grupos.get(Chave.de(l.grupo())));
                atual.adicionar(disciplinaRepository.save(disciplina));
            }
            fecharAba();
        }

        private void horarios() {
            for (var l : dados.horarios()) {
                posicionar(HORARIOS, l.linha());
                var horario = atual.horarios.get(CadastroAtual.chaveHorario(l.segmento(), l.turno(), l.nome()));
                if (horario == null) {
                    horario = new Horario();
                    horario.setNome(l.nome());
                    horario.setSegmento(atual.segmentos.get(Chave.de(l.segmento())));
                    horario.setTurno(l.turno());
                }
                horario.setHorarioInicio(l.inicio());
                horario.setHorarioFim(l.fim());
                horario.setTipo(l.tipo() == null ? TipoHorario.AULA : l.tipo());
                atual.adicionar(horarioRepository.save(horario));
            }
            fecharAba();
        }

        private void turmas() {
            for (var l : dados.turmas()) {
                posicionar(TURMAS, l.linha());
                var turma = atual.turmas.get(Chave.de(l.identificacao()));
                if (turma == null) {
                    turma = new Turma();
                    turma.setNome(l.nome());
                    turma.setAnoLetivo(atual.ano);
                    turma.setUnidade(atual.unidades.get(Chave.de(l.unidade())));
                    turma.setSerie(atual.series.get(Chave.de(l.serie())));
                }
                turma.setTurno(l.turno());
                turma.setSala(l.sala());
                turma.setVagas(l.vagas());
                atual.adicionar(turmaRepository.save(turma));
            }
            fecharAba();
        }

        /**
         * Professor novo: mesmo caminho do cadastro manual — reaproveita a
         * pessoa se ela já existe em outro papel e dá o perfil PROFESSOR (login
         * novo recebe o e-mail de acesso; quem já tem login só ganha o perfil).
         * Existente: só o grupo muda; os dados pessoais são da tela dele.
         */
        private void professores() {
            for (var l : dados.professores()) {
                posicionar(PROFESSORES, l.linha());
                var grupo = l.grupo() == null ? null : atual.grupos.get(Chave.de(l.grupo()));
                var existente = atual.professores.get(l.cpf());
                if (existente != null) {
                    if (grupo != null) {
                        existente.setGrupoDisciplina(grupo);
                        professorRepository.save(existente);
                    }
                    continue;
                }
                var candidato = new DadosPessoais();
                candidato.setCpf(l.cpf());
                candidato.setNome(l.nome());
                candidato.setEmail(l.email().trim());
                candidato.setDataDeNascimento(l.dataNascimento());
                if (l.telefone() != null) {
                    candidato.setTelefones(List.of(l.telefone()));
                }
                var pessoa = dadosPessoaisService.reaproveitarOuCriar(candidato);
                if (pessoa.getMatricula() == null) {
                    pessoa.setMatricula("M" + l.cpf());
                }
                var professor = new Professor();
                professor.setDadosPessoais(pessoa);
                professor.setGrupoDisciplina(grupo);
                professor = professorRepository.save(professor);
                usuarioService.concederPerfil(pessoa, PerfilNome.PROFESSOR, l.cpf());
                atual.adicionar(professor);
            }
            fecharAba();
        }

        private void grade() {
            var professores = new ProfessoresDaPlanilha(dados, atual);
            for (var l : dados.aulas()) {
                posicionar(GRADE, l.linha());
                var turma = atual.turmas.get(Chave.de(l.turma()));
                var tempo = CadastroAtual.chaveAula(l.turma(), l.dia(), l.horario());
                var aula = atual.aulas.get(tempo);
                if (aula == null) {
                    aula = new Aula();
                    aula.setTurma(turma);
                    aula.setDiaSemana(l.dia());
                    aula.setHorario(atual.horarios.get(CadastroAtual.chaveHorario(
                            turma.getSerie().getSegmento().getNome(), turma.getTurno(), l.horario())));
                }
                aula.setDisciplina(atual.disciplinas.get(
                        CadastroAtual.chaveDisciplina(turma.getSerie().getNome(), l.disciplina())));
                Professor professor = null;
                if (l.professor() != null
                        && professores.achar(l.professor()) instanceof ProfessoresDaPlanilha.Achado achado) {
                    professor = Objects.requireNonNull(atual.professores.get(achado.cpf()));
                }
                aula.setProfessor(professor);
                atual.adicionar(aulaRepository.save(aula));
            }
            fecharAba();
        }
    }
}
