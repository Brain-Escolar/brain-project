# Brain — Permissões por grupo de usuários: modelagem e regras

> **Para quem implementa:** esta spec define o modelo de dados, a migration inicial, o cálculo da permissão efetiva e como backend e frontend passam a consultá-la. É a fonte da verdade para a migration e para as regras. As decisões de produto foram tomadas em 02/10/2026 e revistas em 05/10/2026, depois que o DIRETOR passou a usar as telas do ADMIN (commit `f2c7c91`) (seção 2).
>
> **Estado (04/11/2026):** na branch `feature/permissoes-grupos`, as permissões valem no frontend: o menu, a guarda de rota e os botões e seções das telas leem `GET /permissoes/me`. O vínculo automático ao grupo padrão no cadastro também já funciona. Ainda falta o backend recusar o que o grupo não libera, na fase F3 (seção 11). A tela de grupos (`/grupos-usuarios`) está pronta desde 06/10, e os acessos individuais (seção 4.1, migration V122) desde 15/10. O acesso individual pode liberar qualquer tela do sistema, e as áreas do backend que já eram restritas por perfil passaram a aceitar também quem tem a tela liberada (D22–D26). A migration da seção 7 foi executada em H2 2.4 (modo PostgreSQL, como nos testes) e em PostgreSQL 15. Em 29/10 a main entrou na branch: as migrations desta branch viraram V117–V119 (seção 7.2), o catálogo ganhou módulos e submódulos (D33, D34) e as 7 telas novas da main, e o DIRETOR passou a ter a área própria que a main criou (D35). Em 04/11, `GET /permissoes/me` passou a trazer também os dados de cada tela liberada (D36). No mesmo dia, a main entrou de novo, com o perfil FINANCEIRO e 3 telas: as migrations desta branch viraram V121–V125 (seção 7.3) e a V126 pôs tudo isso no catálogo (D37–D42).

---

## 1. Visão geral

Hoje quem decide o acesso é só o **perfil** (`PerfilNome`). O `roles` do [routesConfig.tsx](../frontend/src/constants/routesConfig.tsx) define quais telas cada perfil abre, e constantes espalhadas pelas telas definem o que aparece dentro delas. A escola não consegue, por exemplo, deixar uma secretária fora do CRM ou tirar a ficha médica de quem não precisa dela.

O novo modelo separa duas coisas:

- **Perfil = teto.** É o máximo que uma pessoa daquele perfil *pode* ter. É definido no código e só muda por migration.
- **Grupo = recorte.** É o que a escola *concede*, dentro do teto, a um conjunto de pessoas do mesmo perfil. ADMIN e DIRETOR mantêm os grupos numa tela nova.

Na implantação, cada perfil ganha um grupo padrão com tudo o que já acessa hoje, e cada pessoa entra no grupo padrão de cada perfil que tem. O ADMIN é a exceção: não tem grupo e recebe direto o teto do perfil dele. **No dia 1 nada muda para ninguém.**

## 2. Decisões

