/**
 * Query keys para o React Query
 * Organizados de forma hierárquica para facilitar invalidações
 */

export const QUERY_KEYS = {
  aulas: {
    all: ["aulas"] as const,
    lists: (data?: string) => [...QUERY_KEYS.aulas.all, "list", data] as const,
    list: (filters?: Record<string, unknown>) =>
      [...QUERY_KEYS.aulas.lists(), { filters }] as const,
    details: () => [...QUERY_KEYS.aulas.all, "detail"] as const,
    detail: (id: string | number) => [...QUERY_KEYS.aulas.details(), id] as const,
    infos: () => [...QUERY_KEYS.aulas.all, "info"] as const,
    info: (id: string | number) => [...QUERY_KEYS.aulas.infos(), id] as const,
    alunos: (id: string | number) => [...QUERY_KEYS.aulas.all, "alunos", id] as const,
    proximaAula: (id: string | number, data: string) =>
      [...QUERY_KEYS.aulas.all, "proxima-aula", id, data] as const,
    anotacoes: (id: string | number, data: string) =>
      [...QUERY_KEYS.aulas.all, "anotacoes", id, data] as const,
    tarefas: (id: string | number, data: string) =>
      [...QUERY_KEYS.aulas.all, "tarefas", id, data] as const,
    tarefasDatas: (id: string | number) =>
      [...QUERY_KEYS.aulas.all, "tarefas-datas", id] as const,
    tarefaDiario: (id: string | number, data: string) =>
      [...QUERY_KEYS.aulas.all, "tarefa-diario", id, data] as const,
  },
  conteudos: {
    all: ["conteudos"] as const,
    porAulaData: (aulaId: string | number, data: string) =>
      [...["conteudos"], "aula", aulaId, data] as const,
  },
  tarefas: {
    all: ["tarefas"] as const,
    lists: () => [...QUERY_KEYS.tarefas.all, "list"] as const,
    details: () => [...QUERY_KEYS.tarefas.all, "detail"] as const,
    detail: (id: string | number) => [...QUERY_KEYS.tarefas.details(), id] as const,
  },
  alertas: {
    all: ["alertas"] as const,
    lists: () => [...QUERY_KEYS.alertas.all, "list"] as const,
    meus: () => [...QUERY_KEYS.alertas.all, "meus"] as const,
    details: () => [...QUERY_KEYS.alertas.all, "detail"] as const,
    detail: (id: string | number) => [...QUERY_KEYS.alertas.details(), id] as const,
  },
  fichasMedicas: {
    all: ["fichasMedicas"] as const,
    lists: () => [...QUERY_KEYS.fichasMedicas.all, "list"] as const,
    details: () => [...QUERY_KEYS.fichasMedicas.all, "detail"] as const,
    detail: (id: string | number) => [...QUERY_KEYS.fichasMedicas.details(), id] as const,
  },
  secretarios: {
    all: ["secretarios"] as const,
    lists: () => [...QUERY_KEYS.secretarios.all, "list"] as const,
  },
  professores: {
    all: ["professores"] as const,
    lists: () => [...QUERY_KEYS.professores.all, "list"] as const,
    details: () => [...QUERY_KEYS.professores.all, "detail"] as const,
    detail: (id: string | number) => [...QUERY_KEYS.professores.details(), id] as const,
  },
  disciplinas: {
    all: ["disciplinas"] as const,
    lists: () => [...QUERY_KEYS.disciplinas.all, "list"] as const,
    details: () => [...QUERY_KEYS.disciplinas.all, "detail"] as const,
    detail: (id: string | number) => [...QUERY_KEYS.disciplinas.details(), id] as const,
  },
  permissoes: {
    all: ["permissoes"] as const,
    /** Por pessoa: troca de login no mesmo navegador não reaproveita o cache. */
    minhas: (dadosPessoaisId?: number) =>
      [...QUERY_KEYS.permissoes.all, "me", dadosPessoaisId] as const,
  },
  gruposUsuarios: {
    all: ["gruposUsuarios"] as const,
    lists: () => [...QUERY_KEYS.gruposUsuarios.all, "list"] as const,
    detail: (id: number) => [...QUERY_KEYS.gruposUsuarios.all, "detail", id] as const,
    membros: (id: number, busca: string, page: number) =>
      [...QUERY_KEYS.gruposUsuarios.all, "membros", id, busca, page] as const,
    candidatos: (id: number, busca: string, page: number) =>
      [...QUERY_KEYS.gruposUsuarios.all, "candidatos", id, busca, page] as const,
    individuais: (dadosPessoaisId: number, perfil: string) =>
      [...QUERY_KEYS.gruposUsuarios.all, "individuais", dadosPessoaisId, perfil] as const,
    // Fora de "all": o catálogo só muda por migration, salvar um grupo não o invalida.
    catalogo: (perfil: string, individual: boolean) =>
      ["catalogoPermissoes", perfil, individual ? "individual" : "teto"] as const,
    // Fora de "all" pelo mesmo motivo do catálogo: só muda por migration.
    telas: () => ["catalogoPermissoes", "telas"] as const,
    porTela: (codigo: string) => [...QUERY_KEYS.gruposUsuarios.all, "porTela", codigo] as const,
    historico: (id: number) => [...QUERY_KEYS.gruposUsuarios.all, "historico", id] as const,
  },
  usuarios: {
    all: ["usuarios"] as const,
    list: (filtros: Record<string, unknown>) =>
      [...QUERY_KEYS.usuarios.all, "list", filtros] as const,
    detail: (dadosPessoaisId: number) =>
      [...QUERY_KEYS.usuarios.all, "detail", dadosPessoaisId] as const,
    grupos: () => [...QUERY_KEYS.usuarios.all, "grupos"] as const,
    acessos: (dadosPessoaisId: number) =>
      [...QUERY_KEYS.usuarios.all, "acessos", dadosPessoaisId] as const,
    previaPerfil: (dadosPessoaisId: number, perfil: string) =>
      [...QUERY_KEYS.usuarios.all, "previaPerfil", dadosPessoaisId, perfil] as const,
    individuais: (dadosPessoaisId: number, perfil: string) =>
      [...QUERY_KEYS.usuarios.all, "individuais", dadosPessoaisId, perfil] as const,
  },
  gruposDisciplina: {
    all: ["gruposDisciplina"] as const,
    lists: () => [...QUERY_KEYS.gruposDisciplina.all, "list"] as const,
    details: () => [...QUERY_KEYS.gruposDisciplina.all, "detail"] as const,
    detail: (id: string | number) => [...QUERY_KEYS.gruposDisciplina.details(), id] as const,
  },
  alunos: {
    all: ["alunos"] as const,
    lists: (params?: unknown) => [...QUERY_KEYS.alunos.all, "list", params ?? {}] as const,
    leads: (params?: unknown) => [...QUERY_KEYS.alunos.all, "leads", params ?? {}] as const,
    matriculados: () => [...QUERY_KEYS.alunos.all, "matriculados"] as const,
    desmatriculados: (params?: unknown) =>
      [...QUERY_KEYS.alunos.all, "desmatriculados", params ?? {}] as const,
    details: () => [...QUERY_KEYS.alunos.all, "detail"] as const,
    detail: (id: string | number) => [...QUERY_KEYS.alunos.details(), id] as const,
    fichaMedica: (id: string | number) => [...QUERY_KEYS.alunos.all, "ficha-medica", id] as const,
    situacaoFamiliar: (id: string | number) =>
      [...QUERY_KEYS.alunos.all, "situacao-familiar", id] as const,
    atendimentosPsicologicos: (id: string | number) =>
      [...QUERY_KEYS.alunos.all, "atendimentos-psicologicos", id] as const,
    produtos: (id: string | number) => [...QUERY_KEYS.alunos.all, "produtos", id] as const,
    anotacoesDisciplina: (alunoId: string | number, disciplinaId: string | number) =>
      [...QUERY_KEYS.alunos.all, "anotacoes-disciplina", alunoId, disciplinaId] as const,
    perfil: () => [...QUERY_KEYS.alunos.all, "perfil"] as const,
    cursosPretendidos: () => [...QUERY_KEYS.alunos.all, "cursos-pretendidos"] as const,
  },
  series: {
    all: ["series"] as const,
    lists: () => [...QUERY_KEYS.series.all, "list"] as const,
    details: () => [...QUERY_KEYS.series.all, "detail"] as const,
    detail: (id: string | number) => [...QUERY_KEYS.series.details(), id] as const,
  },
  segmentos: {
    all: ["segmentos"] as const,
    lists: () => [...QUERY_KEYS.segmentos.all, "list"] as const,
    details: () => [...QUERY_KEYS.segmentos.all, "detail"] as const,
    detail: (id: string | number) => [...QUERY_KEYS.segmentos.details(), id] as const,
  },
  unidades: {
    all: ["unidades"] as const,
    lists: () => [...QUERY_KEYS.unidades.all, "list"] as const,
    details: () => [...QUERY_KEYS.unidades.all, "detail"] as const,
    detail: (id: string | number) => [...QUERY_KEYS.unidades.details(), id] as const,
  },
  crm: {
    all: ["crm"] as const,
    origens: () => [...QUERY_KEYS.crm.all, "origens"] as const,
    equipe: () => [...QUERY_KEYS.crm.all, "equipe"] as const,
    estagios: () => [...QUERY_KEYS.crm.all, "estagios"] as const,
    relatorios: (anoLetivo?: number) => [...QUERY_KEYS.crm.all, "relatorios", anoLetivo] as const,
    processos: (filtros?: Record<string, unknown>) =>
      [...QUERY_KEYS.crm.all, "processos", "list", filtros ?? {}] as const,
    processo: (id: string | number) => [...QUERY_KEYS.crm.all, "processos", "detail", id] as const,
  },
  avaliacoes: {
    all: ["avaliacoes"] as const,
    lists: () => [...QUERY_KEYS.avaliacoes.all, "list"] as const,
    details: () => [...QUERY_KEYS.avaliacoes.all, "detail"] as const,
    detail: (id: string | number) => [...QUERY_KEYS.avaliacoes.details(), id] as const,
  },
  avaliacaoTurmas: {
    all: ["avaliacaoTurmas"] as const,
    porAvaliacao: (avaliacaoId: string | number) =>
      [...QUERY_KEYS.avaliacaoTurmas.all, "avaliacao", avaliacaoId] as const,
    alunos: (avaliacaoTurmaId: string | number) =>
      [...QUERY_KEYS.avaliacaoTurmas.all, "alunos", avaliacaoTurmaId] as const,
  },
  notas: {
    all: ["notas"] as const,
    lists: () => [...QUERY_KEYS.notas.all, "list"] as const,
    details: () => [...QUERY_KEYS.notas.all, "detail"] as const,
    detail: (id: string | number) => [...QUERY_KEYS.notas.details(), id] as const,
    porAlunoDisciplina: (alunoId: string | number, disciplinaId: string | number) =>
      [...QUERY_KEYS.notas.all, "aluno-disciplina", alunoId, disciplinaId] as const,
  },
  turmas: {
    all: ["turmas"] as const,
    lists: () => [...QUERY_KEYS.turmas.all, "list"] as const,
    details: () => [...QUERY_KEYS.turmas.all, "detail"] as const,
    detail: (id: string | number) => [...QUERY_KEYS.turmas.details(), id] as const,
  },
  professorTurmas: {
    all: ["professorTurmas"] as const,
    lists: () => [...QUERY_KEYS.professorTurmas.all, "list"] as const,
    detail: (turmaId: string | number, disciplinaId: string | number) =>
      [...QUERY_KEYS.professorTurmas.all, "detail", turmaId, disciplinaId] as const,
  },
  horarios: {
    all: ["horarios"] as const,
    lists: () => [...QUERY_KEYS.horarios.all, "list"] as const,
    gradeTurma: (turmaId: string | number) => [...QUERY_KEYS.horarios.all, "gradeTurma", turmaId] as const,
    details: () => [...QUERY_KEYS.horarios.all, "detail"] as const,
    detail: (id: string | number) => [...QUERY_KEYS.horarios.details(), id] as const,
  },
  gradesCurriculares: {
    all: ["gradesCurriculares"] as const,
    lists: () => [...QUERY_KEYS.gradesCurriculares.all, "list"] as const,
    details: () => [...QUERY_KEYS.gradesCurriculares.all, "detail"] as const,
    detail: (id: string | number) => [...QUERY_KEYS.gradesCurriculares.details(), id] as const,
  },
  estudante: {
    aulas: {
      all: ["estudante", "aulas"] as const,
      lists: (data?: string) => [...QUERY_KEYS.estudante.aulas.all, "list", data] as const,
      semana: () => [...QUERY_KEYS.estudante.aulas.all, "semana"] as const,
    },
    anotacoes: {
      all: ["estudante", "anotacoes"] as const,
      semana: () => [...QUERY_KEYS.estudante.anotacoes.all, "semana"] as const,
    },
    tarefas: {
      all: ["estudante", "tarefas"] as const,
      lists: () => [...QUERY_KEYS.estudante.tarefas.all, "list"] as const,
    },
    materiaisComplementares: {
      all: ["estudante", "materiaisComplementares"] as const,
      lists: () => [...QUERY_KEYS.estudante.materiaisComplementares.all, "list"] as const,
    },
    relatorios: {
      all: ["estudante", "relatorios"] as const,
    },
  },
  comunicados: {
    all: ["comunicados"] as const,
    lists: (page?: number, size?: number) =>
      [...QUERY_KEYS.comunicados.all, "list", page, size] as const,
    details: () => [...QUERY_KEYS.comunicados.all, "detail"] as const,
    detail: (id: number) => [...QUERY_KEYS.comunicados.details(), id] as const,
  },
  planejamento: {
    all: ["planejamento"] as const,
    list: () => [...QUERY_KEYS.planejamento.all, "list"] as const,
  },
  chamadas: {
    all: ["chamadas"] as const,
    porAulaData: (aulaId: string | number, data: string) =>
      [...["chamadas"], "aula", aulaId, data] as const,
  },
  conversas: {
    all: ["conversas"] as const,
    remetente: (page?: number) => [...["conversas"], "remetente", page] as const,
    destinatario: (perfilNome?: string, page?: number) => [...["conversas"], "destinatario", perfilNome, page] as const,
    detail: (id: number) => [...["conversas"], "detail", id] as const,
    mensagens: (conversaId: number, page?: number) => [...["conversas"], "mensagens", conversaId, page] as const,
    destinatariosDisponiveis: () => [...["conversas"], "destinatarios-disponiveis"] as const,
  },
  diretor: {
    all: ["diretor"] as const,
    inicio: () => [...QUERY_KEYS.diretor.all, "inicio"] as const,
    filtrosAcompanhamento: () => [...QUERY_KEYS.diretor.all, "acompanhamento", "filtros"] as const,
    acompanhamentoTurma: (turmaId?: number, filtros?: Record<string, unknown>) =>
      [...QUERY_KEYS.diretor.all, "acompanhamento", turmaId, filtros] as const,
    professores: () => [...QUERY_KEYS.diretor.all, "professores"] as const,
    professor: (professorId?: number, semana?: string) =>
      [...QUERY_KEYS.diretor.all, "professores", professorId, semana] as const,
  },
  orientacao: {
    all: ["orientacao"] as const,
    inicio: () => [...QUERY_KEYS.orientacao.all, "inicio"] as const,
    buscaAlunos: (filtros?: Record<string, unknown>) =>
      [...QUERY_KEYS.orientacao.all, "busca-alunos", filtros] as const,
  },
  eventos: {
    all: ["eventos"] as const,
    periodo: (dataInicio: string, dataFim: string) =>
      [...["eventos"], "periodo", dataInicio, dataFim] as const,
  },
  holerites: {
    all: ["holerites"] as const,
    meus: () => [...QUERY_KEYS.holerites.all, "meus"] as const,
  },
  informesRendimento: {
    all: ["informesRendimento"] as const,
    meus: () => [...QUERY_KEYS.informesRendimento.all, "meus"] as const,
  },
  materiaisComplementares: {
    all: ["materiaisComplementares"] as const,
    professor: () => [...QUERY_KEYS.materiaisComplementares.all, "professor"] as const,
  },
  /**
   * Portal do Responsável.
   *
   * Toda chave inclui o alunoId — é isso que faz a troca de aluno no seletor
   * invalidar e refazer as queries sozinha, sem refetch manual nas telas.
   */
  responsavel: {
    all: ["responsavel"] as const,
    me: () => [...QUERY_KEYS.responsavel.all, "me"] as const,
    alunos: () => [...QUERY_KEYS.responsavel.all, "alunos"] as const,
    aluno: (alunoId: number) => [...QUERY_KEYS.responsavel.all, "aluno", alunoId] as const,
    resumo: (alunoId: number) => [...QUERY_KEYS.responsavel.aluno(alunoId), "resumo"] as const,
    relatorio: (alunoId: number) => [...QUERY_KEYS.responsavel.aluno(alunoId), "relatorio"] as const,
    ocorrencias: (alunoId: number) =>
      [...QUERY_KEYS.responsavel.aluno(alunoId), "ocorrencias"] as const,
    gradeHoraria: (alunoId: number) =>
      [...QUERY_KEYS.responsavel.aluno(alunoId), "grade-horaria"] as const,
    tarefas: (alunoId: number) => [...QUERY_KEYS.responsavel.aluno(alunoId), "tarefas"] as const,
    materiais: (alunoId: number) => [...QUERY_KEYS.responsavel.aluno(alunoId), "materiais"] as const,
    calendario: (alunoId: number, mes: string) =>
      [...QUERY_KEYS.responsavel.aluno(alunoId), "calendario", mes] as const,
    fichaMedica: (alunoId: number) =>
      [...QUERY_KEYS.responsavel.aluno(alunoId), "ficha-medica"] as const,
    financeiro: (alunoId: number) =>
      [...QUERY_KEYS.responsavel.aluno(alunoId), "financeiro"] as const,
    // Fora do escopo de aluno de proposito: o carne e do responsavel, e quem
    // tem dois filhos paga uma conta so.
    carne: (anoLetivo?: number) =>
      [...QUERY_KEYS.responsavel.all, "carne", anoLetivo ?? "todos"] as const,
    documentos: (alunoId: number) =>
      [...QUERY_KEYS.responsavel.aluno(alunoId), "documentos"] as const,
  },
  documentos: {
    all: ["documentos"] as const,
    aluno: (alunoId: number) => [...QUERY_KEYS.documentos.all, "aluno", alunoId] as const,
    fila: (params?: unknown) => [...QUERY_KEYS.documentos.all, "fila", params ?? {}] as const,
    detail: (id: number) => [...QUERY_KEYS.documentos.all, "detail", id] as const,
  },
  documentosEscolares: {
    all: ["documentos-escolares"] as const,
    boletim: (alunoId: number, params?: unknown) =>
      [...QUERY_KEYS.documentosEscolares.all, "boletim", alunoId, params ?? {}] as const,
    historico: (alunoId: number) =>
      [...QUERY_KEYS.documentosEscolares.all, "historico", alunoId] as const,
  },
  bolsa: {
    all: ["bolsa"] as const,
    tipos: () => [...QUERY_KEYS.bolsa.all, "tipos"] as const,
    // O teto depende de todas as dimensoes: trocar de serie ou de parcelas muda o
    // valor cheio e, com ele, o percentual que cabe. Chave por objeto de params
    // para o React Query refazer a conta quando qualquer uma mudar.
    teto: (params?: unknown) =>
      [...QUERY_KEYS.bolsa.all, "teto", params ?? {}] as const,
    concessoes: (simulacaoId: number) =>
      [...QUERY_KEYS.bolsa.all, "concessoes", simulacaoId] as const,
    pendentes: () => [...QUERY_KEYS.bolsa.all, "pendentes"] as const,
  },
  anosLetivos: {
    all: ["anosLetivos"] as const,
    lista: () => [...QUERY_KEYS.anosLetivos.all, "lista"] as const,
    corrente: () => [...QUERY_KEYS.anosLetivos.all, "corrente"] as const,
    previaEncerramento: (ano: number) =>
      [...QUERY_KEYS.anosLetivos.all, "encerramento", ano] as const,
  },
  simulacoes: {
    all: ["simulacoes"] as const,
    detail: (id: number) => [...QUERY_KEYS.simulacoes.all, "detail", id] as const,
    doProcesso: (processoMatriculaId: number) =>
      [...QUERY_KEYS.simulacoes.all, "processo", processoMatriculaId] as const,
    doAluno: (alunoId: number) => [...QUERY_KEYS.simulacoes.all, "aluno", alunoId] as const,
  },
  contratos: {
    all: ["contratos"] as const,
    detail: (id: number) => [...QUERY_KEYS.contratos.all, "detail", id] as const,
    daMatricula: (matriculaId: number) =>
      [...QUERY_KEYS.contratos.all, "matricula", matriculaId] as const,
    doAluno: (alunoId: number, anoLetivo?: number) =>
      [...QUERY_KEYS.contratos.all, "aluno", alunoId, anoLetivo ?? "todos"] as const,
    pendencias: (simulacaoId: number) =>
      [...QUERY_KEYS.contratos.all, "pendencias", simulacaoId] as const,
  },
  financeiro: {
    all: ["financeiro"] as const,
    // O aging depende de unidade, ano e data de referencia: trocar a referencia
    // reclassifica todas as faixas. Chave por objeto de filtro para o React Query
    // refazer a conta quando qualquer um mudar.
    inadimplencia: (filtro?: unknown) =>
      [...QUERY_KEYS.financeiro.all, "inadimplencia", filtro ?? {}] as const,
    caixa: (data?: string) => [...QUERY_KEYS.financeiro.all, "caixa", data ?? "hoje"] as const,
    pagamentosDoTitulo: (tituloId: number) =>
      [...QUERY_KEYS.financeiro.all, "pagamentos", tituloId] as const,
  },
  dadosPessoais: {
    all: ["dados-pessoais"] as const,
    existente: (cpf: string) => [...QUERY_KEYS.dadosPessoais.all, "existente", cpf] as const,
  },
  produtos: {
    all: ["produtos"] as const,
    lista: () => [...QUERY_KEYS.produtos.all, "lista"] as const,
    detalhe: (id: number) => [...QUERY_KEYS.produtos.all, "detalhe", id] as const,
    precos: (modalidadeId: number) =>
      [...QUERY_KEYS.produtos.all, "precos", modalidadeId] as const,
    precosPendentes: () => [...QUERY_KEYS.produtos.all, "precos", "pendentes"] as const,
  },
  escola: {
    all: ["escola"] as const,
    atual: () => [...QUERY_KEYS.escola.all, "atual"] as const,
  },
} as const;
