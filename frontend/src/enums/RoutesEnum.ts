export enum RoutesEnum {
  // Home routes
  HOME = "/",
  HOME_ESTUDANTE = "/aluno",
  HOME_ESTUDANTE_INICIO = "/dashAluno/inicio",
  HOME_ADMIN = "/admin",

  // Professor routes
  PROFESSOR_LISTA = "/professor/lista",
  PROFESSOR_CADASTRO = "/professor/cadastro",

  // Secretario routes
  SECRETARIO_LISTA = "/secretario/lista",
  SECRETARIO_CADASTRO = "/secretario/cadastro",

  // Aluno routes
  ALUNO_LISTA = "/aluno/lista",
  ALUNO_CADASTRO = "/aluno/cadastro",
  ALUNO_DETALHE = "/aluno/detalhe",
  ALUNO_AULA = "/aluno/aula",

  // Turma routes
  TURMA_LISTA = "/turma/lista",
  TURMA_CADASTRO = "/turma/cadastro",
  TURMA_VINCULAR_ALUNOS = "/turma/vincular-alunos",
  TURMA_DEFINIR_HORARIOS = "/turma/definir-horarios",

  // Grade Curricular routes
  GRADE_CURRICULAR_LISTA = "/grade-curricular/lista",
  GRADE_CURRICULAR_CADASTRO = "/grade-curricular/cadastro",

  // Grupo Disciplina routes
  GRUPO_DISCIPLINA_LISTA = "/grupo-disciplina/lista",
  GRUPO_DISCIPLINA_CADASTRO = "/grupo-disciplina/cadastro",

  // Disciplina routes
  DISCIPLINA_LISTA = "/disciplina/lista",
  DISCIPLINA_CADASTRO = "/disciplina/cadastro",

  // Serie routes
  SERIE_LISTA = "/serie/lista",
  SERIE_CADASTRO = "/serie/cadastro",

  // Segmento routes
  SEGMENTO_LISTA = "/segmento/lista",
  SEGMENTO_CADASTRO = "/segmento/cadastro",

  // Aula routes
  AULA_LISTA = "/aula/lista",
  AULA_CADASTRO = "/aula/cadastro",
  AULAS = "/aulas",
  AULAS_DETALHE = "/aulas/aula",

  // Horario routes
  HORARIO_LISTA = "/horario/lista",
  HORARIO_CADASTRO = "/horario/cadastro",

  // Avaliacao routes
  AVALIACAO_DETALHE = "/avaliacao/detalhe",
  AVALIACAO_TURMA_NOTAS = "/avaliacao/turma/notas",

  // Notas routes
  NOTA_LISTA = "/notas/lista",
  NOTA_CADASTRO = "/notas/cadastro",

  // Tarefa routes
  TAREFA_LISTA = "/tarefa/lista",
  TAREFA_CADASTRO = "/tarefa/cadastro",

  // Alerta routes
  ALERTA_LISTA = "/alerta/lista",
  ALERTA_CADASTRO = "/alerta/cadastro",
  ALERTA_DETALHAMENTO = "/alerta/detalhamento",

  // Ficha Médica routes
  FICHA_MEDICA_LISTA = "/ficha-medica/lista",
  FICHA_MEDICA_CADASTRO = "/ficha-medica/cadastro",

  // Planejamento Anual routes
  PLANEJAMENTO_ANUAL_LISTA = "/planejamento-anual/lista",
  PLANEJAMENTO_ANUAL_CADASTRO = "/planejamento-anual/cadastro",

  // Unidade routes
  UNIDADE_LISTA = "/unidade/lista",
  UNIDADE_CADASTRO = "/unidade/cadastro",

  // Common routes
  MINHAS_AULAS = "/minhas-aulas",
  MINHAS_TURMAS = "/minhas-turmas",
  MINHAS_TURMAS_DETALHE = "/minhas-turmas/detalhe",
  CALENDARIO = "/calendario",
  RELATORIOS = "/relatorios",
  RELATORIO_ACOMPANHAMENTO_TURMA = "/relatorios/acompanhamento-turma",
  GESTAO_PROFESSORES = "/gestao-escolar/professores",
  GESTAO_PROFESSOR_DETALHE = "/gestao-escolar/professores/detalhe",
  GESTAO_ANO_LETIVO = "/gestao-escolar/ano-letivo",
  GESTAO_IMPLANTACAO = "/gestao-escolar/implantacao",
  AVALIACOES = "/avaliacoes",
  DIARIO = "/diario",
  CONTRACHEQUE = "/contracheque",
  MATERIAIS_COMPLEMENTARES = "/materiais-complementares",
  COMUNICADOS = "/comunicados",
  COMUNICADOS_CADASTRO = "/comunicados/cadastro",
  COMUNICACAO = "/comunicacao",
  PERFIL = "/perfil",

  // Admin routes
  USUARIOS = "/usuarios",
  CONFIGURACOES = "/configuracoes",
  ESCOLA = "/escola",
  GRUPOS_USUARIOS = "/grupos-usuarios",
  SEM_ACESSO = "/sem-acesso",

  // Secretaria routes
  SECRETARIA_MATRICULAS = "/secretaria/matriculas",
  SECRETARIA_CRM = "/secretaria/crm",
  SECRETARIA_ENTURMACAO = "/secretaria/enturmacao",
  SECRETARIA_TURMA_GERENCIAR = "/secretaria/turmas",
  SECRETARIA_DOCUMENTOS = "/secretaria/documentos",
  // Nao confundir com FINANCEIRO, logo abaixo: aquela e a tela da familia
  // vendo a propria conta; esta e a escola cobrando e recebendo.
  SECRETARIA_FINANCEIRO = "/secretaria/financeiro",
  SECRETARIA_CATALOGO = "/secretaria/catalogo",
  SECRETARIA_APROVACAO_BOLSA = "/secretaria/aprovacao-bolsa",
  SECRETARIA_APROVACAO_PRECO = "/secretaria/aprovacao-preco",

  // Orientacao routes
  ORIENTACAO_ALUNOS = "/orientacao/alunos",

  // Responsavel routes (as demais telas do portal reusam as rotas acima)
  OCORRENCIAS = "/ocorrencias",
  FINANCEIRO = "/financeiro",
  FICHA_MEDICA_RESPONSAVEL = "/responsavel/ficha-medica",
  DOCUMENTOS_RESPONSAVEL = "/responsavel/documentos",
}