| # | Decisão | Consequência no modelo |
|---|---------|------------------------|
| D1 | O grupo restringe dentro do perfil; não substitui o perfil. | Todo grupo pertence a um perfil; o teto fica em `telas_perfis` e `controles_perfis`. |
| D2 | Quem não tem grupo num perfil não acessa as telas desse perfil. No cadastro, a pessoa entra automaticamente no grupo padrão. | Um grupo padrão por perfil, com vínculo automático sempre que um perfil é concedido. |
| D3 | ADMIN não passa por grupos. ADMIN e DIRETOR gerenciam os grupos. | O ADMIN é o único superusuário; os endpoints de gestão exigem ADMIN ou DIRETOR. |
| D4 | Incluir, alterar e excluir são controles, e não flags no vínculo grupo↔tela. | Existe um mecanismo só. |
| D5 | Na primeira entrega do backend, escritas e dados sensíveis passam pela permissão; leituras compartilhadas exigem só login ou perfil. | Seção 8.3. |
| D6 | O menu continua no `routesConfig`; `exibir_menu` no banco é só informativo. | O menu não vem do banco. Mantida em 29/10: os módulos do banco só organizam a tela de grupos (D34). |
| D7 | Recorte de dados por unidade fica fora. | — |
| D8 (05/10) | O DIRETOR passa por grupos, com teto igual ao que o ADMIN abre hoje e um grupo padrão com tudo isso. **O teto foi revisto pela D35.** | No dia 1, o diretor vê o mesmo que vê desde `f2c7c91`, mas a escola pode restringir. No front, o apelido DIRETOR→ADMIN do `parseRoles` vira um perfil DIRETOR de verdade (seção 9.6). |
| D9 (05/10) | Superusuário é o teto inteiro do perfil, e não "tudo". | O ADMIN recebe, sem grupo, o teto do perfil ADMIN. Situação familiar e atendimento psicológico ficam fora, porque hoje são exclusivos da orientação. |
| D10 (06/10) | A tela de grupos entra antes de as permissões valerem, visível para ADMIN e diretor, com um aviso fixo de que os acessos ainda não estão em vigor. Fica em `/grupos-usuarios`, no menu do ADMIN. | Seção 11. |
| D11 (06/10) | O vínculo automático ao grupo padrão no cadastro fica para depois. **Substituída pela D16.** | Quem foi cadastrado entre a V121 e a D16 ficou sem grupo (D15). |
| D12 (07/10) | Na aba Acessos, as telas aparecem numa lista única em ordem alfabética, sem separar menu de páginas internas e sem agrupar por área. Cada linha mostra nome e rota e se expande para mostrar as ações. **Revista pela D34:** agora agrupa por módulo. | `exibir_menu` deixa de ser usado pela tela de grupos; o catálogo vem ordenado por nome. Seção 9.5. |
| D13 (08/10) | O frontend busca as permissões numa chamada só, `GET /permissoes/me`, ao entrar e a cada carga da página (F5). A resposta traz telas e controles de todos os perfis da pessoa. O check de controle numa tela lê esse cache e não chama a API. | Seção 9.1. Não há endpoint por tela nem por controle. |
| D14 (08/10) | O DIRETOR vira um perfil de verdade no frontend e herda as rotas do ADMIN. **A herança foi substituída pela D35.** | Seção 9.6. |
| D15 (08/10) | Não haverá migration para pôr nos grupos quem ficou de fora. Quem ficou sem grupo num perfil é vinculado à mão, pela tela de grupos; até lá, não abre as telas desse perfil. | Seção 8.4, com a consulta que lista quem está sem grupo. |
| D16 (08/10) | O vínculo automático ao grupo padrão no cadastro (D2) entra junto com a ativação no frontend, e a D11 deixa de valer. | Sem ele, toda pessoa cadastrada depois da ativação cairia em `/sem-acesso`. Seção 8.4. |
| D17 (08/10) | As permissões entram em vigor sem chave de ativação. | O seed da V121 reproduz o acesso de antes, então quem está no grupo padrão não percebe a mudança. Uma chave obrigaria a manter as duas lógicas, por perfil e por grupo, enquanto existisse. |
| D18 (15/10) | Uma pessoa pode ter acessos individuais, além dos grupos dela. O acesso individual é um grupo de uma pessoa só, marcado por `grupos_usuarios.dados_pessoais_id`. | Soma pela mesma regra dos grupos (RP1). `/permissoes/me`, o hook, a guarda de tela e a futura checagem no backend não mudam. Seção 4.1. |
| D19 (15/10) | O acesso individual fica dentro do teto do perfil, como um grupo. **Substituída pela D22.** | — |
| D20 (15/10) | O acesso individual só soma; não retira o que um grupo dá. | Para tirar algo de uma pessoa, monta-se outro grupo sem aquilo e ela muda de grupo. |
| D21 (15/10) | O acesso individual é configurado pela aba Pessoas do grupo, numa página da pessoa que mostra o que já vem dos grupos. Ele vale mesmo para quem não está em nenhum grupo do perfil, e não tem data de validade. | Seção 9.5. A D2 passa a ser lida como "sem grupo nem acesso individual, sem acesso". |
| D22 (15/10) | O acesso individual pode liberar qualquer tela ou controle ativo do sistema, de qualquer perfil, inclusive as telas pessoais (Minhas turmas, Contracheque, as do responsável...). Os grupos normais continuam presos ao teto. | O grupo individual não tem teto: a RV3 vale só para grupos normais, e a consulta da seção 5 não filtra o teto dele. As telas pessoais abrem vazias para quem não é professor, aluno ou responsável. |
| D23 (15/10) | Situação familiar e atendimento psicológico também podem ser liberados no acesso individual, com o aviso "Dado sensível" na linha. | `ControlesSensiveis`, no código. A D9 continua: o ADMIN não os recebe pelo teto. |
| D24 (15/10) | Na página individual, a lista continua única e em ordem alfabética; o que é de fora do perfil leva a etiqueta "De outro perfil". **A ordem foi revista pela D34;** a etiqueta continua. | O catálogo traz `doPerfil` em telas e controles. |
| D25 (15/10) | O middleware passa a exigir só o login para as telas do catálogo; quem decide é a guarda de tela, pelas permissões. Rotas livres continuam presas ao perfil, e rota fora do `routesConfig` continua bloqueada. | Seção 9.3. Quem digita a URL de uma tela que não tem vê um carregamento e é redirecionado pela guarda. |
| D26 (15/10) | As áreas que o backend restringia por perfil (`/crm/**`, `/bolsas/**`, `/simulacoes/**`, `/documentos/**`, `/documentos-escolares/**`) aceitam "o perfil de antes OU uma das telas que as usam liberada". | Só libera: não é o bloqueio da F3. O portal do responsável e a configuração de bolsas continuam só por perfil. Seção 8.2. |
| D27 (15/10) | A lista de grupos ganha a aba "Por tela", só de consulta: escolhe-se uma tela e aparece quem a libera hoje, com grupos normais e acessos individuais de qualquer perfil numa lista só, identificados pelo chip "Grupo" ou "Individual". A consulta é da tela inteira, sem os controles. O filtro Situação (Ativos/Inativos) começa em Ativos. | `GET /grupos-usuarios/telas` e `GET /grupos-usuarios/por-tela?codigo=`. Mostra a concessão como está gravada, sem aplicar a RP1 inteira. Seção 9.5. |
| D33 (29/10) | Módulo e submódulo entram no catálogo numa tabela só, `modulos`, em que o submódulo é um módulo com `modulo_pai_id`. A tela aponta para o nível mais baixo (`telas.modulo_id`). Os códigos são as chaves do `RoutesModuleEnum` e do `RoutesSectionEnum`. | V124 e seção 6.5. O teste de consistência confere o módulo de cada tela contra o `routesConfig`. |
| D34 (29/10) | O módulo só organiza a tela de grupos. A aba Acessos, a página de acesso individual e a busca "Por tela" mostram as telas em Módulo › Submódulo, na ordem do menu, com liberar e retirar por módulo. Não há permissão por módulo, e o menu continua no `routesConfig` (D6). | Revê a D12 e a D24. Liberar continua sendo tela a tela. Seção 9.5. |
| D35 (29/10) | O DIRETOR segue a área própria que ganhou na main: perde a herança das telas do ADMIN, o teto passa a ser o que a main mostra a ele e a rota inicial vira `/`. O ADMIN não recebe as telas da Direção. | Substitui a D14 e revê o teto da D8. V125 e seções 6.1, 6.3 e 9.6. |
| D36 (04/11) | `GET /permissoes/me` traz, além dos códigos por perfil, os dados de cada tela liberada: código, nome, rota, `exibirMenu` e módulo. Continua uma chamada só no login e no F5 (D13), e o menu continua no `routesConfig` (D6). | Campo novo `telas`, um dicionário por código, que não muda o que já se lia na resposta. Seção 8.2. Por ora nenhuma tela do front usa esses dados (seção 9.1). |
| D37 (04/11) | O perfil FINANCEIRO, que veio da main, passa por grupos como os outros: tem grupo padrão ("Financeiro (padrão)") e o teto é o das rotas dele no `routesConfig`. | Sem isso ele faria login e não veria nada (D2). V126 e seções 6.1 e 9.7. |
| D38 (04/11) | O FINANCEIRO abre a lista e a ficha do aluno, só com dados cadastrais e responsáveis. Ocorrências e boletim somem por regra de perfil na tela, como a do calendário. | Os comentários da main prometem isso, mas ela não o pôs nessas rotas, e o middleware o redireciona. Diverge da main até corrigirem lá (seção 12, item 11). |
| D39 (04/11) | Estornar pagamento é o controle `PAGAMENTO.ESTORNAR`, só no teto do FINANCEIRO. Sem ele, o botão não aparece. Baixa e catálogo continuam valendo pela tela. | A main tirou o estorno da secretaria no backend, mas deixou o botão, que respondia 403. O backend segue por perfil (FINANCEIRO, DIRETOR, ADMIN) e aceita também quem ganhou o controle. |
| D40 (04/11) | A fila de aprovação de bolsa é também de DIRETOR e ADMIN, como a de preço. | Na main ela é só de SECRETARIO e FINANCEIRO, embora a V118 diga que "a direção abre a tela". Revê a D35 nesse ponto e diverge da main até corrigirem lá (seção 12, item 12). |
| D41 (04/11) | Conceder perfil a quem já tem login também vincula ao grupo padrão, a não ser que a pessoa já esteja em outro grupo normal daquele perfil. | O `concederPerfil`, da main, adicionava o perfil sem vincular. A exceção vem do `revogarPerfil`, também da main: quem perde o perfil continua nos grupos, e entrar no padrão ao voltar desfaria uma restrição (RP2). Seção 8.4. |
| D42 (04/11) | A regra "perfil OU tela" (D26) vale também para as áreas que a main trancou por perfil (`/produto/**`, `/dados-pessoais/**`) e para `/financeiro/**` e `/contratos/**`. | Sem isso, quem recebe a tela por acesso individual abre a página e toma 403. O estorno pede o controle, não a tela (D39). Seção 8.2. |
| D43 (16/11) | A tela de Usuários (`/usuarios`) entra no catálogo como `USUARIOS`, com cinco controles, e deixa de ser rota livre. Usuários é a visão por pessoa; Grupos, a visão por regra. A tela não cria pessoas nem logins, que continuam nascendo nas telas de cada área. Sai em fatias: lista e login primeiro, depois perfis e acesso efetivo, depois grupos e acessos individuais. | V127 e seções 6.1, 6.3, 8.7 e 9.8. A proposta completa tem as decisões U1 a U16 e as regras RU1 a RU10. |
| D44 (16/11) | A checagem no servidor é "perfil gestor OU controle", no molde do `PerfilOuTela`. ADMIN e DIRETOR passam pelo perfil, sempre. Qualquer outro perfil passa só pelo controle, e o código nunca testa "é secretaria". A tela e os controles de gestão ficam no `ControlesDeGestao`, e o acesso individual não os concede fora do teto do perfil (U14). | `/usuarios/**` exige a tela ou o perfil no `SecurityConfigurations`; cada ação confere o controle no `GestaoUsuariosService`. O cálculo (seção 5) também descarta gestão gravada num grupo individual fora do teto. |
| D45 (16/11) | Teto: ADMIN e DIRETOR com a tela e os cinco controles; SECRETARIO com a tela e `USUARIO.LOGIN.GERENCIAR`. Só o grupo padrão do DIRETOR recebe os itens. O da secretaria fica sem nada, e a escola libera num grupo dela se quiser. | É o primeiro caso em que o grupo padrão não recebe todo o teto do perfil (seção 10). |
| D46 (16/11) | Alcance (RU2): o ADMIN age sobre todos; o DIRETOR, sobre todos menos quem tem ADMIN; qualquer outro perfil com o controle, sobre quem não tem ADMIN nem DIRETOR. A secretaria, portanto, desativa aluno, responsável, professor, orientador e outro secretário, mas não a direção. Ninguém altera o próprio acesso (RU1). A escola nunca fica sem ADMIN ativo e verificado (RU7). | `AlcanceGestaoUsuarios`, uma regra só. Para dar a outro perfil um alcance diferente, muda-se só ela. |
| D47 (16/11) | O login desativado tem motivo: `SEM_PERFIL`, quando a pessoa ficou sem papel nenhum (desmatrícula, desligamento), e `ADMINISTRATIVA`, pela tela. A tela não reativa `SEM_PERFIL`: ele volta sozinho quando a pessoa recebe um perfil de novo. Uma rematrícula não desfaz a `ADMINISTRATIVA`. O link de verificação não religa um login desativado (F4). | Coluna `motivo_desativacao` (V127). Quem já estava verificado e desligado recebeu `SEM_PERFIL`. O DELETE de login saiu (U4). |
| D48 (16/11) | Link de senha único para definir (primeiro acesso, que também verifica) e redefinir. Vai sempre para o e-mail pessoal (`dados_pessoais.email`), com a escola dentro de um token assinado e um código de uso único no banco. Sem e-mail pessoal, a redefinição pela gestão é bloqueada. "Esqueci a senha" passa a funcionar e responde igual exista ou não o login (F5). | `LinkDeSenhaService`, `POST /login/esqueci-minha-senha`, `GET`/`POST /login/nova-senha` e a página pública `/nova-senha`. Substitui o reenvio do e-mail de verificação, que exigia a senha em texto puro. O token antigo fica só para o link de verificação. |
| D49 (16/11) | Conceder e remover perfil passa pelo Envers (F6), e `dados_autenticacao.dados_pessoais_id` é único (uma linha por pessoa com login). | V127: `dados_pessoais_perfis_AUD`, o UNIQUE e os tokens do Google como TEXT no `_AUD`. Se houver duplicata, a migration para com o id repetido na mensagem. |
| D50 (16/11) | A tela de Usuários concede e remove DIRETOR, ORIENTADOR e SECRETARIO, e o ADMIN para quem é ADMIN (U7, U13). Os outros perfis aparecem sem ação (RU6). Conceder põe a pessoa no grupo padrão só se ela não tiver nenhum grupo normal no perfil; quem volta ao perfil volta aos grupos de antes (RU3). Remover guarda os vínculos (RU4) e não tira o único perfil (RU5) nem o ADMIN do último administrador ativo (RU7). Perfil de funcionário não vai para quem só tem ESTUDANTE. | `PerfisUsuarioService` e `RegrasDePerfil`. Antes de confirmar, o diálogo mostra a prévia (`…/previa`): grupos que voltam ou o padrão, o que o perfil vai abrir com o dado sensível marcado, o que abre direto no servidor e, ao remover, se a pessoa é a última com o perfil (RU10). |
| D51 (16/11) | Conceder SECRETARIO cria o registro `secretarios` na mesma transação, e a tela nunca o apaga. A equipe e a distribuição da fila do CRM passam a ser quem tem o registro, o perfil e o login ativo (RU9). Ao remover, a prévia avisa quantos leads ativos estão com a pessoa. | `SecretarioRepository.findAtendentes`, usado pelo `ProcessoMatriculaService` no lugar do `findAll`. Os leads não são reatribuídos sozinhos. |
| D52 (16/11) | Acesso efetivo de outra pessoa (`USUARIO.ACESSOS.VER`): por perfil, cada tela e ação com a origem (grupo, acesso individual ou teto do ADMIN), os grupos inativos marcados, os grupos guardados de perfis que ela não tem mais e, à parte, o que o perfil abre direto no servidor. | `AcessoEfetivoCalculo`, com as regras do `PermissoesUsuarioService` (um teste confere que as duas contas batem). A lista do servidor é `AcessoDiretoDoPerfil`, espelho escrito à mão das regras por perfil do `SecurityConfigurations`: mudou lá, muda aqui. |
| D53 (26/11) | Uma ação só, "Redefinir senha", no lugar de "Reenviar verificação" e "Redefinir senha". O servidor escolhe o link pela situação, como o "Esqueci a senha": primeiro acesso (72 horas, também verifica) para quem não verificou e redefinição (1 hora) para quem já entra. As ações de login também ficam no menu de três pontinhos de cada linha da lista, com o mesmo `acoes` do detalhe. Quem tem `USUARIO.LOGIN.GERENCIAR` cadastra ou corrige o e-mail pessoal na página da pessoa, com as mesmas travas (RU1, alcance). É o mesmo campo do cadastro de origem, o login não muda e um link pendente deixa de valer. | O responsável não tem tela de origem com link, e o ADMIN e o diretor sem cadastro de área não têm tela nenhuma: sem isto, quem não tem e-mail pessoal nunca recebia o link. `POST …/login/reenviar-verificacao` saiu. `dados_pessoais.email` é único (V31): a tela recusa o e-mail de outra pessoa antes de gravar. |
| D54 (26/11) | A desativação vale na hora. O `SecurityFilter`, o `/login/atualizar-token` e o login pelo Google recusam o login desativado com 401 `LOGIN_DESATIVADO`, e o frontend encerra a sessão ao receber, com o aviso na tela de login. | Antes, o filtro só conferia `verificado`, e quem era desativado seguia usando o sistema até o token vencer (30 minutos), ou para sempre pelo refresh, que não conferia nada. O login pelo Google entrava mesmo desativado. |
| D55 (26/11) | Último acesso: gravado a cada login, por senha ou Google, e mostrado na lista (coluna), no detalhe e na exportação. A lista exporta em CSV todos os usuários do filtro aplicado, sem o e-mail pessoal. | Coluna `ultimo_acesso` (V128), fora do Envers: cada login geraria uma revisão. Quem não entrou desde a V128 aparece "Sem registro", por isso não há filtro "nunca entrou" por ora. O refresh não atualiza: conta o login, não a atividade. |
| D56 (26/11) | **O teto e o menu foram revistos pela D58.** A tela Escola (`/escola`) entra no catálogo como `ESCOLA`, sem controles: quem abre a tela altera o nome da escola e a cor do sistema. A cor é livre (#RRGGBB), com 9 sugestões de tons feitos à mão; cor clara demais para o texto branco dos botões é escurecida ao exibir, e a tela avisa. Teto: ADMIN e DIRETOR, e só o grupo padrão do DIRETOR a recebe. No menu, é item solto do ADMIN, no lugar de Configurações, que não tem página, e fica em Gestão Escolar no do DIRETOR. O módulo gravado é Gestão Escolar (seção 6.5). Todo usuário logado lê o nome e a cor. | V129. O nome e a cor escolhida (sem o ajuste) ficam em `public.escolas` (a cor entrou na `db/sistema/V2`), porque o seletor do login precisa da cor antes de saber o schema. `GET /escola/atual` vale para todo usuário logado. `PUT /escola/atual` vale pelo perfil (DIRETOR, ADMIN) ou pela tela (`PerfilOuTela`). O `AcessoDiretoDoPerfil` ganhou "Dados da escola". |
| D57 (26/11) | A lista de Usuários ganha o botão "Novo usuário", um menu com os perfis que têm tela de cadastro: Aluno, Professor e Secretário. Cada opção aparece só para quem abre a tela de cadastro dela, e o menu some se não houver nenhuma. A tela de Usuários continua sem criar pessoas (D43): a opção abre o cadastro da área com `?origem=usuarios`, e salvar ou cancelar volta para Usuários. O Aluno vem com o aviso de que o login dele nasce na matrícula, e o dos responsáveis ao salvar. Um rodapé explica que o responsável é cadastrado com o aluno e que Diretor e Orientação se dão a quem já tem login (D50). | Diretor, Orientação, Coordenação e RH não têm cadastro (os controllers estão comentados), e Financeiro e Administração também não. Só os destinos de uma lista fixa valem no `origem` ([origemDeNavegacao.ts](../frontend/src/utils/origemDeNavegacao.ts)), para o parâmetro não virar redirecionamento aberto. Aberto pela área, o cadastro volta para a lista dela, como antes. |

| D58 (01/12) | A tela Escola passa a ser só do ADMIN, e ganha a logomarca. O teto perde o DIRETOR, a tela sai de todo grupo que a tinha e nenhum acesso individual a dá (está no `ControlesDeGestao`, como a gestão de usuários, U14). A logomarca (PNG, JPG ou WebP, até 2 MB, tipo conferido pelo conteúdo; SVG fica de fora porque pode levar script) aparece na barra do topo e no menu do celular no lugar do logo Brain, com o nome da escola embaixo. Sem logomarca, aparece só o nome. | V130 e `db/sistema/V4` (`public.escolas.logo_chave`, a chave no S3). `PUT /escola/atual` e `PUT`/`DELETE /escola/atual/logo` exigem o perfil ADMIN no `SecurityConfigurations`; `GET /escola/atual` devolve `logoUrl`, um link temporário de 12 horas, e o frontend busca de novo a cada 6 horas. Revê a D56. O login e os documentos impressos continuam com a marca Brain. |
| D59 (01/12) | A página da pessoa em Usuários ganha a aba "Acessos individuais": o mesmo editor da página aberta pela aba Pessoas de um grupo, a partir da pessoa, um perfil por vez (os dela, menos o ADMIN). Vale `USUARIO.ACESSOS_INDIVIDUAIS.GERENCIAR`, RU1 e o alcance (D46); com bloqueio, a aba só explica. | `GET`/`PUT /usuarios/{id}/acessos-individuais?perfil=`, que delegam ao `GrupoUsuarioService` depois das travas da tela de Usuários. O detalhe ganhou `secoes.acessosIndividuais` e `acessosIndividuais` (perfis e bloqueio). O catálogo individual não lista mais o que só vem do teto e está fora dele (gestão de usuários, tela Escola). |
| D60 (01/12) | Só o ADMIN vê administradores na tela de Usuários. Para os outros (o diretor, a secretaria com a tela), quem tem o perfil ADMIN some da lista, da exportação e do filtro por perfil, e o endereço da página dele responde 404, e não 403, para não contar que ele é administrador. | `FiltrosUsuarios.de(filtro, ocultarAdministradores)` e `GestaoUsuariosService.buscar(id, quemVe)`, usado por detalhe, acesso efetivo, ações de login, perfis e acessos individuais. A tela de grupos não muda: o ADMIN não está em grupos. |

As D28–D32 foram usadas na branch `feature/permissoes-grupos-mult-perfis` (grupos de vários perfis), abandonada em 29/10. Os números ficaram sem uso para não confundir com ela.

## 3. Conceitos e regras

- **Tela:** página navegável do `routesConfig`. O código é a chave do `RoutesEnum` (ex.: `ALUNO_DETALHE`).
- **Controle:** capacidade dentro de uma tela: aba, seção, botão ou campo. O código segue o formato `DOMINIO.ACAO` (ex.: `FICHA_MEDICA.EDITAR`). Controle sem tela é um **controle de dado** e vale em qualquer tela que mostre aquele dado.
- **Rota livre:** rota fora do catálogo, guardada só pelo perfil: `/`, `/perfil`, `/admin`, `/grupos-usuarios` e `/sem-acesso`.
- **Grupo:** conjunto de telas e controles concedidos a pessoas de um mesmo perfil.
- **Grupo padrão:** existe um por perfil (exceto ADMIN) e recebe automaticamente as pessoas novas do perfil.

**RP1 — Permissão efetiva.** A pessoa tem uma tela (ou um controle) num perfil quando todas estas condições valem:

- algum grupo **ativo** dela, daquele perfil, concede o item;
- ela **ainda tem** o perfil;
- o item está **ativo** e dentro do **teto** do perfil.

As duas últimas condições são checadas na própria consulta (seção 5). Por isso, tirar um perfil da pessoa ou tirar um item do teto já revoga o acesso, sem precisar limpar vínculos.

**RP2 — Grupos só liberam.** O acesso é a união de todos os grupos da pessoa; nenhum grupo bloqueia nada. Para restringir alguém, tire a pessoa do grupo amplo e coloque-a num grupo menor.

**RP3 — Controles são positivos.** Os códigos são sempre `VER`, `EDITAR`, `REGISTRAR` etc., nunca `ESCONDER_X`. Quem não tem o controle não pode.

**RP4 — ADMIN é superusuário do próprio teto.** Recebe, sem grupo, tudo o que está no teto do perfil ADMIN, que reproduz o que ele vê hoje. Não recebe o que está fora desse teto:

- situação familiar e atendimento psicológico, que são só do ORIENTADOR (dados de saúde de menores, exclusivos da orientação no código atual);
- telas de outros perfis, como o calendário e as telas da secretaria.

Se um dia o ADMIN precisar de um desses itens, a mudança é uma migration no teto, e não uma exceção no código.

**RP5 — Frontend por perfil ativo, backend pela união.** O frontend usa as permissões do perfil ativo. O backend não sabe qual é o perfil ativo e usa a união de todos os perfis da pessoa, o que é legítimo, porque ela tem todos eles.

**RP6 — O teto vem do código.** Nenhuma escola concede um item fora do teto. Por exemplo, o teto de atendimento psicológico é ORIENTADOR, então nenhum grupo de secretaria pode recebê-lo.

**RP7 — O que não é permissão.** Estas regras continuam no código, decididas pelo perfil ou pelo dono do dado:

- **Variantes da mesma tela por perfil:** o dashboard em `/`, a fila de atendimento em `/comunicacao`, as páginas do aluno e do professor em `/materiais-complementares`, o seletor de aluno do responsável.
- **Regras de dono:**
  - secretaria e orientação gerenciam só os comunicados que publicaram;
  - o responsável vê só os filhos.
- **Regras de domínio por perfil:**
  - a secretaria não cria nem edita evento de avaliação;
  - a categoria "Atualização RH" fica escondida da secretaria;
  - quem conversa com quem (`ConversaPermissoes`);
  - o teto de bolsa (`BolsaTetoService`);
  - os comunicados visíveis para a gestão (`ComunicadoService.PERFIS_GESTAO`).

O critério: vira controle aquilo que a escola pode querer dar a algumas pessoas de um perfil e não a outras do mesmo perfil.

## 4. Modelo de dados

```mermaid
erDiagram
    perfis ||--o{ dados_pessoais_perfis : ""
    dados_pessoais ||--o{ dados_pessoais_perfis : ""
    perfis ||--o{ telas_perfis : "teto"
    telas ||--o{ telas_perfis : ""
    perfis ||--o{ controles_perfis : "teto"
    controles ||--o{ controles_perfis : ""
    telas |o--o{ controles : "agrupa"
    perfis ||--o{ grupos_usuarios : ""
    grupos_usuarios ||--o{ grupos_usuarios_telas : ""
    telas ||--o{ grupos_usuarios_telas : ""
    grupos_usuarios ||--o{ grupos_usuarios_controles : ""
    controles ||--o{ grupos_usuarios_controles : ""
    grupos_usuarios ||--o{ dados_pessoais_grupos_usuarios : "membros"
    dados_pessoais ||--o{ dados_pessoais_grupos_usuarios : ""
    dados_pessoais |o--o{ grupos_usuarios : "individual"
    modulos |o--o{ telas : "agrupa"
    modulos |o--o{ modulos : "submódulo"
```

| Tabela | Dono | Papel |
|---|---|---|
| `telas` | código (migration) | Catálogo de telas. `codigo` é único e igual à chave do `RoutesEnum`. `modulo_id` aponta para o nível mais baixo do menu a que a tela pertence (D33). |
| `modulos` | código | Módulos do menu e, com `modulo_pai_id`, os submódulos (os setores de Cadastros). `codigo` é a chave do `RoutesModuleEnum` ou do `RoutesSectionEnum`. Só organiza a tela de grupos (D34). |
| `telas_perfis` | código | Teto: perfis que podem receber a tela. O ADMIN recebe exatamente as linhas do perfil ADMIN. Tela sem nenhuma linha aqui não é de ninguém. |
| `controles` | código | Catálogo de controles. `tela_id` nulo indica controle de dado. |
| `controles_perfis` | código | Teto do controle. |
| `grupos_usuarios` | escola | Grupo de um perfil. A coluna `padrao` marca o grupo padrão; `dados_pessoais_id`, quando preenchida, marca o grupo individual daquela pessoa (seção 4.1). |
| `grupos_usuarios_telas` | escola | Telas concedidas ao grupo. |
| `grupos_usuarios_controles` | escola | Controles concedidos ao grupo. |
| `dados_pessoais_grupos_usuarios` | escola | Pessoas do grupo. |

- **Onde ficam as tabelas.** Todas as tabelas novas ficam no schema de cada escola (`db/migration`), como o resto do sistema. O catálogo sai igual em todas as escolas porque vem da mesma migration; os grupos são de cada escola.
- **Por que `dados_pessoais`.** O vínculo pessoa↔grupo usa `dados_pessoais`, assim como `dados_pessoais_perfis`. É esse o id que o sistema usa como "usuário" (`criado_por`, Envers e `dadosPessoaisId` no JWT).
- **Auditoria.** As quatro colunas de auditoria seguem a `EntidadeBase`. Os grupos e os três vínculos são `@Audited` e têm tabela `_AUD`. Como `store_data_at_delete=true`, o Envers guarda quem tirou o acesso de quem. O catálogo não é auditado, porque só muda por migration.
- **Chaves dos vínculos.** Os vínculos têm `id` próprio, porque precisam das colunas de auditoria e por isso são entidades. Além dele, cada par tem uma chave única (UK).

**Validações no serviço** (o banco não consegue expressar todas):

- **RV1:** o nome do grupo é único por perfil. Já existe uma UK, mas o serviço devolve um erro amigável.
- **RV2:** o perfil do grupo não muda depois de criado. Não existe grupo de ADMIN.
- **RV3:** toda tela e todo controle concedido está dentro do teto do perfil do grupo.
- **RV4:** um controle que pertence a uma tela só pode ser concedido se essa tela também estiver concedida no mesmo grupo.
- **RV5:** as dependências declaradas (seção 6.4) são obrigatórias. Salvar sem elas devolve 422 com a lista do que falta.
- **RV6:** só entra no grupo quem tem o perfil do grupo.
- **RV7:** o grupo padrão não pode ser excluído nem desativado, e não perde a marcação de padrão. Nenhum endpoint cria grupo padrão.
- **RV8:** excluir um grupo remove os vínculos pelo JPA, e não por cascade no banco, para que o Envers registre a remoção.

### 4.1 Acessos individuais (D18–D21)

O acesso individual de uma pessoa num perfil é um grupo comum, com `dados_pessoais_id` apontando para ela. Ela também entra como membro dele, então as consultas da seção 5 já o somam aos grupos dela, sem nenhuma mudança. Uma coluna vazia é um grupo normal.

- **RV9:** cada pessoa tem no máximo um grupo individual por perfil (UK `perfil_id, dados_pessoais_id`).
  - Ele é criado no primeiro acesso individual dado e apagado (pelo JPA, como na RV8) quando fica sem nenhum acesso.
  - O nome é gerado ("Individual: Ana Souza (42)"); o id desempata pessoas com o mesmo nome, porque a UK de nome por perfil continua valendo.
  - Os endpoints de grupo normal não o enxergam: o id dele responde 404, ele não aparece na lista, não é duplicado e não recebe outros membros.
- **RV2 e RV6 valem para ele:** não há acesso individual de ADMIN, e só recebe quem tem o perfil.
- **A RV3 não vale (D22):** o limite é o catálogo inteiro (`CatalogoPermissaoService.todos()`), e não o teto do perfil. Código que não existe ou está inativo é recusado.
- **RV4 e RV5 valem dentro do próprio conjunto individual**, mesmo que um grupo da pessoa já dê o item exigido. Exemplo: liberar individualmente "Ver ficha médica" guarda também a tela "Detalhe do aluno" no grupo individual, ainda que o grupo dela já tenha essa tela. Assim o acesso individual continua funcionando se o grupo mudar depois. Para a pessoa, essa dependência não é um acesso a mais, e a tela e o contador não a contam.
- **Sem `ON DELETE CASCADE`** na chave para `dados_pessoais`, como nos vínculos da V121. O sistema não apaga pessoas.

## 5. Permissão efetiva

São duas consultas por pessoa: uma para telas e outra para controles.

- Elas rodam sob demanda e o resultado é guardado durante a requisição.
- Não há cache entre requisições na v1. Assim, uma mudança num grupo vale já na próxima chamada, e não existe chave de cache que possa misturar dados de escolas diferentes.

```sql
-- Telas. A consulta de controles é igual, trocando telas, telas_perfis e grupos_usuarios_telas.
SELECT DISTINCT p.nome AS perfil, t.codigo
FROM dados_pessoais_grupos_usuarios m
JOIN grupos_usuarios g         ON g.id = m.grupo_usuario_id AND g.ativo = TRUE
JOIN dados_pessoais_perfis dpp ON dpp.dados_pessoais_id = m.dados_pessoais_id
                              AND dpp.perfil_id = g.perfil_id      -- ainda tem o perfil
JOIN perfis p                  ON p.id = g.perfil_id
JOIN grupos_usuarios_telas gt  ON gt.grupo_usuario_id = g.id
JOIN telas t                   ON t.id = gt.tela_id AND t.ativo = TRUE
WHERE m.dados_pessoais_id = :dadosPessoaisId
  AND (g.dados_pessoais_id IS NOT NULL                             -- individual: sem teto (D22)
       OR EXISTS (SELECT 1 FROM telas_perfis tp
                  WHERE tp.tela_id = t.id AND tp.perfil_id = g.perfil_id));  -- dentro do teto
```

O grupo individual (seção 4.1) entra nessa consulta como qualquer outro grupo da pessoa.

Para o perfil ADMIN, a consulta é só o teto, sem grupo (RP4). Ela vale para quem tem o perfil ADMIN:

```sql
SELECT t.codigo
FROM telas t
JOIN telas_perfis tp ON tp.tela_id = t.id
JOIN perfis p        ON p.id = tp.perfil_id AND p.nome = 'ADMIN'
WHERE t.ativo = TRUE;
```

## 6. Catálogo inicial

O catálogo foi gerado a partir do `routesConfig.tsx`: 84 entradas, 64 rotas distintas e 57 telas no catálogo. O merge da main de 29/10 trouxe mais 7 telas e a área própria do diretor (V125, D35). O de 04/11 trouxe mais 3 e o perfil FINANCEIRO (V126, D37). A tela de Usuários entrou na V127 (D43), a tela Escola na V129 (D56), e hoje são 69 telas. As tabelas abaixo mostram o estado atual.

### 6.1 Telas por perfil

Em cada perfil, a lista abaixo é ao mesmo tempo o teto e o conteúdo do grupo padrão. Para o ADMIN, é o que ele recebe direto, sem grupo. A exceção é `USUARIOS` no teto da secretaria, que não vem no grupo padrão dela (D45).

| Perfil | Telas |
|---|---|
| ADMIN (47) | As 31 telas de cadastro listadas abaixo, mais `USUARIOS`, `ESCOLA`, `ALUNO_CADASTRO`, `ALUNO_DETALHE`, `AULAS_DETALHE`, `AULA_CADASTRO`, `AVALIACOES`, `AVALIACAO_DETALHE`, `AVALIACAO_TURMA_NOTAS`, `DIARIO`, `COMUNICADOS`, `COMUNICADOS_CADASTRO`, `COMUNICACAO`, `RELATORIOS` e as filas `SECRETARIA_APROVACAO_BOLSA` e `SECRETARIA_APROVACAO_PRECO` |
| DIRETOR (47) | As 31 telas de cadastro, mais `USUARIOS`, `ALUNO_CADASTRO`, `ALUNO_DETALHE`, `AULAS_DETALHE`, `AULA_CADASTRO`, `CALENDARIO`, `COMUNICADOS`, `COMUNICADOS_CADASTRO`, `COMUNICACAO`, as filas `SECRETARIA_APROVACAO_BOLSA` e `SECRETARIA_APROVACAO_PRECO` e a área da Direção: `GESTAO_PROFESSORES`, `GESTAO_PROFESSOR_DETALHE`, `GESTAO_ANO_LETIVO`, `ESCOLA` e `RELATORIO_ACOMPANHAMENTO_TURMA` |
| PROFESSOR (14) | `ALUNO_DETALHE`, `MINHAS_TURMAS`, `MINHAS_TURMAS_DETALHE`, `AULAS_DETALHE`, `AULA_CADASTRO`, `AVALIACOES`, `AVALIACAO_DETALHE`, `AVALIACAO_TURMA_NOTAS`, `DIARIO`, `CONTRACHEQUE`, `CALENDARIO`, `COMUNICADOS`, `COMUNICACAO`, `MATERIAIS_COMPLEMENTARES` |
| SECRETARIO (14 + 1) | No teto, também `USUARIOS`, que não vem no grupo padrão (D45). `ALUNO_CADASTRO`, `ALUNO_DETALHE`, `SECRETARIA_MATRICULAS`, `SECRETARIA_CRM`, `SECRETARIA_FINANCEIRO`, `SECRETARIA_CATALOGO`, `SECRETARIA_APROVACAO_BOLSA`, `SECRETARIA_DOCUMENTOS`, `SECRETARIA_ENTURMACAO`, `SECRETARIA_TURMA_GERENCIAR`, `CALENDARIO`, `COMUNICADOS`, `COMUNICADOS_CADASTRO`, `COMUNICACAO` |
| FINANCEIRO (6) | `SECRETARIA_FINANCEIRO`, `SECRETARIA_CATALOGO`, `SECRETARIA_APROVACAO_BOLSA`, `SECRETARIA_APROVACAO_PRECO`, `ALUNO_LISTA`, `ALUNO_DETALHE` |
| ORIENTADOR (6) | `ALUNO_DETALHE`, `ORIENTACAO_ALUNOS`, `CALENDARIO`, `COMUNICADOS`, `COMUNICADOS_CADASTRO`, `COMUNICACAO` |
| ESTUDANTE (6) | `ALUNO_AULA`, `CALENDARIO`, `COMUNICADOS`, `COMUNICACAO`, `MATERIAIS_COMPLEMENTARES`, `RELATORIOS` |
| RESPONSAVEL (9) | `OCORRENCIAS`, `FICHA_MEDICA_RESPONSAVEL`, `DOCUMENTOS_RESPONSAVEL`, `FINANCEIRO`, `CALENDARIO`, `COMUNICADOS`, `COMUNICACAO`, `MATERIAIS_COMPLEMENTARES`, `RELATORIOS` |
| COORDENADOR, RECURSOS_HUMANOS | Nenhuma hoje. O grupo padrão nasce vazio. |

Até 29/10, o DIRETOR tinha o mesmo teto do ADMIN, porque desde `f2c7c91` o front mostrava a ele as telas do ADMIN (D8). A main deu ao diretor área própria, e a V125 trocou o teto dele pelo que a main mostra a ele (D35). As telas da Direção não são do ADMIN, como na main.

**Telas de cadastro, só de ADMIN e DIRETOR (31):** listas e cadastros de:

- professor e secretário (`SECRETARIO_LISTA` e `SECRETARIO_CADASTRO`, da main);
- aluno (`ALUNO_LISTA`, que também é do FINANCEIRO, D38);
- turma, incluindo vincular alunos e definir horários;
- grade curricular, grupo de disciplina, disciplina e série;
- aula (`AULA_LISTA`) e horário;
- nota e tarefa;
- alerta;
- ficha médica (`FICHA_MEDICA_LISTA`);
- planejamento anual;
- unidade.

Assim as escritas desses cadastros têm um código para checar (seção 8.3), e outro perfil pode ganhá-las depois só com uma migration.

### 6.2 Fora do catálogo

- **Rotas livres**, guardadas só pelo `roles`:
  - `HOME` (`/`), `PERFIL` (`/perfil`) e `HOME_ADMIN` (`/admin`, só do ADMIN desde que o diretor ganhou o painel dele em `/`);
  - as novas `GRUPOS_USUARIOS` (`/grupos-usuarios`), para ADMIN e DIRETOR, e `SEM_ACESSO` (`/sem-acesso`), para todos.
- **Entradas do `routesConfig` sem página:** `/configuracoes`, `/ficha-medica/cadastro` e `/dashAluno/inicio`. Desde a V129, `/configuracoes` saiu do menu do topo do ADMIN, onde entrou a tela Escola (D56), mas continua como destino do item Configurações do menu do avatar. No frontend também são livres, para o menu e a guarda as tratarem como antes.
- **Páginas sem entrada no `routesConfig`:** `/minhas-aulas`, `/alerta/detalhamento` e `/ficha-medica/[dadosPessoaisId]`. O middleware já as bloqueia para todos.

### 6.3 Controles

Entram só as diferenças que já existem hoje entre perfis dentro de uma mesma tela. Isso inclui as ações que o front libera só para o ADMIN: como o DIRETOR passa a dividir essas ações com ele (D8), elas deixam de ser um teste de perfil e viram controles.

| Código | Tela | Teto (= grupo padrão) | Frontend | Backend |
|---|---|---|---|---|
| `ALUNO.DADOS_PESSOAIS.VER` | — (dado) | SECRETARIO, ORIENTADOR, ADMIN, DIRETOR, FINANCEIRO | Seções "Dados cadastrais" e "Responsáveis" do detalhe do aluno | Campos `Administrativo` de `GET /aluno/{id}` (hoje decididos por perfil em `AlunoViews`) |
| `ALUNO.EDITAR` | — (lista e detalhe) | ADMIN, DIRETOR | Botões "Novo" (lista) e "Editar" (lista e detalhe), que levam a `ALUNO_CADASTRO` | — (a escrita é checada pela tela `ALUNO_CADASTRO`) |
| `ALUNO.EXCLUIR` | `ALUNO_LISTA` | ADMIN, DIRETOR | Botão "Excluir" da lista | `DELETE /aluno/{id}`, que não existe hoje ⚠️ |
| `ALUNO.MATRICULA.ALTERAR` | `ALUNO_DETALHE` | ADMIN | Botões "Matricular" e "Desmatricular" do detalhe | `POST /aluno/matricular/{id}` e `…/desmatricular/{id}`, junto com a tela `SECRETARIA_MATRICULAS` (seção 8.3) |
| `COMUNICADO.GERENCIAR_TODOS` | `COMUNICADOS` | ADMIN, DIRETOR | Editar e remover comunicados de outros autores | `ComunicadoService.verificarPermissaoDeEdicao`, que hoje testa `isAdmin` |
| `FICHA_MEDICA.VER` | `ALUNO_DETALHE` | SECRETARIO, ORIENTADOR, ADMIN, DIRETOR | Aba e resumo da ficha médica | `GET /aluno/{id}/ficha-medica` |
| `FICHA_MEDICA.EDITAR` | `ALUNO_DETALHE` | SECRETARIO, ORIENTADOR, ADMIN | Edição, laudos e medicações | `PUT /aluno/{id}/ficha-medica`, `POST`/`DELETE …/laudos`, `POST`/`PUT`/`DELETE …/medicacoes` |
| `SITUACAO_FAMILIAR.VER` | `ALUNO_DETALHE` | ORIENTADOR | Aba | `GET /aluno/{id}/situacao-familiar` |
| `SITUACAO_FAMILIAR.EDITAR` | `ALUNO_DETALHE` | ORIENTADOR | Edição | `PUT /aluno/{id}/situacao-familiar` |
| `ATENDIMENTO_PSICOLOGICO.VER` | `ALUNO_DETALHE` | ORIENTADOR | Aba | `GET /aluno/{id}/atendimentos-psicologicos` |
| `ATENDIMENTO_PSICOLOGICO.REGISTRAR` | `ALUNO_DETALHE` | ORIENTADOR | Registrar atendimento (só acrescenta) | `POST /aluno/{id}/atendimentos-psicologicos` |
| `ALUNO.PRODUTOS.VER` | `ALUNO_DETALHE` | SECRETARIO, ADMIN | Aba "Produtos e contratos" | `GET /produto/alunos/{alunoId}` |
| `EVENTO.GERENCIAR` | `CALENDARIO` | PROFESSOR, SECRETARIO, DIRETOR, ESTUDANTE ⚠️ | Botão "Novo evento" e edição. Secretaria e diretor só criam eventos institucionais, por regra de perfil na tela (seção 9.4) | Escritas em `/evento` |
| `MATERIAL_COMPLEMENTAR.PUBLICAR` | `MATERIAIS_COMPLEMENTARES` | PROFESSOR | Publicar e remover, na página do professor | `POST`/`DELETE /material-complementar` |
| `FICHA_MEDICA.INCLUIR` | `FICHA_MEDICA_RESPONSAVEL` | RESPONSAVEL | Incluir medicação e laudo (`usePermissoes().incluirNaFichaMedica`) | Inclusões em `/portal-responsavel/aluno/{alunoId}/ficha-medica/laudos` e `…/medicacoes` |
| `GRUPO_USUARIO.HISTORICO.VER` | — (tela de grupos, fora do catálogo) | ADMIN, DIRETOR | Botão "Histórico" no detalhe do grupo (V123) | `GET /grupos-usuarios/{id}/historico` |
| `PAGAMENTO.ESTORNAR` | `SECRETARIA_FINANCEIRO` | FINANCEIRO | Botão "Estornar" no carnê do aluno | `POST /financeiro/pagamentos/{id}/estorno`: por perfil (FINANCEIRO, DIRETOR, ADMIN) ou pelo controle (D39) |
| `USUARIO.LOGIN.GERENCIAR` | `USUARIOS` | ADMIN, DIRETOR, SECRETARIO (padrão: só DIRETOR, D45) | Desativar e reativar, redefinir senha e corrigir o e-mail pessoal (D53) | `POST /usuarios/{id}/login/*` e `PUT /usuarios/{id}/email-pessoal`: ADMIN e DIRETOR pelo perfil, os outros pelo controle (D44) |
| `USUARIO.ACESSOS.VER` | `USUARIOS` | ADMIN, DIRETOR | Grupos e acesso efetivo da pessoa (fatia 2) | — (fatia 2) |
| `USUARIO.GRUPOS.GERENCIAR` | `USUARIOS` | ADMIN, DIRETOR | Pôr e tirar a pessoa de grupos (fatia 3) | — (fatia 3) |
| `USUARIO.PERFIS.GERENCIAR` | `USUARIOS` | ADMIN, DIRETOR | Conceder e remover DIRETOR, ORIENTADOR e SECRETARIO (fatia 2) | — (fatia 2) |
| `USUARIO.ACESSOS_INDIVIDUAIS.GERENCIAR` | `USUARIOS` | ADMIN, DIRETOR | Editor de acessos individuais na página da pessoa (fatia 3) | — (fatia 3) |

⚠️ Ver a seção 12.

Situação familiar e atendimento psicológico ficam fora do teto de ADMIN e DIRETOR (D9). No total são 22 controles. O ADMIN recebe 14 deles (o de histórico veio na V123, e os cinco de Usuários na V127). O diretor também recebia 9 até a V125. Hoje recebe 7: ganhou `EVENTO.GERENCIAR` e perdeu `FICHA_MEDICA.EDITAR`, `ALUNO.PRODUTOS.VER` e `ALUNO.MATRICULA.ALTERAR`, como na main, onde ele vê a ficha sem editar, não vê produtos e não tem os botões de matrícula do detalhe (D35).

### 6.4 Dependências

As dependências ficam declaradas no código (`DependenciasPermissao`). O endpoint de catálogo as devolve para que a tela de grupos marque os itens juntos, e o serviço as exige ao salvar (RV5).

| Item | Exige | Por quê |
|---|---|---|
| `ALUNO_CADASTRO` | `ALUNO.DADOS_PESSOAIS.VER` | O formulário de edição carrega o aluno por `GET /aluno/{id}`. Sem o controle, ele abriria com CPF, RG, endereço e responsáveis vazios. |
| `ALUNO.EDITAR` | `ALUNO_CADASTRO` | Os botões levam à tela de cadastro. |
| `ATENDIMENTO_PSICOLOGICO.VER` | `FICHA_MEDICA.VER` | A aba de atendimento carrega os laudos da ficha médica (no popup de vínculo). |
| `FICHA_MEDICA.EDITAR` | `FICHA_MEDICA.VER` | — |
| `SITUACAO_FAMILIAR.EDITAR` | `SITUACAO_FAMILIAR.VER` | — |
| `ATENDIMENTO_PSICOLOGICO.REGISTRAR` | `ATENDIMENTO_PSICOLOGICO.VER` | — |
| `USUARIO.GRUPOS.GERENCIAR` | `USUARIO.ACESSOS.VER` | Edita o que a seção de acessos da pessoa mostra. |
| `USUARIO.ACESSOS_INDIVIDUAIS.GERENCIAR` | `USUARIO.ACESSOS.VER` | O mesmo. |

### 6.5 Módulos e submódulos (V124, D33)

Os módulos são os do menu (`RoutesModuleEnum`, `MODULE_CONFIG`). Os submódulos são os setores que a main criou dentro de Cadastros (`RoutesSectionEnum`, `SECTION_CONFIG`). No banco ficam numa tabela só, `modulos`, e o submódulo é o módulo que tem `modulo_pai_id`. A tela aponta para o nível mais baixo.

| Módulo | Submódulo | Telas |
|---|---|---|
| Cadastros | Pessoas | Professores, secretários, alunos e fichas médicas, com os cadastros e o detalhe do aluno (8) |
| Cadastros | Estrutura Escolar | Turmas (com vincular alunos e definir horários), séries, horários e unidades (10) |
| Cadastros | Currículo | Grades curriculares, grupos de disciplina, disciplinas e planejamentos anuais (8) |
| Cadastros | Pedagógico | Aulas, notas, tarefas e alertas, com os cadastros (8) |
| Rotinas Acadêmicas | — | `CALENDARIO` |
| Gestão Escolar | — | `GESTAO_PROFESSORES`, `GESTAO_PROFESSOR_DETALHE`, `GESTAO_ANO_LETIVO`, `ESCOLA` |
| Relatórios | — | `RELATORIO_ACOMPANHAMENTO_TURMA` |
| (sem módulo) | — | As outras 28: itens soltos no menu e as páginas internas deles |

**Regra de atribuição.**

- Tela que está no menu: fica no módulo da entrada dela no `routesConfig`, e no setor quando o módulo tem setores.
- Página interna: fica no módulo da lista de onde se chega a ela, pela mesma regra do breadcrumb (`findListSibling`: mesmo primeiro segmento da rota), desde que algum perfil tenha as duas. Por isso o cadastro e o detalhe do aluno ficam em Pessoas, e `/aluno/aula`, que só o estudante abre, fica sem módulo.

**Um módulo por tela.** O calendário é item solto no menu dos outros perfis e fica em Rotinas Acadêmicas no do diretor. Vale o do menu que tem módulo. A tela Escola segue a mesma regra: é solta no menu do ADMIN e fica em Gestão Escolar no do diretor (D56). Se duas entradas da mesma rota estiverem em módulos diferentes, o teste de consistência quebra e obriga a escolher.

**Ordem.** A dos módulos é a do menu do diretor (Cadastros, Rotinas Acadêmicas, Gestão Escolar, Relatórios), que o `getMenuModules` monta pela ordem do `ROUTES`. A dos setores é a do `SECTION_CONFIG`.

## 7. Migration

O arquivo é `V121__create-tables-permissoes.sql`. Nasceu como V111 e foi renumerado duas vezes: para V117 no merge da main de 29/10 e para V121 no de 04/11, porque a main criou as mesmas versões nesse meio-tempo. O mesmo aconteceu com as outras migrations desta branch. O conteúdo dos arquivos não mudou, então o checksum é o mesmo, e as citações dentro deles continuam com o número antigo. Um banco que rodou as versões antigas precisa só renumerar o `flyway_schema_history` e aplicar as migrations da main (seções 7.2 e 7.3).

A migration foi validada assim:

- **Bancos:** rodou em H2 2.4 (`MODE=PostgreSQL`, com o domínio `timestamptz` do `V63__h2-only.sql` dos testes) e em PostgreSQL 15. Nos dois, as tabelas de que ela depende (`perfis`, `dados_pessoais` etc.) foram recriadas numa versão mínima.
- **Contagens:** 57 telas, 128 linhas de teto de tela, 15 controles, 32 linhas de teto de controle e 8 grupos padrão (nenhum para ADMIN).
- **Consultas da seção 5:**
  - uma pessoa PROFESSOR + RESPONSAVEL recebe 14 + 9 telas;
  - o ADMIN, como superusuário, recebe 41 telas e 8 controles, sem situação familiar nem atendimento psicológico;
  - um DIRETOR recebe as mesmas 41 telas e 8 controles pelo grupo "Diretoria (padrão)".
- **Consistência:** os tetos de ADMIN e DIRETOR são idênticos; todo perfil no teto de um controle com tela está no teto dessa tela; nenhuma tela ficou sem teto.

<details>
<summary>SQL completo</summary>

```sql
-- Permissões configuráveis por grupo de usuários. Spec: docs/permissoes.md
--
-- Catálogo (telas, controles e o teto por perfil) pertence ao código e só muda
-- por migration. Grupos, acessos dos grupos e membros pertencem a cada escola.
--
-- ADMIN não passa por grupos: recebe o teto inteiro do perfil ADMIN, que
-- reproduz o que ele vê hoje. Os demais perfis ganham um grupo padrão com tudo
-- o que já acessam, e cada pessoa entra no grupo padrão de cada perfil que tem:
-- o sistema continua se comportando exatamente como antes. Linhas criadas aqui
-- ficam com criado_por NULL (sistema) e sem revisão no Envers; o histórico
-- começa na primeira alteração pela tela.

-- ── Catálogo ──────────────────────────────────────────────────────────────

-- codigo = chave do RoutesEnum no frontend. Front, back e seed se referem à
-- tela pelo código, nunca pelo id nem pela rota.
CREATE TABLE telas (
    id BIGSERIAL NOT NULL PRIMARY KEY,
    codigo VARCHAR(80) NOT NULL,
    nome VARCHAR(120) NOT NULL,
    rota VARCHAR(200) NOT NULL,
    -- Informativo: o menu continua montado pelo routesConfig. Aqui só separa,
    -- na tela de grupos, as telas de menu das páginas internas.
    exibir_menu BOOLEAN NOT NULL DEFAULT FALSE,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    criado_em TIMESTAMPTZ,
    criado_por BIGINT,
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    atualizado_por BIGINT,
    CONSTRAINT uk_telas_codigo UNIQUE (codigo)
);

-- Teto: a quais perfis a tela PODE ser concedida. Tela sem linha aqui não é de
-- ninguém. Um grupo nunca concede tela fora do teto do seu perfil, e o ADMIN
-- recebe exatamente o teto do perfil ADMIN.
CREATE TABLE telas_perfis (
    tela_id BIGINT NOT NULL,
    perfil_id BIGINT NOT NULL,
    PRIMARY KEY (tela_id, perfil_id),
    CONSTRAINT fk_telas_perfis_tela FOREIGN KEY (tela_id) REFERENCES telas(id),
    CONSTRAINT fk_telas_perfis_perfil FOREIGN KEY (perfil_id) REFERENCES perfis(id)
);

-- Capacidade dentro de uma tela (aba, seção, botão, campo). codigo no formato
-- DOMINIO.ACAO, sempre positivo (VER, EDITAR), nunca ESCONDER_X.
-- tela_id NULL = controle de dado, que vale em qualquer tela que mostre o dado
-- (o backend não sabe de qual tela veio a requisição).
CREATE TABLE controles (
    id BIGSERIAL NOT NULL PRIMARY KEY,
    tela_id BIGINT,
    codigo VARCHAR(100) NOT NULL,
    nome VARCHAR(120) NOT NULL,
    descricao VARCHAR(255),
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    criado_em TIMESTAMPTZ,
    criado_por BIGINT,
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    atualizado_por BIGINT,
    CONSTRAINT uk_controles_codigo UNIQUE (codigo),
    CONSTRAINT fk_controles_tela FOREIGN KEY (tela_id) REFERENCES telas(id)
);

CREATE TABLE controles_perfis (
    controle_id BIGINT NOT NULL,
    perfil_id BIGINT NOT NULL,
    PRIMARY KEY (controle_id, perfil_id),
    CONSTRAINT fk_controles_perfis_controle FOREIGN KEY (controle_id) REFERENCES controles(id),
    CONSTRAINT fk_controles_perfis_perfil FOREIGN KEY (perfil_id) REFERENCES perfis(id)
);

-- ── Grupos ────────────────────────────────────────────────────────────────

-- O perfil do grupo não muda depois de criado: acessos e membros dependem dele.
-- padrao = grupo de referência do perfil, criado aqui com todas as pessoas do
-- perfil; não pode ser excluído nem desativado. Exatamente um por perfil,
-- garantido aqui e no serviço (não há endpoint que crie grupo padrão). Pessoas
-- cadastradas depois ainda não entram sozinhas (docs/permissoes.md, seção 8.4).
CREATE TABLE grupos_usuarios (
    id BIGSERIAL NOT NULL PRIMARY KEY,
    perfil_id BIGINT NOT NULL,
    nome VARCHAR(100) NOT NULL,
    descricao VARCHAR(255),
    padrao BOOLEAN NOT NULL DEFAULT FALSE,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    criado_em TIMESTAMPTZ,
    criado_por BIGINT,
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    atualizado_por BIGINT,
    CONSTRAINT uk_grupos_usuarios_perfil_nome UNIQUE (perfil_id, nome),
    CONSTRAINT fk_grupos_usuarios_perfil FOREIGN KEY (perfil_id) REFERENCES perfis(id)
);

-- Vínculos sem ON DELETE CASCADE do lado do grupo: o serviço remove pelo JPA,
-- para o Envers registrar quem tirou o acesso de quem.
CREATE TABLE grupos_usuarios_telas (
    id BIGSERIAL NOT NULL PRIMARY KEY,
    grupo_usuario_id BIGINT NOT NULL,
    tela_id BIGINT NOT NULL,
    criado_em TIMESTAMPTZ,
    criado_por BIGINT,
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    atualizado_por BIGINT,
    CONSTRAINT uk_grupos_usuarios_telas UNIQUE (grupo_usuario_id, tela_id),
    CONSTRAINT fk_grupos_usuarios_telas_grupo FOREIGN KEY (grupo_usuario_id) REFERENCES grupos_usuarios(id),
    CONSTRAINT fk_grupos_usuarios_telas_tela FOREIGN KEY (tela_id) REFERENCES telas(id)
);

CREATE TABLE grupos_usuarios_controles (
    id BIGSERIAL NOT NULL PRIMARY KEY,
    grupo_usuario_id BIGINT NOT NULL,
    controle_id BIGINT NOT NULL,
    criado_em TIMESTAMPTZ,
    criado_por BIGINT,
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    atualizado_por BIGINT,
    CONSTRAINT uk_grupos_usuarios_controles UNIQUE (grupo_usuario_id, controle_id),
    CONSTRAINT fk_grupos_usuarios_controles_grupo FOREIGN KEY (grupo_usuario_id) REFERENCES grupos_usuarios(id),
    CONSTRAINT fk_grupos_usuarios_controles_controle FOREIGN KEY (controle_id) REFERENCES controles(id)
);

-- Pessoa ↔ grupo. Fica em dados_pessoais, ao lado de dados_pessoais_perfis:
-- é o id que o sistema usa como "usuário" (criado_por, Envers, JWT).
-- CASCADE do lado da pessoa para não travar exclusões que já existem hoje.
CREATE TABLE dados_pessoais_grupos_usuarios (
    id BIGSERIAL NOT NULL PRIMARY KEY,
    dados_pessoais_id BIGINT NOT NULL,
    grupo_usuario_id BIGINT NOT NULL,
    criado_em TIMESTAMPTZ,
    criado_por BIGINT,
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    atualizado_por BIGINT,
    CONSTRAINT uk_dados_pessoais_grupos_usuarios UNIQUE (dados_pessoais_id, grupo_usuario_id),
    CONSTRAINT fk_dados_pessoais_grupos_usuarios_pessoa FOREIGN KEY (dados_pessoais_id)
        REFERENCES dados_pessoais(id) ON DELETE CASCADE,
    CONSTRAINT fk_dados_pessoais_grupos_usuarios_grupo FOREIGN KEY (grupo_usuario_id)
        REFERENCES grupos_usuarios(id)
);

-- A UK acima já indexa por pessoa (cálculo da permissão); a tela de grupos
-- lista membros por grupo.
CREATE INDEX idx_dados_pessoais_grupos_usuarios_grupo ON dados_pessoais_grupos_usuarios(grupo_usuario_id);

-- ── Auditoria (Envers) ────────────────────────────────────────────────────

CREATE TABLE IF NOT EXISTS grupos_usuarios_AUD (
    id BIGINT NOT NULL,
    rev INTEGER NOT NULL,
    revtype SMALLINT,
    perfil_id BIGINT,
    nome VARCHAR(100),
    descricao VARCHAR(255),
    padrao BOOLEAN,
    ativo BOOLEAN,
    criado_em TIMESTAMPTZ,
    criado_por BIGINT,
    atualizado_em TIMESTAMPTZ,
    atualizado_por BIGINT,
    PRIMARY KEY (id, rev),
    CONSTRAINT fk_grupos_usuarios_aud_rev FOREIGN KEY (rev) REFERENCES revinfo(rev)
);

CREATE TABLE IF NOT EXISTS grupos_usuarios_telas_AUD (
    id BIGINT NOT NULL,
    rev INTEGER NOT NULL,
    revtype SMALLINT,
    grupo_usuario_id BIGINT,
    tela_id BIGINT,
    criado_em TIMESTAMPTZ,
    criado_por BIGINT,
    atualizado_em TIMESTAMPTZ,
    atualizado_por BIGINT,
    PRIMARY KEY (id, rev),
    CONSTRAINT fk_grupos_usuarios_telas_aud_rev FOREIGN KEY (rev) REFERENCES revinfo(rev)
);

CREATE TABLE IF NOT EXISTS grupos_usuarios_controles_AUD (
    id BIGINT NOT NULL,
    rev INTEGER NOT NULL,
    revtype SMALLINT,
    grupo_usuario_id BIGINT,
    controle_id BIGINT,
    criado_em TIMESTAMPTZ,
    criado_por BIGINT,
    atualizado_em TIMESTAMPTZ,
    atualizado_por BIGINT,
    PRIMARY KEY (id, rev),
    CONSTRAINT fk_grupos_usuarios_controles_aud_rev FOREIGN KEY (rev) REFERENCES revinfo(rev)
);

CREATE TABLE IF NOT EXISTS dados_pessoais_grupos_usuarios_AUD (
    id BIGINT NOT NULL,
    rev INTEGER NOT NULL,
    revtype SMALLINT,
    dados_pessoais_id BIGINT,
    grupo_usuario_id BIGINT,
    criado_em TIMESTAMPTZ,
    criado_por BIGINT,
    atualizado_em TIMESTAMPTZ,
    atualizado_por BIGINT,
    PRIMARY KEY (id, rev),
    CONSTRAINT fk_dados_pessoais_grupos_usuarios_aud_rev FOREIGN KEY (rev) REFERENCES revinfo(rev)
);

-- ── Seed: telas ───────────────────────────────────────────────────────────
-- Gerado do routesConfig.tsx (64 rotas). Ficam de fora as rotas livres, que
-- são guardadas só por perfil (/, /perfil, /admin), e as entradas sem página
-- (/usuarios, /configuracoes, /ficha-medica/cadastro, /dashAluno/inicio).

INSERT INTO telas (codigo, nome, rota, exibir_menu, criado_em) VALUES
    -- Cadastros: hoje só ADMIN e DIRETOR (que usa as telas do ADMIN).
    ('PROFESSOR_LISTA',             'Professores',                     '/professor/lista',             TRUE,  NOW()),
    ('PROFESSOR_CADASTRO',          'Cadastro de professor',           '/professor/cadastro',          FALSE, NOW()),
    ('ALUNO_LISTA',                 'Alunos',                          '/aluno/lista',                 TRUE,  NOW()),
    ('TURMA_LISTA',                 'Turmas',                          '/turma/lista',                 TRUE,  NOW()),
    ('TURMA_CADASTRO',              'Cadastro de turma',               '/turma/cadastro',              FALSE, NOW()),
    ('TURMA_VINCULAR_ALUNOS',       'Vincular alunos à turma',         '/turma/vincular-alunos',       FALSE, NOW()),
    ('TURMA_DEFINIR_HORARIOS',      'Definir horários da turma',       '/turma/definir-horarios',      FALSE, NOW()),
    ('GRADE_CURRICULAR_LISTA',      'Grades curriculares',             '/grade-curricular/lista',      TRUE,  NOW()),
    ('GRADE_CURRICULAR_CADASTRO',   'Cadastro de grade curricular',    '/grade-curricular/cadastro',   FALSE, NOW()),
    ('GRUPO_DISCIPLINA_LISTA',      'Grupos de disciplina',            '/grupo-disciplina/lista',      TRUE,  NOW()),
    ('GRUPO_DISCIPLINA_CADASTRO',   'Cadastro de grupo de disciplina', '/grupo-disciplina/cadastro',   FALSE, NOW()),
    ('DISCIPLINA_LISTA',            'Disciplinas',                     '/disciplina/lista',            TRUE,  NOW()),
    ('DISCIPLINA_CADASTRO',         'Cadastro de disciplina',          '/disciplina/cadastro',         FALSE, NOW()),
    ('SERIE_LISTA',                 'Séries',                          '/serie/lista',                 TRUE,  NOW()),
    ('SERIE_CADASTRO',              'Cadastro de série',               '/serie/cadastro',              FALSE, NOW()),
    ('AULA_LISTA',                  'Aulas',                           '/aula/lista',                  TRUE,  NOW()),
    ('HORARIO_LISTA',               'Horários',                        '/horario/lista',               TRUE,  NOW()),
    ('HORARIO_CADASTRO',            'Cadastro de horário',             '/horario/cadastro',            FALSE, NOW()),
    ('NOTA_LISTA',                  'Notas',                           '/notas/lista',                 TRUE,  NOW()),
    ('NOTA_CADASTRO',               'Lançamento de nota',              '/notas/cadastro',              FALSE, NOW()),
    ('TAREFA_LISTA',                'Tarefas',                         '/tarefa/lista',                TRUE,  NOW()),
    ('TAREFA_CADASTRO',             'Cadastro de tarefa',              '/tarefa/cadastro',             FALSE, NOW()),
    ('ALERTA_LISTA',                'Alertas',                         '/alerta/lista',                TRUE,  NOW()),
    ('ALERTA_CADASTRO',             'Cadastro de alerta',              '/alerta/cadastro',             FALSE, NOW()),
    ('FICHA_MEDICA_LISTA',          'Fichas médicas',                  '/ficha-medica/lista',          TRUE,  NOW()),
    ('PLANEJAMENTO_ANUAL_LISTA',    'Planejamentos anuais',            '/planejamento-anual/lista',    TRUE,  NOW()),
    ('PLANEJAMENTO_ANUAL_CADASTRO', 'Cadastro de planejamento anual',  '/planejamento-anual/cadastro', FALSE, NOW()),
    ('UNIDADE_LISTA',               'Unidades',                        '/unidade/lista',               TRUE,  NOW()),
    ('UNIDADE_CADASTRO',            'Cadastro de unidade',             '/unidade/cadastro',            FALSE, NOW()),
    -- Aluno
    ('ALUNO_CADASTRO',              'Cadastro de aluno',               '/aluno/cadastro',              FALSE, NOW()),
    ('ALUNO_DETALHE',               'Detalhe do aluno',                '/aluno/detalhe',               FALSE, NOW()),
    -- Professor
    ('MINHAS_TURMAS',               'Minhas turmas',                   '/minhas-turmas',               TRUE,  NOW()),
    ('MINHAS_TURMAS_DETALHE',       'Detalhe da turma (professor)',    '/minhas-turmas/detalhe',       FALSE, NOW()),
    ('AULAS_DETALHE',               'Detalhe da aula',                 '/aulas/aula',                  FALSE, NOW()),
    ('AULA_CADASTRO',               'Cadastro de aula',                '/aula/cadastro',               FALSE, NOW()),
    ('AVALIACOES',                  'Avaliações',                      '/avaliacoes',                  TRUE,  NOW()),
    ('AVALIACAO_DETALHE',           'Detalhe da avaliação',            '/avaliacao/detalhe',           FALSE, NOW()),
    ('AVALIACAO_TURMA_NOTAS',       'Notas da avaliação por turma',    '/avaliacao/turma/notas',       FALSE, NOW()),
    ('DIARIO',                      'Diário',                          '/diario',                      TRUE,  NOW()),
    ('CONTRACHEQUE',                'Contracheque e declarações',      '/contracheque',                TRUE,  NOW()),
    -- Estudante
    ('ALUNO_AULA',                  'Aula (visão do aluno)',           '/aluno/aula',                  FALSE, NOW()),
    -- Responsável
    ('OCORRENCIAS',                 'Ocorrências',                     '/ocorrencias',                 TRUE,  NOW()),
    ('FICHA_MEDICA_RESPONSAVEL',    'Ficha médica (responsável)',      '/responsavel/ficha-medica',    TRUE,  NOW()),
    ('DOCUMENTOS_RESPONSAVEL',      'Documentos (responsável)',        '/responsavel/documentos',      TRUE,  NOW()),
    ('FINANCEIRO',                  'Financeiro',                      '/financeiro',                  TRUE,  NOW()),
    -- Secretaria
    ('SECRETARIA_MATRICULAS',       'Matrículas',                      '/secretaria/matriculas',       TRUE,  NOW()),
    ('SECRETARIA_CRM',              'CRM de matrículas',               '/secretaria/crm',              TRUE,  NOW()),
    ('SECRETARIA_DOCUMENTOS',       'Documentos de matrícula',         '/secretaria/documentos',       TRUE,  NOW()),
    ('SECRETARIA_ENTURMACAO',       'Enturmação',                      '/secretaria/enturmacao',       TRUE,  NOW()),
    ('SECRETARIA_TURMA_GERENCIAR',  'Gerenciar alunos da turma',       '/secretaria/turmas',           FALSE, NOW()),
    -- Orientação
    ('ORIENTACAO_ALUNOS',           'Alunos (orientação)',             '/orientacao/alunos',           TRUE,  NOW()),
    -- Compartilhadas entre perfis
    ('CALENDARIO',                  'Calendário',                      '/calendario',                  TRUE,  NOW()),
    ('COMUNICADOS',                 'Comunicados',                     '/comunicados',                 TRUE,  NOW()),
    ('COMUNICADOS_CADASTRO',        'Publicar comunicado',             '/comunicados/cadastro',        FALSE, NOW()),
    ('COMUNICACAO',                 'Fale conosco',                    '/comunicacao',                 TRUE,  NOW()),
    ('MATERIAIS_COMPLEMENTARES',    'Materiais complementares',        '/materiais-complementares',    TRUE,  NOW()),
    ('RELATORIOS',                  'Relatórios',                      '/relatorios',                  TRUE,  NOW());

-- Teto por perfil = o "roles" de cada rota no routesConfig.

-- DIRETOR recebe o mesmo teto do ADMIN: desde f2c7c91 o front já mostra a ele
-- as telas do ADMIN. Quando o diretor ganhar área própria, o teto dele muda
-- por migration.
INSERT INTO telas_perfis (tela_id, perfil_id)
SELECT t.id, p.id FROM telas t, perfis p
WHERE p.nome IN ('ADMIN', 'DIRETOR') AND t.codigo IN (
    'PROFESSOR_LISTA', 'PROFESSOR_CADASTRO', 'ALUNO_LISTA', 'TURMA_LISTA', 'TURMA_CADASTRO',
    'TURMA_VINCULAR_ALUNOS', 'TURMA_DEFINIR_HORARIOS', 'GRADE_CURRICULAR_LISTA',
    'GRADE_CURRICULAR_CADASTRO', 'GRUPO_DISCIPLINA_LISTA', 'GRUPO_DISCIPLINA_CADASTRO',
    'DISCIPLINA_LISTA', 'DISCIPLINA_CADASTRO', 'SERIE_LISTA', 'SERIE_CADASTRO', 'AULA_LISTA',
    'HORARIO_LISTA', 'HORARIO_CADASTRO', 'NOTA_LISTA', 'NOTA_CADASTRO', 'TAREFA_LISTA',
    'TAREFA_CADASTRO', 'ALERTA_LISTA', 'ALERTA_CADASTRO', 'FICHA_MEDICA_LISTA',
    'PLANEJAMENTO_ANUAL_LISTA', 'PLANEJAMENTO_ANUAL_CADASTRO', 'UNIDADE_LISTA', 'UNIDADE_CADASTRO',
    'ALUNO_CADASTRO', 'ALUNO_DETALHE', 'AULAS_DETALHE', 'AULA_CADASTRO', 'AVALIACOES',
    'AVALIACAO_DETALHE', 'AVALIACAO_TURMA_NOTAS', 'DIARIO', 'COMUNICADOS', 'COMUNICADOS_CADASTRO',
    'COMUNICACAO', 'RELATORIOS');

INSERT INTO telas_perfis (tela_id, perfil_id)
SELECT t.id, p.id FROM telas t, perfis p
WHERE p.nome = 'PROFESSOR' AND t.codigo IN (
    'ALUNO_DETALHE', 'MINHAS_TURMAS', 'MINHAS_TURMAS_DETALHE', 'AULAS_DETALHE', 'AULA_CADASTRO',
    'AVALIACOES', 'AVALIACAO_DETALHE', 'AVALIACAO_TURMA_NOTAS', 'DIARIO', 'CONTRACHEQUE',
    'CALENDARIO', 'COMUNICADOS', 'COMUNICACAO', 'MATERIAIS_COMPLEMENTARES');

INSERT INTO telas_perfis (tela_id, perfil_id)
SELECT t.id, p.id FROM telas t, perfis p
WHERE p.nome = 'SECRETARIO' AND t.codigo IN (
    'ALUNO_CADASTRO', 'ALUNO_DETALHE', 'SECRETARIA_MATRICULAS', 'SECRETARIA_CRM',
    'SECRETARIA_DOCUMENTOS', 'SECRETARIA_ENTURMACAO', 'SECRETARIA_TURMA_GERENCIAR',
    'CALENDARIO', 'COMUNICADOS', 'COMUNICADOS_CADASTRO', 'COMUNICACAO');

INSERT INTO telas_perfis (tela_id, perfil_id)
SELECT t.id, p.id FROM telas t, perfis p
WHERE p.nome = 'ORIENTADOR' AND t.codigo IN (
    'ALUNO_DETALHE', 'ORIENTACAO_ALUNOS', 'CALENDARIO', 'COMUNICADOS', 'COMUNICADOS_CADASTRO',
    'COMUNICACAO');

INSERT INTO telas_perfis (tela_id, perfil_id)
SELECT t.id, p.id FROM telas t, perfis p
WHERE p.nome = 'ESTUDANTE' AND t.codigo IN (
    'ALUNO_AULA', 'CALENDARIO', 'COMUNICADOS', 'COMUNICACAO', 'MATERIAIS_COMPLEMENTARES',
    'RELATORIOS');

INSERT INTO telas_perfis (tela_id, perfil_id)
SELECT t.id, p.id FROM telas t, perfis p
WHERE p.nome = 'RESPONSAVEL' AND t.codigo IN (
    'OCORRENCIAS', 'FICHA_MEDICA_RESPONSAVEL', 'DOCUMENTOS_RESPONSAVEL', 'FINANCEIRO',
    'CALENDARIO', 'COMUNICADOS', 'COMUNICACAO', 'MATERIAIS_COMPLEMENTARES', 'RELATORIOS');

-- ── Seed: controles ───────────────────────────────────────────────────────
-- Só o que já diferencia perfis dentro de uma mesma tela hoje: constantes do
-- detalhe do aluno, capacidades usadas do usePermissoes e as ações que o front
-- libera só para o ADMIN (e para o DIRETOR, que usa as telas dele). Situação
-- familiar e atendimento psicológico ficam fora do teto do ADMIN: hoje são
-- exclusivos da orientação.

INSERT INTO controles (tela_id, codigo, nome, descricao, criado_em) VALUES
    (NULL, 'ALUNO.DADOS_PESSOAIS.VER', 'Ver dados pessoais do aluno',
     'CPF, RG, nascimento, naturalidade, e-mails, endereço, responsáveis e desmatrícula, em qualquer tela.', NOW());

INSERT INTO controles (tela_id, codigo, nome, descricao, criado_em)
SELECT id, 'FICHA_MEDICA.VER', 'Ver ficha médica',
       'Aba e resumo da ficha médica no detalhe do aluno.', NOW()
FROM telas WHERE codigo = 'ALUNO_DETALHE';

INSERT INTO controles (tela_id, codigo, nome, descricao, criado_em)
SELECT id, 'FICHA_MEDICA.EDITAR', 'Editar ficha médica',
       'Editar a ficha, anexar e remover laudos, incluir e alterar medicações.', NOW()
FROM telas WHERE codigo = 'ALUNO_DETALHE';

INSERT INTO controles (tela_id, codigo, nome, descricao, criado_em)
SELECT id, 'SITUACAO_FAMILIAR.VER', 'Ver situação familiar',
       'Aba de acompanhamento socioemocional.', NOW()
FROM telas WHERE codigo = 'ALUNO_DETALHE';

INSERT INTO controles (tela_id, codigo, nome, descricao, criado_em)
SELECT id, 'SITUACAO_FAMILIAR.EDITAR', 'Editar situação familiar', NULL, NOW()
FROM telas WHERE codigo = 'ALUNO_DETALHE';

INSERT INTO controles (tela_id, codigo, nome, descricao, criado_em)
SELECT id, 'ATENDIMENTO_PSICOLOGICO.VER', 'Ver atendimentos psicológicos', NULL, NOW()
FROM telas WHERE codigo = 'ALUNO_DETALHE';

INSERT INTO controles (tela_id, codigo, nome, descricao, criado_em)
SELECT id, 'ATENDIMENTO_PSICOLOGICO.REGISTRAR', 'Registrar atendimento psicológico',
       'Histórico clínico: só acrescenta, não edita nem apaga.', NOW()
FROM telas WHERE codigo = 'ALUNO_DETALHE';

INSERT INTO controles (tela_id, codigo, nome, descricao, criado_em)
SELECT id, 'ALUNO.PRODUTOS.VER', 'Ver produtos e contratos do aluno', NULL, NOW()
FROM telas WHERE codigo = 'ALUNO_DETALHE';

INSERT INTO controles (tela_id, codigo, nome, descricao, criado_em)
SELECT id, 'EVENTO.GERENCIAR', 'Criar e editar eventos', NULL, NOW()
FROM telas WHERE codigo = 'CALENDARIO';

INSERT INTO controles (tela_id, codigo, nome, descricao, criado_em)
SELECT id, 'MATERIAL_COMPLEMENTAR.PUBLICAR', 'Publicar e remover materiais', NULL, NOW()
FROM telas WHERE codigo = 'MATERIAIS_COMPLEMENTARES';

INSERT INTO controles (tela_id, codigo, nome, descricao, criado_em)
SELECT id, 'FICHA_MEDICA.INCLUIR', 'Incluir medicação e laudo',
       'Pelo portal, na ficha do próprio filho, sem editar a ficha inteira.', NOW()
FROM telas WHERE codigo = 'FICHA_MEDICA_RESPONSAVEL';

INSERT INTO controles (tela_id, codigo, nome, descricao, criado_em) VALUES
    (NULL, 'ALUNO.EDITAR', 'Cadastrar e editar aluno',
     'Botões Novo e Editar na lista e no detalhe do aluno; levam à tela de cadastro.', NOW());

INSERT INTO controles (tela_id, codigo, nome, descricao, criado_em)
SELECT id, 'ALUNO.EXCLUIR', 'Excluir aluno', NULL, NOW()
FROM telas WHERE codigo = 'ALUNO_LISTA';

INSERT INTO controles (tela_id, codigo, nome, descricao, criado_em)
SELECT id, 'ALUNO.MATRICULA.ALTERAR', 'Matricular e desmatricular',
       'Botões no detalhe do aluno. A tela de matrículas da secretaria não depende dele.', NOW()
FROM telas WHERE codigo = 'ALUNO_DETALHE';

INSERT INTO controles (tela_id, codigo, nome, descricao, criado_em)
SELECT id, 'COMUNICADO.GERENCIAR_TODOS', 'Gerenciar comunicados de outros autores',
       'Sem ele, quem publica edita e remove só o que publicou.', NOW()
FROM telas WHERE codigo = 'COMUNICADOS';

INSERT INTO controles_perfis (controle_id, perfil_id)
SELECT c.id, p.id FROM controles c, perfis p
WHERE c.codigo IN ('ALUNO.DADOS_PESSOAIS.VER', 'FICHA_MEDICA.VER', 'FICHA_MEDICA.EDITAR')
  AND p.nome IN ('SECRETARIO', 'ORIENTADOR', 'ADMIN', 'DIRETOR');

INSERT INTO controles_perfis (controle_id, perfil_id)
SELECT c.id, p.id FROM controles c, perfis p
WHERE c.codigo IN ('ALUNO.EDITAR', 'ALUNO.EXCLUIR', 'ALUNO.MATRICULA.ALTERAR',
                   'COMUNICADO.GERENCIAR_TODOS')
  AND p.nome IN ('ADMIN', 'DIRETOR');

INSERT INTO controles_perfis (controle_id, perfil_id)
SELECT c.id, p.id FROM controles c, perfis p
WHERE c.codigo IN ('SITUACAO_FAMILIAR.VER', 'SITUACAO_FAMILIAR.EDITAR',
                   'ATENDIMENTO_PSICOLOGICO.VER', 'ATENDIMENTO_PSICOLOGICO.REGISTRAR')
  AND p.nome = 'ORIENTADOR';

INSERT INTO controles_perfis (controle_id, perfil_id)
SELECT c.id, p.id FROM controles c, perfis p
WHERE c.codigo = 'ALUNO.PRODUTOS.VER' AND p.nome IN ('SECRETARIO', 'ADMIN', 'DIRETOR');

-- ESTUDANTE entra porque é o comportamento de hoje (usePermissoes.criarEvento);
-- o próprio código marca como provável bug. Ver "Divergências" na spec.
INSERT INTO controles_perfis (controle_id, perfil_id)
SELECT c.id, p.id FROM controles c, perfis p
WHERE c.codigo = 'EVENTO.GERENCIAR' AND p.nome IN ('PROFESSOR', 'SECRETARIO', 'ESTUDANTE');

INSERT INTO controles_perfis (controle_id, perfil_id)
SELECT c.id, p.id FROM controles c, perfis p
WHERE c.codigo = 'MATERIAL_COMPLEMENTAR.PUBLICAR' AND p.nome = 'PROFESSOR';

INSERT INTO controles_perfis (controle_id, perfil_id)
SELECT c.id, p.id FROM controles c, perfis p
WHERE c.codigo = 'FICHA_MEDICA.INCLUIR' AND p.nome = 'RESPONSAVEL';

-- ── Seed: grupos padrão e vínculos ────────────────────────────────────────
-- Sem grupo para ADMIN: ele recebe o teto do perfil direto (superusuário).

INSERT INTO grupos_usuarios (perfil_id, nome, descricao, padrao, criado_em)
SELECT p.id,
       COALESCE(CASE p.nome
                    WHEN 'ESTUDANTE'        THEN 'Estudantes'
                    WHEN 'PROFESSOR'        THEN 'Professores'
                    WHEN 'SECRETARIO'       THEN 'Secretaria'
                    WHEN 'COORDENADOR'      THEN 'Coordenação pedagógica'
                    WHEN 'DIRETOR'          THEN 'Diretoria'
                    WHEN 'ORIENTADOR'       THEN 'Orientação'
                    WHEN 'RECURSOS_HUMANOS' THEN 'Recursos humanos'
                    WHEN 'RESPONSAVEL'      THEN 'Responsáveis'
                END, p.nome) || ' (padrão)',
       'Criado na implantação com todas as pessoas do perfil e tudo o que ele acessava.',
       TRUE, NOW()
FROM perfis p
WHERE p.nome <> 'ADMIN';

-- Grupo padrão = teto do perfil = o que o perfil acessa hoje.
INSERT INTO grupos_usuarios_telas (grupo_usuario_id, tela_id, criado_em)
SELECT g.id, tp.tela_id, NOW()
FROM grupos_usuarios g
JOIN telas_perfis tp ON tp.perfil_id = g.perfil_id
WHERE g.padrao = TRUE;

INSERT INTO grupos_usuarios_controles (grupo_usuario_id, controle_id, criado_em)
SELECT g.id, cp.controle_id, NOW()
FROM grupos_usuarios g
JOIN controles_perfis cp ON cp.perfil_id = g.perfil_id
WHERE g.padrao = TRUE;

-- Cada pessoa entra no grupo padrão de cada perfil que tem.
INSERT INTO dados_pessoais_grupos_usuarios (dados_pessoais_id, grupo_usuario_id, criado_em)
SELECT dpp.dados_pessoais_id, g.id, NOW()
FROM dados_pessoais_perfis dpp
JOIN grupos_usuarios g ON g.perfil_id = dpp.perfil_id AND g.padrao = TRUE;
```

</details>

### 7.1 Acessos individuais (V122)

O arquivo é `V122__grupos-usuarios-individuais.sql` (foi V112 até o merge de 29/10 e V118 até o de 04/11). Ficou numa migration separada, em vez de entrar na da seção 7, porque um banco que já a rodou recusaria a versão alterada (o Flyway confere o checksum). Rodou em H2 (testes) e em PostgreSQL 18.

```sql
-- Acessos individuais (docs/permissoes.md, D18–D21).
--
-- Um grupo com dados_pessoais_id preenchido é o grupo individual daquela pessoa
-- no perfil: os acessos dele somam aos dos grupos normais pela mesma regra
-- (RP1), porque a pessoa também entra como membro. Coluna vazia = grupo normal.
--
-- Sem ON DELETE CASCADE, como os vínculos da V111: telas e controles do grupo
-- saem pelo JPA, para o Envers registrar. O sistema não apaga pessoas.

ALTER TABLE grupos_usuarios ADD COLUMN dados_pessoais_id BIGINT;

ALTER TABLE grupos_usuarios ADD CONSTRAINT fk_grupos_usuarios_individual
    FOREIGN KEY (dados_pessoais_id) REFERENCES dados_pessoais(id);

-- Um grupo individual por pessoa em cada perfil. Nos grupos normais a coluna é
-- nula, e nulos não se repetem para um UNIQUE (PostgreSQL e H2).
ALTER TABLE grupos_usuarios ADD CONSTRAINT uk_grupos_usuarios_individual
    UNIQUE (perfil_id, dados_pessoais_id);

ALTER TABLE grupos_usuarios_AUD ADD COLUMN dados_pessoais_id BIGINT;
```

### 7.2 Renumeração no merge da main (29/10)

Os números desta seção são os daquele merge. Em 04/11 eles mudaram de novo (seção 7.3).

A main criou as V111–V116 (pagamentos, versão de títulos, anos letivos, matrículas, período da avaliação e resultados finais) enquanto esta branch tinha as V111–V113. Duas migrations com a mesma versão impedem o Flyway de subir, e as da main são as que valem nos outros ambientes. Por isso as desta branch viraram V117–V119, sem mudar uma linha do conteúdo: o checksum continua o mesmo, inclusive o comentário da V118 que ainda cita a V111.

Um banco que rodou as versões antigas não tem as V111–V116 da main e tem 111–113 com outros scripts, então o Flyway recusa a validação. O conserto, por schema de escola e numa transação só (feito em 29/10 nos tenants locais `sigma` e `teste`, depois de um `pg_dump`):

```sql
SET LOCAL search_path TO "<schema>", "$user", public;

UPDATE flyway_schema_history SET version = '117', script = 'V117__create-tables-permissoes.sql'
WHERE version = '111' AND script = 'V111__create-tables-permissoes.sql';
UPDATE flyway_schema_history SET version = '118', script = 'V118__grupos-usuarios-individuais.sql'
WHERE version = '112' AND script = 'V112__grupos-usuarios-individuais.sql';
UPDATE flyway_schema_history SET version = '119', script = 'V119__controle-ver-historico-grupos.sql'
WHERE version = '113' AND script = 'V113__controle-ver-historico-grupos.sql';
```

Em seguida, ainda na mesma transação, roda-se o conteúdo das V111–V116 da main e registra-se cada uma no `flyway_schema_history` com o `checksum` que o Flyway calcularia: o CRC32 das linhas do arquivo, sem as quebras de linha, como inteiro de 32 bits com sinal. O `installed_rank` de cada uma é o próximo número livre. Sem esse registro, o Flyway trataria as V111–V116 como pendentes abaixo da última versão aplicada e recusaria subir, porque o `outOfOrder` está desligado no `TenantFlywayMigrationService`.

### 7.3 Renumeração no merge da main (04/11)

A main criou as V117–V120 (título por item de contrato, aprovação de bolsa, perfil FINANCEIRO e aprovação de preço) enquanto esta branch tinha as V117–V121. Pelo mesmo motivo de 29/10, as desta branch subiram quatro números, sem mudar uma linha do conteúdo:

| Antes | Agora | Arquivo |
|---|---|---|
| V117 | V121 | `create-tables-permissoes` |
| V118 | V122 | `grupos-usuarios-individuais` |
| V119 | V123 | `controle-ver-historico-grupos` |
| V120 | V124 | `create-table-modulos` |
| V121 | V125 | `telas-da-main-e-teto-do-diretor` |

Um banco que rodou as versões antigas não tem as V117–V120 da main e tem 117–121 com outros scripts. O conserto é o mesmo da seção 7.2, por schema de escola e numa transação só. Foi feito em 04/11 nos tenants locais `sigma` e `teste`, depois de um `pg_dump` e de um ensaio numa cópia em container descartável:

```sql
SET LOCAL search_path TO "<schema>", "$user", public;

UPDATE flyway_schema_history SET version = '125', script = 'V125__telas-da-main-e-teto-do-diretor.sql'
WHERE version = '121' AND script = 'V121__telas-da-main-e-teto-do-diretor.sql';
UPDATE flyway_schema_history SET version = '124', script = 'V124__create-table-modulos.sql'
WHERE version = '120' AND script = 'V120__create-table-modulos.sql';
UPDATE flyway_schema_history SET version = '123', script = 'V123__controle-ver-historico-grupos.sql'
WHERE version = '119' AND script = 'V119__controle-ver-historico-grupos.sql';
UPDATE flyway_schema_history SET version = '122', script = 'V122__grupos-usuarios-individuais.sql'
WHERE version = '118' AND script = 'V118__grupos-usuarios-individuais.sql';
UPDATE flyway_schema_history SET version = '121', script = 'V121__create-tables-permissoes.sql'
WHERE version = '117' AND script = 'V117__create-tables-permissoes.sql';
```

Em seguida, ainda na mesma transação, roda-se o conteúdo das V117–V120 da main e registra-se cada uma no `flyway_schema_history` com o `checksum` calculado como na seção 7.2. A V126 fica de fora do conserto: quem a aplica é o Flyway, ao subir o backend.

**A V126 chega por dois caminhos.** Quem aplica as migrations em ordem, como um ambiente que vem da main, chega à V121 com o FINANCEIRO da V119 já em `perfis`. O seed cria então o grupo padrão dele, vazio e com o nome cru ("FINANCEIRO (padrão)"), e já inclui as pessoas que têm o perfil. Quem rodou as permissões antes de a main criar o perfil não tem esse grupo. Por isso a V126 cria o grupo só se ele não existir, acerta o nome e só então o preenche. Os dois caminhos foram conferidos em PostgreSQL 15 e dão o mesmo resultado.

## 8. Backend

### 8.1 Componentes

Tudo fica no pacote `br.com.brain.permissao`.

- **Entidades:** `Tela`, `Controle`, `GrupoUsuario`, `GrupoUsuarioTela`, `GrupoUsuarioControle` e `GrupoUsuarioMembro`.
  - `Tela` e `Controle` mapeiam o teto com um `@ManyToMany Set<Perfil>`, só para leitura.
  - `GrupoUsuarioMembro` mapeia a tabela `dados_pessoais_grupos_usuarios`.
  - `GrupoUsuario` e os três vínculos são `@Audited`. A relação com `Tela` e `Controle`, que não são auditadas, usa `@Audited(targetAuditMode = RelationTargetAuditMode.NOT_AUDITED)`.
- **`PermissoesUsuarioService` (existe desde 08/10):** calcula, para uma pessoa, o mapa perfil → telas e controles que `GET /permissoes/me` devolve. Para o perfil ADMIN, usa o teto (`CatalogoPermissaoService.teto`); para os demais, as consultas `findTelasEfetivas` e `findControlesEfetivos` do `GrupoUsuarioMembroRepository`, que aplicam a RP1 no próprio JPQL (grupo ativo, item ativo e dentro do teto do perfil do grupo). Perfis que a pessoa não tem mais saem do resultado. Os dados das telas (D36) entram só em `doUsuario`: `temAlgumaTela` e `temControle` olham os códigos e não leem o catálogo.
- **`PermissaoService` (F3):**
  - usa o `PermissoesUsuarioService` e guarda o resultado durante a requisição;
  - expõe, para o usuário logado, `podeTela(String...)` (basta ter qualquer uma das telas) e `podeControle(String)`, olhando a união de todos os perfis.
- **`PermissaoGuard` (F3):** bean `@Component("permissao")` usado nas expressões SpEL, com `tela(String... codigos)` e `controle(String codigo)`.
- **`GrupoUsuarioService`:** CRUD, acessos e membros, com as validações RV1–RV8.
- **`CodigosPermissao`:** constantes Java dos códigos usados no backend.
- **`DependenciasPermissao`:** o mapa da seção 6.4.
- **`GrupoPadraoService.vincular(DadosPessoais, PerfilNome)`:** o vínculo automático da seção 8.4.
- **`PerfilOuTela` (15/10):** monta as regras de URL "perfil OU tela" da D26. Testa o perfil primeiro, com a mesma hierarquia de perfis do `SecurityConfigurations` (o diretor entra onde a secretaria entra), e só então consulta `PermissoesUsuarioService.temAlgumaTela`, que olha a união dos perfis da pessoa. Desde 04/11, `regraDeControle` faz o mesmo com um controle (`temControle`), para a ação que abrir a tela não libera (D39).
- **`ControlesSensiveis` (15/10):** os controles de dado sensível da D23.

### 8.2 Endpoints

| Método e rota | Quem | Faz |
|---|---|---|
| `GET /permissoes/me` | autenticado | Permissões efetivas por perfil e os dados de cada tela liberada (formato abaixo). |
| `GET /permissoes/catalogo?perfil=&individual=` | ADMIN, DIRETOR | Telas e controles do teto do perfil, agrupados por tela, mais as dependências. Com `individual=true`, o sistema inteiro (D22); cada tela e controle traz `doPerfil` (está no teto) e cada controle traz `sensivel`. Cada tela traz o `modulo` (código, nome, ordem e o `pai`, quando é submódulo), ou nulo (D33). |
| `GET /grupos-usuarios/telas` | ADMIN, DIRETOR | Telas ativas do catálogo, de qualquer perfil, com o módulo: as opções da aba "Por tela" (D27). |
| `GET /grupos-usuarios/por-tela?codigo=` | ADMIN, DIRETOR | Grupos normais e individuais que concedem a tela, normais primeiro (D27). |
| `GET /grupos-usuarios?perfil=` | ADMIN, DIRETOR | Lista de grupos, com as contagens de pessoas, telas e controles. |
| `POST /grupos-usuarios` | ADMIN, DIRETOR | Cria um grupo (perfil, nome, descrição), ainda sem acessos. |
| `GET /grupos-usuarios/{id}` | ADMIN, DIRETOR | Detalhe do grupo, com os códigos concedidos. |
| `PUT /grupos-usuarios/{id}` | ADMIN, DIRETOR | Altera nome, descrição e situação (ativo). |
| `PUT /grupos-usuarios/{id}/acessos` | ADMIN, DIRETOR | Substitui todas as telas e controles do grupo de uma vez (lista de códigos). |
| `POST /grupos-usuarios/{id}/duplicar` | ADMIN, DIRETOR | Cria um grupo do mesmo perfil com os mesmos acessos (o que ainda estiver no teto), sem as pessoas. |
| `DELETE /grupos-usuarios/{id}` | ADMIN, DIRETOR | Exclui um grupo que não seja padrão. |
| `GET /grupos-usuarios/{id}/membros?busca=` | ADMIN, DIRETOR | Pessoas do grupo, paginadas e ordenadas por nome; busca por nome, nome social ou e-mail. Cada uma vem com `acessosIndividuais`: quantas telas e ações ela tem além dos grupos ativos, no perfil do grupo. |
| `GET /grupos-usuarios/{id}/candidatos?busca=` | ADMIN, DIRETOR | Pessoas com login e com o perfil do grupo que ainda não estão nele. |
| `POST /grupos-usuarios/{id}/membros` | ADMIN, DIRETOR | Adiciona pessoas (`dadosPessoaisIds`). |
| `DELETE /grupos-usuarios/{id}/membros/{dadosPessoaisId}` | ADMIN, DIRETOR | Remove uma pessoa do grupo. |
| `GET /grupos-usuarios/{id}/historico?page=&size=` | ADMIN, DIRETOR com `GRUPO_USUARIO.HISTORICO.VER` | Alterações do grupo pelas tabelas `_AUD`, uma por revisão, da mais recente para a mais antiga: quem e quando, nome/descrição/situação (antes e depois), telas e ações liberadas ou retiradas, pessoas adicionadas ou removidas. Sem o controle, 403. Grupo individual ou excluído, 404. |
| `GET /grupos-usuarios/individuais/{dadosPessoaisId}?perfil=` | ADMIN, DIRETOR | Acessos individuais da pessoa no perfil, os grupos dela e o que eles já dão (`herdados`: código → nomes dos grupos ativos). |
| `PUT /grupos-usuarios/individuais/{dadosPessoaisId}?perfil=` | ADMIN, DIRETOR | Substitui os acessos individuais (lista de códigos, como em `…/acessos`). Lista vazia apaga o grupo individual. |

Resposta de `GET /permissoes/me`:

```json
{
  "gerenciaPermissoes": false,
  "perfis": {
    "PROFESSOR":   { "telas": ["CALENDARIO", "DIARIO"], "controles": ["EVENTO.GERENCIAR"] },
    "RESPONSAVEL": { "telas": ["FINANCEIRO"], "controles": ["FICHA_MEDICA.INCLUIR"] }
  },
  "telas": {
    "CALENDARIO": {
      "codigo": "CALENDARIO", "nome": "Calendário", "rota": "/calendario", "exibirMenu": true,
      "modulo": { "codigo": "ROTINAS_ACADEMICAS", "nome": "Rotinas Acadêmicas", "ordem": 2, "pai": null }
    },
    "DIARIO": { "codigo": "DIARIO", "nome": "Diário", "rota": "/diario", "exibirMenu": true, "modulo": null },
    "FINANCEIRO": { "codigo": "FINANCEIRO", "nome": "Financeiro", "rota": "/financeiro", "exibirMenu": true, "modulo": null }
  }
}
```

- O ADMIN vem no mesmo formato, com as listas do teto do perfil. O frontend não trata o superusuário como caso especial: só lê as listas.
- `gerenciaPermissoes` é verdadeiro para quem tem ADMIN ou DIRETOR.
- **`telas` (D36):** os dados de toda tela que aparece na lista de algum perfil, por código e em ordem de nome, inclusive as páginas internas (`exibirMenu` falso).
  - O `modulo` é o do catálogo, um por tela (D33), e não o do menu de cada perfil: o Calendário vem em Rotinas Acadêmicas para todos, mesmo sendo item solto no menu de quem não é diretor.
  - As rotas livres (seção 9.3) não vêm, porque não estão no catálogo nem dependem de grupo.
  - O ícone, o rótulo por perfil e a ordem no menu continuam só no `routesConfig`.
- **Como está hoje:** a restrição a ADMIN e DIRETOR de `/grupos-usuarios/**` e `/permissoes/catalogo` é uma regra de URL no `SecurityConfigurations`, acima do `permitAll("/**")`, no estilo das regras que já existem ali. O `@EnableMethodSecurity` continua para a fase F3.
- **Regras "perfil OU tela" (D26):** no mesmo lugar, as áreas abaixo trocaram o `hasRole`/`hasAnyRole` por `perfilOuTela.regra(perfis, telas...)`. As telas são as que chamam a área no frontend.

  | Área | Perfis (como antes) | Ou uma destas telas |
  |---|---|---|
  | `/crm/**` | SECRETARIO | `SECRETARIA_CRM` |
  | `/contratos/**` (D42) | SECRETARIO, COORDENADOR, DIRETOR, ADMIN, FINANCEIRO | `SECRETARIA_CRM` (efetivação), `SECRETARIA_FINANCEIRO` (carnê) |
  | `POST /financeiro/pagamentos/*/estorno` (D39) | FINANCEIRO, DIRETOR, ADMIN | Só o controle `PAGAMENTO.ESTORNAR` |
  | `/financeiro/**` (D42) | SECRETARIO, COORDENADOR, DIRETOR, ADMIN, FINANCEIRO | `SECRETARIA_FINANCEIRO` |
  | `/bolsas/**` | SECRETARIO, COORDENADOR, DIRETOR, ADMIN, FINANCEIRO | `SECRETARIA_CRM` (bloco de bolsa), `SECRETARIA_APROVACAO_BOLSA` |
  | `GET /simulacoes/**` | os mesmos e RESPONSAVEL | `SECRETARIA_CRM` |
  | `/simulacoes/**` (escrita) | SECRETARIO, COORDENADOR, DIRETOR, ADMIN, FINANCEIRO | `SECRETARIA_CRM` |
  | `/produto/precos/*/aprovacao` e `/rejeicao` (D42) | FINANCEIRO, DIRETOR, ADMIN | `SECRETARIA_APROVACAO_PRECO` |
  | `GET /produto/alunos/**` (D42) | SECRETARIO, COORDENADOR, DIRETOR, ADMIN, PROFESSOR, ORIENTADOR, FINANCEIRO | `ALUNO_DETALHE` |
  | `GET /produto/**` (D42) | SECRETARIO, COORDENADOR, DIRETOR, ADMIN, FINANCEIRO | `SECRETARIA_CATALOGO`, `SECRETARIA_APROVACAO_PRECO` |
  | `/produto/**` (escrita, D42) | SECRETARIO, DIRETOR, ADMIN, FINANCEIRO | `SECRETARIA_CATALOGO` |
  | `/documentos/**` | SECRETARIO, COORDENADOR, DIRETOR, ADMIN | `SECRETARIA_DOCUMENTOS`, `SECRETARIA_MATRICULAS`, `SECRETARIA_CRM` |
  | `/documentos-escolares/**` | SECRETARIO, COORDENADOR, DIRETOR, ADMIN | `SECRETARIA_DOCUMENTOS` |
  | `/dados-pessoais/**` (D42) | SECRETARIO, COORDENADOR, DIRETOR, ADMIN | `ALUNO_CADASTRO`, `PROFESSOR_CADASTRO`, `SECRETARIO_CADASTRO` |

  O FINANCEIRO fica de fora de documentos e de dados pessoais de propósito: é dado pessoal de menor, e cobrança não é motivo para ler. Ficam só por perfil: `/portal-responsavel/**`, porque mostra os filhos de quem está logado e não tem o que mostrar a outra pessoa; `/bolsas/configuracao/**`, que nenhuma tela chama; e `/secretario/**`, `/diretor/**` e a escrita de `/anos-letivos/**` (seção 12, item 14).
- `GET /permissoes/me` existe desde 08/10 e exige login, com uma regra `authenticated()` no mesmo lugar.
- Recusas de regra (RV2–RV7) respondem 422 com a explicação em `message`; nome repetido responde 409.

### 8.3 Checagem nos endpoints

Primeiro, habilitar `@EnableMethodSecurity` em [SecurityConfigurations.java](../backend/src/main/java/br/com/brain/infra/security/SecurityConfigurations.java), que hoje não tem. A checagem fica no próprio método do controller:

```java
@PreAuthorize("@permissao.controle('FICHA_MEDICA.EDITAR')")
@PutMapping("/{id}/ficha-medica")

@PreAuthorize("@permissao.tela('COMUNICADOS_CADASTRO')") // publicar = ter a página de cadastro
@PostMapping

// Duas origens: a tela de matrículas da secretaria e o botão do detalhe do aluno.
@PreAuthorize("@permissao.tela('SECRETARIA_MATRICULAS') or @permissao.controle('ALUNO.MATRICULA.ALTERAR')")
@PostMapping("matricular/{id}")
```

Como o ADMIN recebe só o teto dele (D9), essas checagens também valem para ele. Exemplo: `GET /aluno/{id}/situacao-familiar` responde 403 ao ADMIN, assim como a aba já não aparece para ele hoje.

Qual código checar em cada tipo de endpoint (D5):

| Endpoint | Checagem |
|---|---|
| Leitura compartilhada (turmas, séries, disciplinas, listas de combos) | Só autenticação, mais as regras de perfil que já existem. |
| Leitura de dado sensível | O controle de dado (tabela 6.3). |
| Escrita feita numa página que só um perfil usa | A tela dessa página. Se várias páginas chamam o endpoint, basta qualquer uma delas. |
| Escrita numa página que perfis diferentes usam com capacidades diferentes (calendário, materiais) | Um controle. |
| Escrita sobre o próprio estado (marcar comunicado como lido, enviar mensagem, trocar senha) | Só autenticação, mais a regra de dono no serviço. |
| Escrita de cadastro que só ADMIN e DIRETOR fazem | A tela do cadastro. O ADMIN passa pelo teto; o DIRETOR, se o grupo dele tiver a tela. |

- **Tamanho do trabalho:** são 179 endpoints de escrita em 46 controllers. O mapeamento é feito por domínio (fase F4, seção 11). Para cada endpoint, procure em `frontend/src/services/domains` quais telas o chamam.
- **Campo sensível:** o [AlunoViewResponseBodyAdvice.java](../backend/src/main/java/br/com/brain/aluno/AlunoViewResponseBodyAdvice.java) passa a escolher a view por `podeControle("ALUNO.DADOS_PESSOAIS.VER")`. Hoje ele usa `getPerfis().stream().findFirst()`, que, para quem tem mais de um perfil, depende da ordem da lista.

### 8.4 Vínculo automático ao grupo padrão (D2)

**Implementado em 08/10 (D16), revisto em 04/11 (D41).** O [GrupoPadraoService.java](../backend/src/main/java/br/com/brain/permissao/GrupoPadraoService.java) tem `vincular(dadosPessoais, perfil)`, que põe a pessoa no grupo padrão do perfil, a não ser que ela já esteja em algum grupo normal daquele perfil. O grupo individual não conta, porque só soma (D20, D21). Não faz nada para o ADMIN, que não tem grupo. Os perfis são concedidos no `UsuarioService`, em dois métodos, e os dois o chamam:

- `cadastrarUsuario`, depois de gravar o login. O cadastro de escola o usa direto;
- `concederPerfil`, que veio da main. Cria o login se a pessoa não tiver um, caindo no `cadastrarUsuario`. Se tiver, só adiciona o perfil e vincula. É o caminho dos cadastros de aluno, professor, secretário e responsável.

O vínculo não adiciona o perfil: quem faz isso é o `UsuarioService`.

**Quem ficou de fora (D15).** A V121 pôs nos grupos padrão quem já tinha perfil. Quem foi cadastrado depois dela e antes deste vínculo ficou sem grupo, e não abre as telas daquele perfil até alguém o incluir pela aba Pessoas da tela de grupos. Não haverá migration para isso. Esta consulta lista quem está nessa situação (rode no schema da escola):

```sql
SELECT dp.id, dp.nome, p.nome AS perfil
FROM dados_pessoais dp
JOIN dados_autenticacao da ON da.dados_pessoais_id = dp.id
JOIN dados_pessoais_perfis dpp ON dpp.dados_pessoais_id = dp.id
JOIN perfis p ON p.id = dpp.perfil_id AND p.nome <> 'ADMIN'
WHERE NOT EXISTS (
    SELECT 1
    FROM dados_pessoais_grupos_usuarios m
    JOIN grupos_usuarios g ON g.id = m.grupo_usuario_id
    WHERE m.dados_pessoais_id = dp.id AND g.perfil_id = p.id
)
ORDER BY p.nome, dp.nome;
```

**Quem perde o perfil e volta (D41).** O `UsuarioService.revogarPerfil`, que veio da main, tira o perfil e não mexe nos vínculos, porque a regra RP1 já ignora grupos de perfis que a pessoa não tem mais. Quando o perfil volta, ela continua nos grupos que tinha. Por isso o `vincular` não a põe no padrão se ela já estiver em outro grupo normal: quem foi movido para um grupo menor perderia a restrição, porque os grupos somam (RP2).

### 8.5 Segurança: pré-requisitos e cuidados

- **Fechar `/usuario/**`.** O `SecurityConfigurations` libera `/usuario/**` inteiro. Desde a V127 (D43), `GET /usuario`, `GET /usuario/{id}`, `DELETE /usuario/{id}` e `POST /usuario/redefinir-senha` não existem mais: a gestão foi para `/usuarios/**` e a redefinição para `/login/nova-senha`. Sobram `GET /usuario/verificar-conta`, que deve ficar público, e `POST /usuario/alterar-senha`, que deve passar a exigir login. A correção do `verificar-conta` (o `schema` da URL vai direto para o datasource) e da sessão de login desativado é da PR de F1 a F4, separada desta.
- **Remover o `permitAll("/**")`.** Nenhuma regra que vem abaixo dele no `SecurityConfigurations` nunca rodou. Removê-lo é o que faz as leituras compartilhadas exigirem login (D5). Antes, revise uma a uma as regras de baixo, porque elas passarão a valer.
- **Não colocar permissões em `getAuthorities()`.** O [TokenService.java](../backend/src/main/java/br/com/brain/autenticacao/TokenService.java) grava `getAuthorities().toString()` no claim `role`, que o frontend lê com `parseRoles`. O claim incharia e a leitura quebraria.
- **Não colocar permissões no JWT.** O token cresceria, e as mudanças levariam até 30 minutos (a validade do token) para valer. O frontend busca `GET /permissoes/me`.
- **`GET /login/escolas` é público.** Entrou em `2c123aa`, marcado como temporário, para alimentar o seletor de escola do login. Fica sob `/login/**` e devolve código e nome de todas as escolas ativas para qualquer pessoa. Não muda o modelo; deve sair junto com o seletor, como diz o próprio comentário.

### 8.6 Testes

- **Consistência do catálogo** (no H2, depois das migrations):
  - todo código citado num `@PreAuthorize` (`@permissao.tela('…')` ou `controle('…')`, lido via `RequestMappingHandlerMapping`) existe em `telas` ou `controles`;
  - todo `telas.codigo` é uma chave de `frontend/src/enums/RoutesEnum.ts`. A CI roda o backend com `working-directory: backend` e checkout completo, então o teste consegue ler `../frontend`;
  - desde 29/10, também contra o `routesConfig.tsx`, lido pelo texto: toda rota que não é livre tem tela no catálogo; o teto de cada tela ativa é a soma dos perfis das entradas dela, nos dois sentidos; o módulo da tela é o da entrada dela no menu (D33); e os módulos são chaves do `RoutesModuleEnum` e os submódulos, do `RoutesSectionEnum`, em dois níveis. Foi o que faltou no merge da main, que trouxe sete telas sem migration;
  - desde 04/11, todo perfil, menos o ADMIN, tem grupo padrão e está no `PERFIS_COM_GRUPO` da tela de grupos. Foi o que faltou no perfil FINANCEIRO, que veio pela main;
  - todo perfil no teto de um controle com tela também está no teto dessa tela;
  - as dependências de `DependenciasPermissao` apontam para códigos que existem.
- **`PermissaoService`:**
  - superusuário recebe o teto do ADMIN e nada além (sem situação familiar nem atendimento psicológico);
  - DIRETOR passa pelos grupos como qualquer outro perfil;
  - perfil removido;
  - grupo inativo;
  - item fora do teto;
  - união de grupos;
  - separação por perfil.
- **`GrupoUsuarioService`:** as validações RV1–RV8.
- **Controllers:** para cada linha da tabela 6.3, 403 sem o controle e 200 com ele.

**Já existem (08/10):** `PermissoesUsuarioServiceIntegracaoTest` cobre o cálculo de `/permissoes/me`: grupo padrão, sem grupo, grupo inativo, perfil perdido, dois perfis, item fora do teto, ADMIN com o teto inteiro, DIRETOR por grupo, vínculo no cadastro e vínculo repetido. Desde 04/11, os mesmos testes cobrem os dados das telas (D36): só as liberadas, o teto inteiro do ADMIN com o submódulo, perfil perdido, dois perfis e acesso individual. `PermissaoControllerTest` cobre o login exigido e o formato da resposta. Desde 15/10, `AcessosIndividuaisIntegracaoTest` cobre a seção 4.1: soma com o grupo, valer sem grupo, grupo inativo, as regras de um grupo, as recusas, o grupo individual apagado quando fica vazio e escondido dos endpoints de grupo, o contador da aba Pessoas e pessoas com o mesmo nome. Depois da D22, cobre também passar do teto (com dado sensível), o grupo normal ainda preso ao teto e o catálogo individual. `PerfilOuTelaTest` cobre a D26 pelo CRM: secretaria e diretor entram pelo perfil; o professor só entra depois de ganhar a tela. Desde 04/11, cobre também as áreas do FINANCEIRO, o estorno pelo perfil e pelo controle (D39), a aprovação de preço, o catálogo e a busca de pessoa (D42). `PermissoesUsuarioServiceIntegracaoTest` ganhou o teto do FINANCEIRO, da secretaria e da direção (D37–D40) e a concessão a quem já tem login, com e sem grupo menor (D41). `UsuarioServiceTest` confere que o `concederPerfil` só vincula quando o perfil é novo.

### 8.7 Tela de Usuários (D43–D55)

**Fatia 1, entregue em 16/11:** lista, cabeçalho e login. Pacote `br.com.brain.usuario.gestao`.

| Endpoint | O que faz | Quem |
|---|---|---|
| `GET /usuarios` | Lista paginada no servidor, uma linha por pessoa com login. Filtros: `busca` (nome, nome social, login), `perfil`, `grupoId`, `situacao`, `semAcesso`, `comAcessoIndividual`. Ordena por nome. | A tela `USUARIOS`, ou ADMIN e DIRETOR pelo perfil |
| `GET /usuarios/grupos` | Grupos normais para o filtro | O mesmo |
| `GET /usuarios/{dadosPessoaisId}` | Cabeçalho: login, e-mail pessoal mascarado, perfis, situação, motivo, cadastros de origem e as ações que quem vê pode fazer agora (`acoes`), com o motivo quando não pode | O mesmo |
| `POST /usuarios/{id}/login/desativar` e `…/reativar` | Desativação administrativa e a volta dela (D47) | `USUARIO.LOGIN.GERENCIAR`, alcance (D46), RU1 e RU7 |
| `POST /usuarios/{id}/login/redefinir-senha` | Link de senha para o e-mail pessoal: primeiro acesso para quem não verificou, redefinição para quem já entra (D53). Bloqueia sem e-mail pessoal e no login desativado | O mesmo |

**Situação do login**, em `DadosAutenticacao.getSituacao` e igual no filtro: com motivo, "Desativado"; sem motivo e sem verificação, "Aguardando verificação"; verificado e ativo, "Ativo".

**Sem acesso em um perfil:** perfil da pessoa, menos o ADMIN, sem nenhum grupo ativo dela. Conta o grupo individual. A consulta da seção 8.4 conta também grupos inativos, então não serve para isso.

**RU7:** antes de desativar alguém com ADMIN, o serviço trava os logins de ADMIN (`SELECT ... FOR UPDATE`) e conta os outros ativos e verificados, lendo do banco depois da trava.

**Fatia 2, entregue em 16/11:** perfis e acesso efetivo (D50–D52).

| Endpoint | O que faz | Quem |
|---|---|---|
| `GET /usuarios/{id}/acessos` | Acesso efetivo por perfil, com a origem de cada item e o que o perfil abre direto no servidor | `USUARIO.ACESSOS.VER` |
| `GET /usuarios/{id}/perfis/{perfil}/previa` | O que muda ao conceder (se a pessoa não tem) ou remover (se tem), com o bloqueio quando não pode | `USUARIO.PERFIS.GERENCIAR` |
| `POST /usuarios/{id}/perfis/{perfil}` e `DELETE …` | Concede ou remove o perfil e devolve o detalhe atualizado | `USUARIO.PERFIS.GERENCIAR`, alcance (D46), RU1, U13, RU5 a RU7 |

O detalhe (`GET /usuarios/{id}`) ganhou `secoes` (o que mais quem vê pode abrir) e `perfisDeFuncao` (uma linha por perfil, com o bloqueio de cada uma; vazia sem o controle). A aba Pessoas da tela de grupos marca quem continua no grupo "sem o perfil" (`MembroGrupoDto.semOPerfil`, RU4).

A mudança de perfil vale na hora no servidor, que lê os perfis do banco a cada requisição. O menu da pessoa só muda no próximo login, porque o perfil vai no token.

**Ações de login, entregues em 26/11 (D53–D55).**

| Endpoint | O que faz | Quem |
|---|---|---|
| `GET /usuarios` | Cada linha ganhou `acoes` (o mesmo do detalhe, para o menu da linha), `emailPessoalMascarado` e `ultimoAcesso` | O mesmo de antes |
| `PUT /usuarios/{id}/email-pessoal` | Cadastra ou corrige `dados_pessoais.email` e devolve o detalhe. Recusa o e-mail atual e o de outra pessoa; apaga o código do link pendente. O login não muda | `USUARIO.LOGIN.GERENCIAR`, alcance (D46), RU1 |

`acoes` passou a ser `desativar`, `reativar`, `redefinirSenha` (falso no login desativado e sem e-mail pessoal) e `alterarEmailPessoal`, além do `bloqueio`. Na lista, o controle de quem vê é conferido uma vez por página.

**Sessão do desativado (D54):** `DadosAutenticacao.podeEntrar()` (verificado, ativo e sem motivo) é conferido no `SecurityFilter`, no refresh e no login pelo Google. O login por senha já recusava pelo `isEnabled()`, que deixou de quebrar com `ativo` nulo.

**Acessos individuais e administrador oculto, entregues em 01/12 (D59, D60).**

| Endpoint | O que faz | Quem |
|---|---|---|
| `GET /usuarios/{id}/acessos-individuais?perfil=` | O mesmo de `GET /grupos-usuarios/individuais/{id}`, pela pessoa | `USUARIO.ACESSOS_INDIVIDUAIS.GERENCIAR` |
| `PUT /usuarios/{id}/acessos-individuais?perfil=` | Substitui os acessos individuais do perfil (lista vazia apaga o grupo individual) | O mesmo, RU1 e alcance (D46). Recusa ADMIN e perfil que a pessoa não tem |

Em todos os endpoints de `/usuarios`, quem não é ADMIN não enxerga quem tem ADMIN (D60): a lista o tira e os endpoints por id respondem 404.

**Fatia seguinte:** grupos a partir da pessoa, o redirecionamento da página antiga da aba Pessoas e a página da pessoa sem login. Ficaram para depois, das ações propostas em 26/11: histórico do login (Envers, no molde do histórico de grupos), encerrar sessões sem desativar e o filtro "nunca entrou", que espera o registro de último acesso acumular.

## 9. Frontend

### 9.1 De onde vêm as permissões

- **Busca (D13):** `permissaoApi.minhas()`, em `services/domains/permissoes`, com React Query na chave `queryKeys.permissoes.minhas(dadosPessoaisId)`. O `usePermissoes` faz a busca; como todos os usos compartilham a mesma chave, há uma chamada por carga de página, e não uma por componente.
- **Atualização:** `staleTime` de 5 minutos e nova busca quando a janela recebe foco. O login e o logout recarregam a página inteira, então o cache começa vazio a cada sessão; o F5 também busca de novo. O frontend é só experiência de uso; quem protege de fato é o backend.
- **Invalidação:** depois de qualquer escrita na tela de grupos (`useGrupoUsuarioMutations`), porque quem edita pode estar no grupo editado.
- **Dados das telas (D36):** chegam na mesma resposta e ficam no mesmo cache, e o tipo está em `PermissoesUsuarioResponse`, mas nenhuma tela os usa ainda: o `usePermissoes` lê só as listas de códigos.

### 9.2 `usePermissoes` passa a ler do servidor

O [usePermissoes.tsx](../frontend/src/hooks/usePermissoes.tsx) já existe, com a filosofia certa ("as telas devem perguntar o que você pode, não quem você é") e um mapa estático capacidade → perfis. Ele continua sendo o único ponto de consulta; muda só a origem dos dados:

```ts
const { carregando, podeTela, podeControle } = usePermissoes(); // do perfil ativo
podeControle(CONTROLES.EVENTO_GERENCIAR);
```

- `criarEvento` vira `podeControle(EVENTO.GERENCIAR)`, e `incluirNaFichaMedica` vira `podeControle(FICHA_MEDICA.INCLUIR)`.
- `atuarPorAlunoVinculado` não é permissão, e sim identidade (perfil ativo RESPONSAVEL). Sai do hook e fica no `useContextoAluno`, que já o renomeia para `ehResponsavel`.
- `gerenciarMateriais`, `criarComunicado` e `editarFichaMedica` não são usados em lugar nenhum e saem (ver a seção 12).
- Os códigos ficam em `constants/permissoes.ts`: `TelaCodigo = keyof typeof RoutesEnum`, e `CONTROLES` como um objeto `as const`.
- Para um controle só, há o atalho `usePermissao(CONTROLES.X)` e o componente `<Permissao controle={…}>` (ou `tela={…}`), que mostra o conteúdo só com a permissão, com um `fallback` opcional.
- Enquanto as permissões carregam, `podeTela` e `podeControle` respondem `false`: o botão aparece quando a resposta chega. `podeTelaEmAlgumPerfil` responde pela união dos perfis e é usado só pela guarda de rota.

### 9.3 Menu e guarda de rota

- **Código da tela = chave do `RoutesEnum`.** O `codigoDaTela(rota)` deriva o código do `router` de cada entrada, então não precisa de campo novo. As entradas fora do catálogo ganham `livre: true`: início, perfil próprio, `/grupos-usuarios`, `/sem-acesso` e as entradas ainda sem página (`/usuarios`, `/configuracoes`, `/ficha-medica/cadastro`, `/dashAluno/inicio`, seção 6.2).
- **Menu (perfil ativo).** `getMenuRoutes`, `getRoutesByModule`, `getRoutesWithoutModule` e `getMenuModules` recebem o predicado `podeVerRota` do `usePermissoes`: `rota.livre || telas do perfil ativo têm o código`. O filtro por `roles` continua, porque define a variante da tela por perfil.
  - **Entrada emprestada (D22):** se o perfil ativo ganhou uma tela que não tem entrada para ele no `routesConfig`, vale a entrada que a rota tem no menu de outro perfil (a primeira com `isShowMenu`), com o ícone e o módulo de lá. Uma lista de alunos liberada para a secretaria aparece em "Cadastros", como no ADMIN. Rota livre não se empresta, e sem o predicado (sem as permissões) nada é emprestado.
- **Middleware (edge, D25).** Continua checando login e expiração do token, mas não as telas, que ele não conhece: tela do catálogo passa só com o login, e a guarda decide. Rota livre continua presa ao perfil (`roles`), e rota fora do `routesConfig` continua bloqueada para todos. A rota inicial vem de `rotaInicialDoPerfil`.
- **Guarda de tela (união dos perfis).** O `GuardaDeTela`, no layout privado, resolve a rota atual pelo **prefixo mais longo** (`findRouteByPath`) e exige que a tela esteja liberada em **algum** perfil da pessoa, como o middleware e o backend fazem. O menu mostra só o perfil ativo, mas uma URL digitada de outro perfil da mesma pessoa abre.
  - Enquanto as permissões carregam, ele mostra um carregamento sem renderizar a página.
  - Tela não liberada: redireciona com `rotaPermitidaDoPerfil(perfilAtivo)`. Vai para a rota inicial do perfil, se ela estiver liberada; senão, para a primeira rota de menu liberada; senão, para `/sem-acesso`. Como nunca devolve uma rota bloqueada, não há loop quando a rota inicial (ex.: `/secretaria/matriculas`) não foi concedida.
  - Se `GET /permissoes/me` falhar, mostra o erro com "Tentar de novo", em vez de bloquear ou liberar.
  - É o prefixo mais longo que barra `/comunicados/cadastro` para quem só tem `/comunicados` (seção 12, item 5). O middleware continua aceitando qualquer prefixo.
- **Rota inicial.** O middleware e a guarda usam a mesma `rotaInicialDoPerfil`. Os dois `switch` de destino depois do login (`(public)/login/page.tsx` e `useGoogleLogin.tsx`) ainda têm regras próprias, e o middleware corrige o destino deles. Passá-los para `rotaInicialDoPerfil` é limpeza pendente, sem efeito para o usuário.
- **Página `/sem-acesso`.** É uma rota livre, com o texto: "Você ainda não tem acesso às telas deste perfil. Fale com a direção da escola para ser incluído em um grupo de acesso." Para quem tem mais de um perfil, sugere trocar no seletor.

### 9.4 Checks por perfil que viram permissão

Todos feitos em 08/10.

| Onde | Antes | Agora |
|---|---|---|
| [aluno/detalhe/[id]](../frontend/src/app/(private)/aluno/detalhe/[id]/page.tsx) | `SECOES_POR_PERFIL`, `FICHA_MEDICA_ROLES`, `FICHA_MEDICA_EDICAO_ROLES`, `SITUACAO_FAMILIAR_*`, `ATENDIMENTO_*`, `PRODUTOS_ROLES` | Os controles da tabela 6.3. Ex.: as seções "Dados cadastrais" e "Responsáveis" ← `ALUNO.DADOS_PESSOAIS.VER`; a aba e o resumo da ficha ← `FICHA_MEDICA.VER`. |
| `calendario` | `usePermissoes().criarEvento` | `EVENTO.GERENCIAR` |
| `responsavel/ficha-medica` | `usePermissoes().incluirNaFichaMedica` | `FICHA_MEDICA.INCLUIR` |
| `materiais-complementares` (página do professor) | sem checagem | `MATERIAL_COMPLEMENTAR.PUBLICAR` |
| `aluno/detalhe/[id]` (ações) | `isAdmin` | "Editar" ← `ALUNO.EDITAR`; "Matricular" e "Desmatricular" ← `ALUNO.MATRICULA.ALTERAR` |
| `AlunosView` (lista do ADMIN) | `isAdminCrud` | "Novo" e "Editar" ← `ALUNO.EDITAR`; "Excluir" ← `ALUNO.EXCLUIR`. A condição `!listaExterna && !compacto` continua. |
| `comunicados` | `PERFIS_QUE_PUBLICAM` e `podeGerenciar` | Publicar ← `podeTela('COMUNICADOS_CADASTRO')`. Gerenciar ← ter essa tela e (`COMUNICADO.GERENCIAR_TODOS` ou ser o autor). |

Em 04/11 entrou mais um: o botão "Estornar" do carnê, que aparecia para todos, passou a depender de `PAGAMENTO.ESTORNAR` (D39).

No merge de 29/10, os testes de perfil que a main acrescentou para o diretor nessas mesmas telas (ficha médica, produtos, CRUD da lista, comunicados, eventos) ficaram de fora do código. O que eles decidiam entrou no teto do DIRETOR (D35).

Continuam decididos por perfil (RP7):

- o dashboard em `/`;
- a fila em `/comunicacao`;
- as páginas de materiais complementares;
- o seletor de aluno do responsável;
- as disciplinas do professor no detalhe do aluno;
- as regras da secretaria e da direção no calendário: as duas só criam eventos institucionais (reunião, feriado, outro). A main estendeu ao diretor a regra que era só da secretaria (`isSecretario`), e no merge ela continuou sendo regra de perfil;
- as seções de ocorrências e boletim na ficha do aluno, que o FINANCEIRO não vê (D38);
- a categoria RH;
- a busca no servidor da orientação (`AlunosView`).

### 9.5 Tela de grupos (`/grupos-usuarios`)

**Lista:**

- Os grupos aparecem agrupados por perfil, com nome, número de membros, situação e o selo "Padrão".
- Há filtros por perfil e por situação.
- O botão "Novo grupo" pede o perfil (que não muda depois), o nome e a descrição.

**Detalhe (`/grupos-usuarios/[id]`):**

- **Aba Acessos:**
  - mostra as telas do teto do perfil agrupadas por módulo, na ordem do menu (D34). Cada módulo vira uma seção com o nome, a contagem ("3 de 4 telas liberadas") e os botões Liberar e Retirar só daquele módulo. Os setores de Cadastros aparecem como subtítulos dentro da seção, e a ordem é alfabética dentro de cada um. As telas sem módulo ficam em "Outras telas", no fim. Quando nada à vista tem módulo (um perfil sem módulos no menu, ou uma busca que só achou telas soltas), a lista continua única, como na D12. O agrupamento fica em `grupos-usuarios/modulos.ts`;
  - cada linha tem uma caixa de seleção para liberar a tela, o ícone que ela tem no menu (`iconeDaTela`, a partir do `routesConfig`), o nome e a rota;
  - há busca por tela, rota ou ação, sem diferenciar acentos, e um filtro "Todas / Liberadas / Não liberadas". Quando a busca acha uma ação, a linha da tela dela abre sozinha;
  - "Liberar todas" e "Retirar todas" valem para o que a busca e o filtro estão mostrando ("Liberar as 5 exibidas");
  - as ações da tela ficam numa parte que se expande ("O que pode fazer aqui"), com o contador "2 de 3 ações". Elas ficam desabilitadas enquanto a tela não estiver liberada, e liberar uma tela que tem ações abre a linha dela;
  - os controles sem tela (`ALUNO.DADOS_PESSOAIS.VER`, `ALUNO.EDITAR`) ficam num bloco ao fim da lista, "Valem em qualquer tela";
  - as dependências são marcadas automaticamente e aparecem em linguagem simples ("Para funcionar, precisa de: …");
  - salvar envia tudo de uma vez (`PUT …/acessos`). Enquanto houver alteração, a barra com Descartar e Salvar fica fixa no rodapé e mostra o que foi marcado ou desmarcado junto.
- **Aba Pessoas:** mostra os membros e uma busca de candidatos (só quem tem o perfil). Ao remover alguém, a tela avisa que, sem outro grupo do perfil, a pessoa fica só com os acessos individuais que tiver (D2, D21).
  - Quem tem acesso individual ganha o selo "+2 individuais", que conta só o que ela tem além dos grupos ativos.
  - Cada linha tem o botão "Acessos individuais", que abre a página da pessoa.

**Acessos individuais (`/grupos-usuarios/[id]/pessoas/[dadosPessoaisId]`):**

- O perfil é o do grupo de onde se chegou. Os acessos individuais valem pelo perfil, e não pelo grupo: abrir pela aba Pessoas de outro grupo do mesmo perfil mostra a mesma coisa.
- Mostra os grupos da pessoa no perfil, com links (os inativos marcados) e, se ela não tiver nenhum grupo ativo, avisa que só os acessos individuais valem.
- Usa a mesma lista da aba Acessos (`EditorAcessos`), com o catálogo inteiro do sistema (D22), agrupada por módulo da mesma forma (D34):
  - o que é de fora do perfil leva a etiqueta "De outro perfil", e os controles de dado sensível levam "Dado sensível" (D23). Esta segunda etiqueta aparece também nos grupos da orientação;
  - o que já vem de um grupo aparece marcado, travado e com "Vem do grupo …". Ao passar o mouse, o tooltip diz "Bloqueada: esta tela já está liberada no grupo …. Para mudar, edite o grupo.";
  - as ações de uma tela que vem do grupo podem ser marcadas sem liberar a tela de novo.
- Não há "Liberar todas" nem "Retirar todas", nem os botões de módulo: acesso individual é exceção de poucos itens.
- O contador mostra só os individuais ("Individuais: 1 tela e 1 ação").
- **Ações:**
  - **Duplicar** cria um grupo novo com os mesmos acessos. É o jeito rápido de montar um grupo restrito a partir do padrão.
  - **Desativar** e **Excluir** não aparecem no grupo padrão.
  - **Histórico** (só com `GRUPO_USUARIO.HISTORICO.VER`) abre um modal com as alterações do grupo, a mais recente no topo e "Carregar mais" de 20 em 20. Cada item mostra data, autor e o que mudou. O que veio do seed não tem revisão: o histórico começa na primeira alteração pela tela. Fica para depois: histórico dos acessos individuais e dos grupos excluídos.

**Aba "Por tela" (D27):** na lista, ao lado de "Por grupo". Um campo de busca escolhe a tela, com as opções agrupadas por "Módulo › Submódulo" e "Outras telas" no fim. O grid mostra quem libera a tela hoje: grupos normais e acessos individuais de qualquer perfil, com o chip "Grupo" ou "Individual", o perfil, a situação e o link para o grupo. O filtro Situação começa em Ativos.

**Visibilidade:** a tela é uma rota livre de ADMIN e DIRETOR (D3). Desde a D35 o `routesConfig` declara os dois perfis, porque o diretor não herda mais as entradas do ADMIN.

**Aviso fixo:** no topo da lista e do detalhe, "Os acessos configurados aqui já valem para o menu e as telas de cada pessoa. O bloqueio também no servidor ainda será feito." Até 08/10 o aviso dizia que os acessos ainda não estavam em vigor (D10).

### 9.6 DIRETOR no frontend

Até 15/10, o [perfis.ts](../frontend/src/utils/perfis.ts) trocava DIRETOR por ADMIN no `parseRoles` (`PERFIL_ALIAS`, desde `f2c7c91`). Em 08/10 (D14) o DIRETOR virou perfil de verdade: está no `UserRoleEnum` e na `PRECEDENCIA_PERFIL`, logo depois do ADMIN, porque `GET /permissoes/me` responde pela chave do perfil real e porque o diretor passa por grupos (D8), sem ser superusuário (D3). A troca saiu do `parseRoles`, mas continuou no roteamento: o `routesConfig` declarava as entradas em `ROTAS` e exportava `ROUTES` com DIRETOR acrescentado a toda entrada do ADMIN.

**Área própria (D35, 29/10).** A main fez o mesmo caminho em paralelo e deu ao diretor uma área: o painel em `/`, Gestão Escolar (professores e ano letivo), Rotinas Acadêmicas (calendário), Relatórios (acompanhamento por turma) e, em Cadastros, as mesmas telas do ADMIN, agora declaradas para os dois. No merge:

- **A herança acabou.** O `ROUTES` voltou a ser a lista declarada, igual à da main. O diretor vê o que as entradas dele dizem, filtrado pelas permissões como qualquer perfil.
- **Rota inicial:** `/`, onde fica o painel dele (`rotaInicialDoPerfil`, o middleware e o breadcrumb). `/admin` ficou só do ADMIN.
- **Mapas por perfil:** o seletor de perfil usa o ícone que a main deu ao diretor. A lista de alunos usa as colunas de cadastro, e quem tem o CRUD continua sendo decidido pelos controles.
- **`/grupos-usuarios`:** a entrada declara ADMIN e DIRETOR.
- **Teto:** a V125 trocou o teto do diretor pelo que a main mostra a ele (seções 6.1 e 6.3).

No backend, o cadastro de diretor com login continua todo comentado em [DiretorService.java](../backend/src/main/java/br/com/brain/diretor/DiretorService.java). Nenhum outro ponto do código concede o perfil DIRETOR. Hoje, um diretor com login só existe se for criado direto no banco.

### 9.7 FINANCEIRO no frontend

O perfil veio da main em 04/11, com os enums e a precedência (acima de SECRETARIO). No merge:

- **Rota inicial:** `/secretaria/financeiro`, em `rotaInicialDoPerfil`. O `switch` que a main acrescentou ao middleware saiu junto com os outros (seção 9.3).
- **Rotas:** além do financeiro, do catálogo e das filas de aprovação, ele entra em `/aluno/lista`, `/aluno/detalhe` e `/perfil`. Os comentários da main prometem as três, mas o middleware lê o `routesConfig`, e não o `ROLE_ROUTES`, onde ela as declarou (D38).
- **Ficha do aluno:** vê dados cadastrais e responsáveis, pelo controle `ALUNO.DADOS_PESSOAIS.VER`. Ocorrências e boletim somem no perfil ativo FINANCEIRO, e as notas e anotações nem são buscadas. Quem acumula perfis vê tudo ao navegar como secretaria.
- **Tela de grupos:** o perfil entrou no `PERFIS_COM_GRUPO`, logo depois de SECRETARIO.

**Menu.** Com as filas de aprovação, o menu passou da largura da tela: no ADMIN até 1440 px, no DIRETOR até 1366 px e no SECRETARIO em 1280 px. O sino e o avatar iam para fora, e não há como rolar até eles. Agora o menu quebra em mais uma linha quando falta espaço ([appBar.tsx](../frontend/src/components/appBar/appBar.tsx)). A barra fica com até 79 px, abaixo dos 80 px em que o conteúdo começa. Agrupar as telas de dinheiro num módulo encolheria o menu, mas muda o que a secretaria vê e diverge da main, então ficou para decidir depois.

### 9.8 Tela de Usuários (`/usuarios`)

- **Lista** ([page.tsx](../frontend/src/app/(private)/usuarios/page.tsx)): busca, filtros e paginação no servidor, no padrão das listas da tela de grupos. Cada linha mostra perfis, grupos (o inativo tracejado), o selo "Acesso individual", o alerta "Sem acesso em PERFIL" e a situação do login.
- **Página da pessoa** (`/usuarios/[dadosPessoaisId]`): cabeçalho e a seção Login. Os botões vêm de `acoes`, calculado no servidor; quando não há o que fazer, aparece o motivo (o próprio login, fora do alcance, sem permissão). "Redefinir senha" é um botão só (D53); o diálogo diz qual link vai e para onde. O e-mail pessoal tem "Cadastrar" ou "Alterar" ([DialogoEmailPessoal.tsx](../frontend/src/app/(private)/usuarios/[dadosPessoaisId]/_components/DialogoEmailPessoal.tsx)), e o último acesso aparece entre os dados de login.
- **Menu da linha e exportação (D53, D55):** os três pontinhos de cada linha abrem "Ver detalhes" e as ações de login, com o mesmo diálogo do detalhe ([acoesLogin.tsx](../frontend/src/app/(private)/usuarios/acoesLogin.tsx)). Sem e-mail pessoal, "Redefinir senha" aparece desabilitado com o motivo; com `bloqueio`, o menu mostra o motivo. "Exportar" baixa o CSV de todos os usuários do filtro, de 200 em 200 ([exportarUsuarios.ts](../frontend/src/app/(private)/usuarios/exportarUsuarios.ts)).
- **Novo usuário (D57):** botão no topo da lista ([NovoUsuarioMenu.tsx](../frontend/src/app/(private)/usuarios/NovoUsuarioMenu.tsx)), filtrado por `podeTelaEmAlgumPerfil`, a mesma regra da guarda de rota. Os cadastros de aluno, professor e secretário voltam por `destinoDeVolta`.
- **Sessão encerrada (D54):** o `axiosHttpClient` chama `logout("/login?sessao=desativada")` ao receber 401 `LOGIN_DESATIVADO`, e a tela de login mostra o aviso.
- **Perfis** (quem tem `USUARIO.PERFIS.GERENCIAR`): uma linha por perfil, com Conceder ou Remover; o botão desabilitado explica o bloqueio. Cada ação abre um diálogo com a prévia do servidor antes de confirmar.
- **Acesso efetivo** (quem tem `USUARIO.ACESSOS.VER`): uma aba por perfil, com os grupos (o inativo marcado), as telas por módulo e as ações, cada uma com os chips de origem, e o que o perfil abre direto no servidor.
- **Menu:** a entrada `USUARIOS` perdeu o `livre` e declara ADMIN, DIRETOR e SECRETARIO. A secretaria só a vê se a escola liberar a tela num grupo dela (D45).
- **Login:** o botão "Esqueci a senha" abre um diálogo com escola e e-mail. Depois do login, cada perfil vai para `rotaInicialDoPerfil`, a mesma do middleware; o `switch` antigo lia só o primeiro perfil. O painel em `/` manda para a rota inicial quem não tem painel ali (ADMIN, SECRETARIO, FINANCEIRO).
- **Acessos individuais (D59):** aba na página da pessoa ([AbaAcessosIndividuais.tsx](../frontend/src/app/(private)/usuarios/[dadosPessoaisId]/_components/AbaAcessosIndividuais.tsx)), com o `EditorAcessos` da tela de grupos e um seletor de perfil quando há mais de um. Aparece quando o detalhe traz `acessosIndividuais`.
- **Tela Escola (D58):** só no menu do ADMIN. A seção Logomarca ([SecaoLogomarca.tsx](../frontend/src/app/(private)/escola/SecaoLogomarca.tsx)) envia e remove na hora, fora do Salvar do formulário. A [MarcaDaEscola](../frontend/src/components/appBar/MarcaDaEscola.tsx) mostra a logomarca com o nome embaixo, ou só o nome; se o link falhar, cai para o nome.
- **Página pública `/nova-senha`:** lê o token, mostra se é primeiro acesso ou redefinição e salva a senha (mínimo de 8 caracteres).

## 10. Telas e controles novos (convenção)

1. **Página nova.** Continua entrando no `RoutesEnum` e no `routesConfig`, como hoje. Se não for livre, a mesma PR traz uma migration com a tela, o teto e a concessão aos grupos padrão:

   ```sql
   INSERT INTO telas (codigo, nome, rota, exibir_menu, criado_em)
   VALUES ('BOLETIM', 'Boletim', '/boletim', TRUE, NOW());

   -- Só se a entrada do routesConfig tiver moduleMenu (e section): o nível mais baixo.
   UPDATE telas SET modulo_id = (SELECT id FROM modulos WHERE codigo = 'RELATORIOS')
   WHERE codigo = 'BOLETIM';

   INSERT INTO telas_perfis (tela_id, perfil_id)
   SELECT t.id, p.id FROM telas t, perfis p
   WHERE t.codigo = 'BOLETIM' AND p.nome IN ('ESTUDANTE', 'RESPONSAVEL');

   INSERT INTO grupos_usuarios_telas (grupo_usuario_id, tela_id, criado_em)
   SELECT g.id, tp.tela_id, NOW()
   FROM grupos_usuarios g
   JOIN telas_perfis tp ON tp.perfil_id = g.perfil_id
   JOIN telas t ON t.id = tp.tela_id AND t.codigo = 'BOLETIM'
   WHERE g.padrao = TRUE;
   ```

   O ADMIN não tem grupo: recebe a tela nova se o teto tiver uma linha para o perfil ADMIN. Entre os grupos, só os padrão recebem a tela nova, a não ser que a decisão da tela diga outra coisa (a de Usuários fica fora do padrão da secretaria, D45). Os grupos personalizados foram restringidos de propósito, e quem os mantém decide se libera ou não. Sem essa regra, cada escola teria que liberar à mão toda funcionalidade nova.
2. **Controle novo.** Segue o mesmo padrão em `controles`, `controles_perfis` e `grupos_usuarios_controles`, e ganha a constante em `CodigosPermissao` (Java) e em `CONTROLES` (TS).
3. **Módulo novo.** Entra no `RoutesModuleEnum` (ou no `RoutesSectionEnum`, se for setor) e no `MODULE_CONFIG` (ou `SECTION_CONFIG`). A mesma PR traz uma migration com a linha em `modulos` e o `modulo_id` das telas que mudam de lugar.
4. **Perfil novo.** Além dos enums, a mesma PR traz uma migration com o teto e o grupo padrão (a V121 só cria grupo para os perfis que já existem nela), a entrada no `PERFIS_COM_GRUPO` e o caso em `rotaInicialDoPerfil`, se a rota inicial não for `/`.
5. **Proteção contra esquecimento.** O teste de consistência (seção 8.6) quebra se algum desses lugares ficar desatualizado. Desde 29/10, isso inclui página nova no `routesConfig` sem tela no catálogo, perfil novo numa rota sem o teto correspondente e módulo diferente do menu. Desde 04/11, também perfil sem grupo padrão ou fora do `PERFIS_COM_GRUPO`. Um merge que traga telas de outra branch é pego aqui.

## 11. Fases de entrega

| Fase | Entrega | Muda algo para o usuário? |
|---|---|---|
| F0 | Fechar `/usuario/**`; habilitar `@EnableMethodSecurity`. | Não, exceto para chamadas anônimas a `/usuario`. |
| F1 | Migration V121 (era V111), entidades, `PermissaoService`, `GET /permissoes/me`, vínculo automático e testes de consistência. **Feito:** migration, entidades e testes (06/10); `/permissoes/me` e vínculo automático (08/10). **Fica para a F3:** `PermissaoService` e `PermissaoGuard`, que só servem à proteção no backend. | Não. |
| F2 | Frontend lendo as permissões: `usePermissoes`, menu, guarda de rota, `/sem-acesso`, rota padrão única e os checks da tabela 9.4. DIRETOR como perfil de verdade, com a herança de rotas (seção 9.6). **Feito em 08/10**, menos a troca dos `switch` do login pela rota inicial única (seção 9.3). | Para quem está no grupo padrão, só as mudanças intencionais da seção 12 (itens 5 e 8). Quem está sem grupo vai para `/sem-acesso` (D15). |
| F3 | Backend protegendo os controles da tabela 6.3; endpoints de gestão; tela de grupos. **Adiantado em 06/10 (D10):** endpoints de gestão e tela de grupos. **Falta:** a proteção no backend. | Sim: as escolas passam a montar grupos. |
| F4 | Escritas restantes, por domínio (179 endpoints em 46 controllers); remover o `permitAll("/**")`. | Endpoints chamados sem permissão passam a responder 403. |

A fase F3 juntava, de propósito, a tela de grupos com a proteção no backend: se a tela fosse liberada antes, "tirar a ficha médica de um grupo" esconderia só a aba, e a API continuaria respondendo. Com a D10 a tela veio antes, e com a F2 o frontend já obedece aos grupos. Até a F3, esse risco continua: quem conhece a API ainda consegue o que o grupo não libera. O aviso fixo da tela de grupos diz isso (seção 9.5).

O DIRETOR virou perfil de verdade na F2, e não depois, porque é nela que o front passa a buscar as permissões pela chave do perfil real. Com a troca DIRETOR→ADMIN, o diretor ficaria sem nenhuma tela.

## 12. Divergências encontradas

O seed reproduz o comportamento de hoje, inclusive nestes pontos. Cada um é uma decisão separada:

1. **ESTUDANTE cria evento.** `usePermissoes.criarEvento` inclui ESTUDANTE, e o próprio comentário no código diz "provavelmente é bug". Para corrigir, basta tirar ESTUDANTE do teto de `EVENTO.GERENCIAR` na migration.
2. **Categoria "Atualização RH".** O formulário esconde a categoria só da secretaria. O comentário diz que ela é restrita a Admin/RH, mas a orientação publica nela hoje e o backend não valida.
3. **Capacidades sem uso em `usePermissoes`.** `criarComunicado` e `editarFichaMedica` não incluem ORIENTADOR e divergem das constantes das telas, que são o que de fato roda. O seed segue as telas. `gerenciarMateriais` também não é usado.
4. **Rotas órfãs** (seção 6.2). São páginas que o middleware bloqueia para todos e entradas de menu sem página. Ficam fora do catálogo; falta decidir se saem do código ou se entram no catálogo.
5. **Mudança intencional na fase F2 (em vigor desde 08/10).** Com o prefixo mais longo da guarda de tela, ESTUDANTE, PROFESSOR e RESPONSAVEL não conseguem mais abrir `/comunicados/cadastro` digitando a URL.
6. **Dados pessoais para quem tem mais de um perfil.** Com o controle, a view de `GET /aluno/{id}` deixa de depender da ordem dos perfis (`findFirst`).
7. **Excluir aluno não funciona hoje.** O botão "Excluir" da lista chama `DELETE /aluno/{id}`, que não existe no `AlunoController`. O controle `ALUNO.EXCLUIR` só reproduz a visibilidade do botão; falta decidir se o endpoint deve ser criado ou se o botão sai.
8. **Mudança intencional: diretor gerenciando comunicados de outros autores.** Hoje o front mostra ao diretor os botões de editar e remover em todos os comunicados (pela troca DIRETOR→ADMIN), mas o backend recusa, porque `verificarPermissaoDeEdicao` testa o perfil ADMIN real. Com `COMUNICADO.GERENCIAR_TODOS`, front e backend passam a concordar: o diretor consegue. **Até a F3 ainda não concordam:** o front já mostra os botões ao diretor pelo controle, e o backend continua recusando, porque `verificarPermissaoDeEdicao` ainda testa o perfil ADMIN.
9. **Secretaria sem o botão "Editar" no detalhe do aluno.** Ela tem a tela de cadastro (`ALUNO_CADASTRO`), mas o botão no detalhe só aparece para o ADMIN; o seed mantém isso (`ALUNO.EDITAR` sem SECRETARIO no teto). Se a secretaria deve editar dali, basta incluí-la no teto e no grupo padrão.
10. **Diretor edita aluno pela lista e pelo detalhe.** Na main, o CRUD da lista de alunos é de ADMIN e DIRETOR, mas o botão "Editar" do detalhe é só do ADMIN. `ALUNO.EDITAR` vale nos dois lugares, e o diretor ficou com ele (D35), então passa a ver o "Editar" também no detalhe. "Matricular" e "Desmatricular" seguem a main e saíram do teto dele.
11. **FINANCEIRO na ficha do aluno (D38).** Na main, os comentários dizem que ele abre a lista e a ficha, mas ele não está nessas rotas e o middleware o redireciona. O mesmo acontece com `/perfil`. Aqui as rotas foram incluídas. Vale avisar quem cuida da main. Se ela corrigir, as seções da ficha precisam continuar restritas, porque aqui ocorrências e boletim aparecem para todos que abrem a tela, menos para esse perfil.
12. **Direção na fila de bolsa (D40).** A main mostra a fila só a SECRETARIO e FINANCEIRO, mas a V118 diz que "a direção abre a tela", e `/bolsas/**` aceita DIRETOR e ADMIN. Aqui os dois receberam a tela. Vale avisar quem cuida da main.
13. **Estorno sem tela para a direção.** O backend aceita FINANCEIRO, DIRETOR e ADMIN, mas `SECRETARIA_FINANCEIRO` não é de DIRETOR nem de ADMIN, na main e aqui. Na prática, só o FINANCEIRO estorna pela tela. Dar a tela à direção é uma decisão à parte.
14. **Áreas que continuam só por perfil.** `/secretario/**`, `/diretor/**` e a escrita de `/anos-letivos/**` têm telas no catálogo, mas não passaram para "perfil OU tela". Quem recebe uma dessas telas por acesso individual abre a página e toma 403 até a F3 ou até elas entrarem na D42.

## 13. Fora do escopo

- Recorte de dados por unidade (D7).
- Regras por perfil e por dono do dado (RP7).
- Cadastro de diretor com login. É pré-requisito da seção 9.6 e merece uma spec própria.
- Acesso individual que retira o que um grupo dá (D20) ou que vence numa data (D21).
- Fazer as telas pessoais funcionarem para quem não é o dono do dado (D22): Minhas turmas, Contracheque e Diário dependem de a pessoa ser professor; Minhas aulas, de ser aluno; e as telas do responsável, de ter filhos vinculados.
- Na tela de Usuários: criar login para quem foi cadastrado sem login (U11), conceder COORDENADOR e RECURSOS_HUMANOS (U15, até existirem no frontend), forçar logout na troca de perfil e corrigir o código que usa o "primeiro perfil" da pessoa (conversa e view do aluno).
