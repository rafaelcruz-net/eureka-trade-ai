# Regras — U5 `u5-admin`

Base: `functional-design-questions.md` desta pasta (Q1, Q2 e Q4 a Q7 com a recomendada; Q3 B, Q8 C, Q9 B, Q10 A, Q11 A e Q12 A, decisão do fundador em 2026-12-15) [Q1] [Q2] [Q3], `inception/requirements-analysis/requirements.md` (FR1, FR2, FR20 a FR23; NFR1, NFR2, NFR9 a NFR15), `inception/user-stories/stories.md` (US5.1 a US5.4 e US1.6), `inception/domain-design/components.md` (`AdminShell`, `AdminScreens`), `inception/contract-design/contract-summary.md` (C4, C5), `ideation/rough-mockups/wireframes.md` (telas do `apps/admin`), as 20 pranchetas `Admin*`, a lista fechada de desvios e `team.md` e `project.md` (Testing Posture, Code Style, Mandated e Forbidden), conferidos no código do commit `c5ec61a` [desc] [scope].

É uma Unit `ui`: as regras são de layout, texto e prova da entrada, da moldura e das telas do `apps/admin`, sem entidade de domínio nova e sem mudança na API, no banco, no contrato `openapi-admin.yaml` ou no comportamento do admin. Não há `entities.md`.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q3]: as perguntas de `functional-design-questions.md`, nesta pasta; as Q4 a Q12 são citadas como "Q4" a "Q12".

## Regras

```yaml
rules:
  # BR1 — Moldura do admin (AdminNav, AdminTop, AdminRealTabs; FR20)
  - id: BR1.1
    statement: 'O topo segue AdminTop: o único h1 da tela (PageHeading, com o id de hoje), o selo REAL dentro do h1 nas telas do REAL e, à direita, "Tema escuro", "Administrador <carteira>" e "Sair", com os data-testid de hoje. Pela Q1 (A), o "Administração" (admin-area) sai do topo e continua só no menu, abaixo de "MemeTrade Admin", e no painel lateral abaixo de 1280 px. As duas linhas abaixo de 1280 px e o topo sticky só a partir de 1280 px, da U1, não mudam.'
    category: constraint
    applies_to: AdminLayout, messages.app
    trigger: qualquer tela com sessão
    logic: 'SE a tela tem moldura ENTÃO o topo tem o h1, o selo quando a tela o passa e as três ações; o texto da área fica só no menu'
    violation: 'o AdminFrame.test.tsx (casos ajustados) e a comparação lado a lado reprovam'
    source: FR20, FR20.1, AC5.1.1, AC5.1.2, Q1
  - id: BR1.2
    statement: 'O selo das telas do REAL (RealLabel, admin-real-badge) mostra só "REAL", na variante real do Badge do kit; o "◆" sai, como no web (Q1 da U4). O selo continua dentro do h1, pelo titleTag do AdminShell (contrato C4).'
    category: constraint
    applies_to: RealLabel, RealSection
    trigger: abertura de uma tela do REAL
    logic: 'SE a tela é do REAL ENTÃO o h1 leva o selo com o texto REAL e nenhum filho aria-hidden'
    violation: 'o real-admin.test.tsx (casos do selo ajustados) e a comparação lado a lado reprovam'
    source: FR20.1, AC5.1.2
  - id: BR1.3
    statement: 'As abas do REAL seguem AdminRealTabs: a navegação tem o nome acessível "Áreas do REAL" (texto novo do catálogo do REAL; hoje "REAL"), os cinco links Usuários, Tokens bloqueados, Kill switch REAL, Divergências e Restauração, nessa ordem, com aria-current="page" na aba atual e os admin-real-nav-* de hoje; o trilho em pílulas da U3 do intent 261210-restyle-v2 continua. Nas telas Usuários e Detalhe do usuário, a aba atual é Usuários.'
    category: constraint
    applies_to: RealSection, adminRealMessages
    trigger: abertura de uma tela do REAL
    logic: 'SE a rota é de uma parte do REAL ENTÃO a aba dela leva aria-current="page"; SE é /real/usuarios/[id] ENTÃO a aba atual é Usuários'
    violation: 'o real-admin.test.tsx (caso das abas), o real-ui (caso 5, que clica admin-real-nav-*) e a comparação reprovam'
    source: FR20.1, AC5.1.2
  - id: BR1.4
    statement: 'A nota fixa "Sem acesso a ledger, operações ou carteira completa dos convidados…" (admin-no-personal-data, texto de hoje) fica logo abaixo da linha do h1, no topo, em 13 px na cor discreta, com um id, e o h1 a referencia por aria-describedby (desvio nº 17). Para isso o PageHeading do kit ganha a propriedade opcional describedBy, igual nos dois apps (paridade); sem ela, nada muda no h1 do web.'
    category: constraint
    applies_to: AdminLayout, PageHeading (os dois apps)
    trigger: qualquer tela com sessão
    logic: 'SE a moldura desenha o h1 ENTÃO o h1 tem aria-describedby com o id da nota'
    violation: 'o AdminFrame.test.tsx (caso novo), o page-heading.test.tsx e o parity.test.ts reprovam'
    source: FR20.2, AC5.1.3
  - id: BR1.5
    statement: 'O rodapé legal (SiteFooter, site-footer, com "Termos de uso" e "Privacidade") continua no fim do conteúdo de toda tela com sessão, dentro de <footer>, como a U1 deixou (desvio nº 18).'
    category: constraint
    applies_to: AdminLayout, SiteFooter
    trigger: qualquer tela com sessão
    logic: 'SE a tela tem moldura ENTÃO o rodapé é o último bloco'
    violation: 'o SiteFooter.test.tsx e o AdminFrame.test.tsx reprovam'
    source: FR20.3, AC5.1.4
  - id: BR1.6
    statement: 'O menu segue AdminNav, como a U1 deixou: a marca grafite "M", "MemeTrade Admin", "Administração" e os oito itens Estado, Convites, Kill switch, REAL, Feedback, Pedidos LGPD, Filtro padrão e Metas do beta, nessa ordem, com os ícones do lucide-react (aria-hidden, traço 1,8), aria-current="page" no item atual e os admin-nav-* de hoje; o conteúdo vai até 1180 px (hoje 1200 px), exceto no Feedback e nos Termos (960 px) e no registro de pedido (760 px), como as pranchetas; a moldura limita o main a 1180 px e cada tela mais estreita limita a própria section por classe, nunca por style.'
    category: constraint
    applies_to: AdminNav, AdminLayout (main)
    trigger: qualquer tela com sessão
    logic: 'SE a rota é a de um item ou de uma sub-rota dele ENTÃO esse item leva aria-current="page"'
    violation: 'o AdminFrame.test.tsx e os specs que clicam admin-nav-* reprovam'
    source: FR20, AC5.1.1
  - id: BR1.7
    statement: 'Os estados da moldura que as pranchetas não desenham mantêm os textos e a estrutura de hoje no visual de Estilo: o carregando da sessão (admin-loading), "Acesso restrito" (com o "⛔" escondido do leitor de tela), o aviso do kill switch acionado (kill-switch-banner, com o "🛑" escondido e os textos de pausa pendente e reconciliação), o botão "Menu" e o painel lateral abaixo de 1280 px.'
    category: constraint
    applies_to: AdminSessionGate, RestrictedAccess, KillSwitchBanner, AdminLayout
    trigger: qualquer estado sem prancheta
    logic: 'SE o estado não está numa prancheta ENTÃO o texto e os data-testid de hoje ficam e só o visual muda'
    violation: 'o layout.test.tsx, o AdminFrame.test.tsx e o u8-admin-feedback (kill-switch-banner) reprovam'
    source: FR2, AC5.1.1

  # BR2 — Entrada do administrador (AdminEntrar; FR21)
  - id: BR2.1
    statement: 'A entrada segue AdminEntrar: o cabeçalho com a marca e "Tema escuro" (AdminEntryHeader); o cartão central de 440 px com o selo "Administração", o h1 "Entrada do administrador" (o único, no cartão), a frase de abertura, o aviso com o ícone de escudo (lucide-react, aria-hidden, no lugar da borda de aviso) e os botões das carteiras em pílula primária de 52 px, um abaixo do outro.'
    category: constraint
    applies_to: AdminSignIn, AdminEntryHeader
    trigger: tela protegida sem sessão
    logic: 'SE não há sessão ENTÃO a entrada aparece no lugar da tela, sem moldura'
    violation: 'o auth.test.tsx, o AdminEntryHeader.test.tsx e a comparação reprovam'
    source: FR21, AC5.1.5
  - id: BR2.2
    statement: 'Pela Q2 (A), "Conectar Phantom" e "Conectar Solflare" ficam sempre na lista, nessa ordem, com admin-sign-in-connect-phantom e admin-sign-in-connect-solflare. O botão de uma carteira encontrada conecta como hoje (desafio, assinatura, sessão). O botão de uma carteira não encontrada não chama o servidor e mostra o aviso de hoje "Nenhuma carteira Phantom ou Solflare foi encontrada neste navegador." (admin-sign-in-no-wallet, role="status"), ligado ao botão por aria-describedby; sem nenhuma carteira, o aviso aparece abaixo dos botões, como hoje. O login, o desafio e as recusas (401, 403 "Acesso restrito", 429, cancelado, rede) não mudam.'
    category: constraint
    applies_to: AdminSignIn
    trigger: entrada aberta; clique num botão de carteira
    logic: 'SE a carteira do botão foi encontrada ENTÃO o fluxo de hoje; SENÃO o aviso sem chamada ao servidor'
    violation: 'o auth.test.tsx (casos novos), o u8-admin-feedback e os specs que entram por admin-sign-in-connect-phantom reprovam'
    source: FR21, AC5.1.5, Q2
  - id: BR2.3
    statement: 'Pela Q3 (B, decisão do fundador em 2026-12-15), os textos seguem a prancheta letra por letra: a abertura é "Conecte a carteira de administrador e assine uma mensagem para entrar." e o aviso com o escudo é "Nunca pedimos frase secreta nem chave privada."; saem "A assinatura serve só para entrar e não autoriza operações." e "Desconfie de qualquer tela que peça.". Só os textos do catálogo mudam (messages.signIn.intro e neverAskSecret); o login continua sem pedir frase secreta nem chave privada. Sem desvio.'
    category: 'constraint'
    applies_to: AdminSignIn, messages.signIn
    trigger: entrada aberta
    logic: 'SE a entrada abre ENTÃO os dois textos vêm do catálogo, com as palavras da prancheta'
    violation: 'o auth.test.tsx (lê o aviso pelo catálogo) e a comparação lado a lado reprovam'
    source: 'FR21, AC5.1.5, Q3'
  - id: BR2.4
    statement: 'Os estados da entrada que a prancheta não desenha (a espera da assinatura admin-sign-in-signing, as recusas admin-sign-in-error) mantêm os textos e os data-testid de hoje, no visual de Estilo; a entrada nunca pede frase secreta nem chave privada.'
    category: constraint
    applies_to: AdminSignIn
    trigger: assinatura em curso ou recusada
    logic: 'SE o login está em curso ou falhou ENTÃO o texto de hoje aparece abaixo dos botões'
    violation: 'o auth.test.tsx reprova'
    source: FR2, AC5.1.5

  # BR3 — Estado do sistema (AdminEstado; FR22, FR22.2)
  - id: BR3.1
    statement: 'A primeira linha da tela tem "Atualizado às <hora>" (system-status-updated) à esquerda e "Atualizar" (system-status-refresh, pílula de contorno) à direita, como a prancheta; o carregando, o erro e o "Atualizar" continuam com os textos e o comportamento de hoje.'
    category: constraint
    applies_to: SystemStatusPage
    trigger: abertura de /
    logic: 'SE o estado foi lido ENTÃO a hora aparece no fuso do navegador ao lado do botão'
    violation: 'o SystemStatusPage.test.tsx reprova'
    source: FR22, AC5.2.1
  - id: BR3.2
    statement: 'Logo abaixo ficam os quatro cartões da prancheta, nesta ordem, lado a lado quando cabem: Convidados ativos (status-guests), Kill switch (status-kill-switch, o estado no selo de destaque com LIGADO ou DESLIGADO), Ordens recusadas hoje (desde 00:00 UTC) (status-rejected) e Eventos de auditoria aguardando gravação (status-audit-outbox). Cada cartão é uma section com o rótulo num h2 de 14 px na cor discreta e o valor grande na JetBrains Mono.'
    category: constraint
    applies_to: SystemStatusPage
    trigger: estado lido
    logic: 'SE uma parte é conhecida ENTÃO o valor vem da API, contado sem cálculo novo'
    violation: 'o SystemStatusPage.test.tsx (casos ajustados) e a comparação reprovam'
    source: FR22, AC5.2.1
  - id: BR3.3
    statement: 'Depois dos cartões ficam os três grupos da prancheta, lado a lado quando cabem: Convites (status-invites), Bots por estado (status-bots) e Fontes de dados (status-sources), cada um uma section com aria-labelledby no próprio h2. Nos dois primeiros, cada linha tem o rótulo de hoje à esquerda (Pendentes, Usados, Expirados, Revogados; Rascunho, Validado, Ativo, Pausado, Encerramento pendente, Encerrado) e o número à direita, no lugar da lista "Pendentes: 3 · Usados: 12". Em Fontes de dados, cada fonte (status-source-<id>) tem o nome, abaixo "simulada · última coleta às <hora>" (ou só "última coleta às <hora>", ou "nenhuma coleta ainda") e, à direita, o selo do estado com o texto de hoje (status-source-<id>-badge).'
    category: constraint
    applies_to: SystemStatusPage, messages.status
    trigger: estado lido
    logic: 'SE o grupo é conhecido ENTÃO cada contagem é uma linha de rótulo e valor, na ordem de hoje'
    violation: 'o SystemStatusPage.test.tsx (casos ajustados) e a comparação reprovam'
    source: FR22, AC5.2.1
  - id: BR3.4
    statement: 'Uma parte UNKNOWN mostra "desconhecido" no lugar do valor, na cor discreta, e o motivo ("não respondeu a tempo" ou "indisponível") numa segunda linha menor, como a prancheta; o "?" e os parênteses de hoje saem. Nunca aparece zero no lugar, e carregando, erro e desconhecido continuam três estados distintos.'
    category: constraint
    applies_to: SystemStatusPage
    trigger: parte com status UNKNOWN
    logic: 'SE a parte não respondeu ENTÃO "desconhecido" e o motivo; SENÃO o valor'
    violation: 'o SystemStatusPage.test.tsx (casos do desconhecido ajustados) e os testes de dado ausente reprovam'
    source: FR22, FR5, AC5.2.1
  - id: BR3.5
    statement: 'Cada uma das sete partes continua num elemento HTML comum (section), nunca num componente do Radix, com o data-testid e o atributo data-state="known|unknown" de hoje; um teste Jest confere o atributo em cada parte, conhecida e desconhecida.'
    category: constraint
    applies_to: SystemStatusPage
    trigger: estado lido
    logic: 'SE a parte é conhecida ENTÃO data-state="known"; SENÃO data-state="unknown"'
    violation: 'o SystemStatusPage.test.tsx e o u8-admin-feedback (status-guests com data-state known) reprovam'
    source: FR22.2, AC5.2.1

  # BR4 — Convites (AdminConvites; FR22.3)
  - id: BR4.1
    statement: 'A tela é uma section com o nome "Lista de convites" (texto novo): "+ Emitir convite" (invites-issue) no alto, à direita; a tabela na região rolável com o nome "Tabela de convites" (texto novo; hoje o título "Convites"), com as colunas Estado, Final do código, Validade, Emitido em e Ações, o estado no selo com o texto de hoje (PENDENTE, USADO, EXPIRADO, REVOGADO), o final do código na JetBrains Mono e "Revogar" só no convite pendente. Pela Q4 (A), as datas ficam com data e hora no fuso do navegador, sem o "até" da prancheta.'
    category: constraint
    applies_to: InvitesPage, messages.invites
    trigger: abertura de /convites
    logic: 'SE há convites ENTÃO uma linha por convite, como hoje; SENÃO "Nenhum convite emitido ainda."'
    violation: 'o InvitesPage.test.tsx, o u8-admin-feedback (invite-status com REVOGADO) e o u4-admin-width reprovam'
    source: FR22.3, AC5.2.3, Q4
  - id: BR4.2
    statement: 'O diálogo "Emitir convite" segue a prancheta (Tenant no select nativo com "Escolha o tenant", Validade (horas) com 168 e a ajuda "De 1 hora a 30 dias (720 horas). Padrão: 7 dias.", Cancelar e Emitir à direita) e continua modal; a validação (tenant ativo, 1 a 720 horas), o código mostrado uma vez só com o link e "Copiar link", a revogação com confirmação e as recusas não mudam.'
    category: constraint
    applies_to: IssueInviteDialog, RevokeInviteDialog
    trigger: '"+ Emitir convite" ou "Revogar"'
    logic: 'SE o diálogo abre ENTÃO o foco vai ao primeiro campo e volta ao botão ao fechar, como hoje'
    violation: 'o InvitesPage.test.tsx e o u8-admin-feedback reprovam'
    source: FR22.3, AC5.2.3

  # BR5 — Feedback (AdminFeedback; FR22)
  - id: BR5.1
    statement: 'Os comentários viram cartões, como a prancheta e o FR22 pedem, no lugar da tabela de hoje: uma lista (feedback-list) com um article por comentário (feedback-item-<id>), mais novo primeiro; no alto do cartão, numa linha, "Tela <tela>", "Tenant: <nome>" e "em <data e hora>" (textos de hoje, nessa ordem), e abaixo o comentário (feedback-text) como texto puro, com as quebras de linha e sem interpretar marcação; "Carregar mais" (feedback-more) no fim, como hoje. O conteúdo vai até 960 px. Saem a região rolável da tabela (feedback-scroll, que só o FeedbackListPage.test.tsx lê) e as colunas Origem e Comentário do catálogo, porque não há tabela; a saída de feedback-scroll entra na lista do resumo da Unit.'
    category: constraint
    applies_to: FeedbackListPage, messages.feedback
    trigger: abertura de /feedback
    logic: 'SE há comentários ENTÃO um cartão por comentário; SENÃO "Nenhum comentário recebido."; o erro e o carregando como hoje'
    violation: 'o FeedbackListPage.test.tsx (casos ajustados), o u8-admin-feedback (feedback-text) e o u4-admin-width (feedback-list) reprovam'
    source: FR22, AC5.2.2

  # BR6 — Filtro padrão (AdminFiltro; FR22.3)
  - id: BR6.1
    statement: 'O formulário (default-filter-form) segue a prancheta: o cabeçalho com o h2 "Nova versão" e, à direita, "Versão vigente: N" (default-filter-current, que passa do cartão que sai a este texto); cada campo com o rótulo de hoje e o operador entre parênteses na cor discreta ("Liquidez mínima (US$) (pelo menos)", "Risco máximo (0 a 100) (no máximo)"), o campo com os valores da versão vigente (default-filter-input-<campo>), a ajuda de hoje ligada por aria-describedby (o piso ou o teto, com os valores do servidor no lugar de [MÍNIMO] e [TETO]) e o erro do campo; "Salvar nova versão" no fim. A validação, a confirmação de um filtro menos exigente com a contagem dos bots PAPER e REAL afetados e as mensagens não mudam.'
    category: constraint
    applies_to: DefaultFilterPage
    trigger: abertura de /filtro-padrao
    logic: 'SE o filtro foi lido ENTÃO o formulário mostra os valores vigentes; SE a nova versão afrouxa o filtro ENTÃO o diálogo de hoje pede a confirmação'
    violation: 'o DefaultFilterPage.test.tsx e o zz-admin-default-filter reprovam'
    source: FR22.3, AC5.2.3
  - id: BR6.2
    statement: 'O histórico é a section "Histórico" (h2) com a região "Histórico das versões do filtro padrão" (texto de hoje) e as colunas Versão, Data e hora, Autor e O que mudou; a versão vigente leva "vigente" num selo neutro ao lado do número, no lugar de "(vigente)"; a linha de cada versão mantém default-filter-history-row-<versão> e o texto "<campo>: antes → depois". A partir de 1280 px o formulário e o histórico ficam um abaixo do outro, como a prancheta.'
    category: constraint
    applies_to: DefaultFilterPage (History)
    trigger: filtro lido
    logic: 'SE há mais de uma versão ENTÃO todas aparecem, a mais nova primeiro'
    violation: 'o DefaultFilterPage.test.tsx e o zz-admin-default-filter (linha vigente com "vigente" e "→ valor") reprovam'
    source: FR22.3, AC5.2.3
  - id: BR6.3
    statement: 'Pela Q8 (C, decisão do fundador em 2026-12-15), a tela segue a prancheta: saem o cartão da versão vigente com as regras (CurrentVersion, default-filter-current-<campo>) e o aviso fixo do próximo ciclo acima do formulário (default-filter-next-cycle). A versão vigente fica dita pelo "Versão vigente: N" do cabeçalho (BR6.1), pelos campos preenchidos com os valores dela e pela linha com o selo "vigente" do histórico (BR6.2). O texto do próximo ciclo ("…inclusive os que operam com SOL…") continua dentro do diálogo de confirmação de um filtro menos exigente, como hoje. Sem desvio.'
    category: 'constraint'
    applies_to: DefaultFilterPage
    trigger: filtro lido
    logic: 'SE o filtro foi lido ENTÃO a versão vigente aparece no cabeçalho, nos campos e no histórico; SE a nova versão afrouxa o filtro ENTÃO o diálogo mostra a contagem dos bots e o aviso do próximo ciclo'
    violation: 'o DefaultFilterPage.test.tsx e o zz-admin-default-filter (ajustados) reprovam'
    source: 'FR22.3, AC5.2.3, Q8'
  - id: BR6.4
    statement: 'A mudança do filtro padrão continua auditada (DEFAULT_FILTER_VERSION_CREATED) e só o papel ADMIN consegue fazê-la: a Unit não muda a rota, o corpo, a chave de versão nem a confirmação; a tela só muda de visual e de texto.'
    category: policy
    applies_to: DefaultFilterPage, API admin
    trigger: '"Salvar nova versão"'
    logic: 'SE uma nova versão é salva ENTÃO a chamada é a de hoje, e a auditoria e o papel continuam do servidor'
    violation: 'os testes obrigatórios do filtro padrão (team.md) e o zz-admin-default-filter reprovam'
    source: FR22.3, AC5.2.4

  # BR7 — Metas do beta (AdminMetas; FR22.3)
  - id: BR7.1
    statement: 'A tela segue a prancheta: "Janela: de <início> a <fim>" (beta-goals-window) no alto; os três cartões das metas (beta-goals-indicators, um por meta) lado a lado quando cabem, cada um com o nome no h2 (hoje h3), a razão "N de M" grande, a linha "Parcela: X% · Meta: pelo menos Y%" (ou "Parcela: sem dados") e o selo do resultado com o texto de hoje (beta-goals-<meta>-status); "Ainda no prazo: N" continua quando a API o manda. Pela Q4 (A), as datas da janela ficam com data e hora, como hoje.'
    category: constraint
    applies_to: BetaGoalsPage
    trigger: abertura de /metas
    logic: 'SE a meta tem limite ENTÃO "Meta: pelo menos Y%" na mesma linha da parcela; SENÃO só a parcela e o selo "Sem limite definido"'
    violation: 'o BetaGoalsPage.test.tsx e o zz-admin-default-filter (beta-goals-indicators, status) reprovam'
    source: FR22.3, AC5.2.3, Q4
  - id: BR7.2
    statement: 'Abaixo dos cartões, a nota "Bots excluídos continuam contando nas metas; rascunhos apagados de verdade não contam." (beta-goals-note) como texto discreto, sem a borda de aviso; depois a section "Convidados" (h2) com a região "Metas por convidado" e as seis colunas de hoje. Os percentuais continuam calculados do texto decimal do servidor, nunca em ponto flutuante.'
    category: constraint
    applies_to: BetaGoalsPage
    trigger: metas lidas
    logic: 'SE não há convidados na janela ENTÃO "Nenhum convidado na janela."'
    violation: 'o BetaGoalsPage.test.tsx reprova'
    source: FR22.3, AC5.2.3

  # BR8 — Kill switch (o geral; AdminKillSwitch; FR22.3)
  - id: BR8.1
    statement: 'O estado fica numa section com o nome "Estado do kill switch" (texto novo): o selo de destaque com o texto inteiro "Estado: DESLIGADO" ou "Estado: ACIONADO" (kill-switch-state-badge dentro de kill-switch-state; hoje "Estado:" fica fora do selo), a linha "Última mudança por <quem> em <quando>" (ou "Nunca foi acionado."), "Motivo: <motivo>" e o botão "Acionar kill switch" ou "Desligar kill switch" com os data-testid de hoje. A pausa pendente e a reconciliação continuam como avisos, quando valem.'
    category: constraint
    applies_to: KillSwitchPage
    trigger: abertura de /kill-switch
    logic: 'SE o kill switch está ACIONADO ENTÃO o selo de erro; SENÃO o de sucesso; o texto diz o estado'
    violation: 'o KillSwitchPage.test.tsx (casos do selo ajustados) e o u8-admin-feedback reprovam'
    source: FR22.3, AC5.2.3
  - id: BR8.2
    statement: 'O diálogo de acionar e de desligar segue a prancheta: o título, "<N> bots ativos serão pausados." (ou o texto do desligamento), o campo "Motivo" com a ajuda "De 1 a 500 caracteres. Fica no histórico e na trilha de auditoria." e o contador "· N / 500" na mesma linha da ajuda, "Cancelar" e "Confirmar acionamento" ou "Confirmar desligamento". A validação do motivo, a chave reaproveitada numa nova tentativa, o foco e o comportamento do kill switch não mudam.'
    category: constraint
    applies_to: KillSwitchDialog
    trigger: acionar ou desligar
    logic: 'SE o motivo tem de 1 a 500 caracteres ENTÃO "Confirmar" envia como hoje; SENÃO a recusa do campo, sem chamada'
    violation: 'o KillSwitchPage.test.tsx e o u8-admin-feedback reprovam'
    source: FR22.3, AC5.2.3

  # BR9 — Pedidos LGPD (AdminPedidos, AdminPedidoNovo, AdminPedido; FR22, FR22.3)
  - id: BR9.1
    statement: 'A lista segue a prancheta: na primeira linha, "Situação" (o select nativo de hoje, data-requests-filter) à esquerda e "Registrar pedido recebido por e-mail" (data-requests-register) à direita, nessa ordem do HTML, com o primeiro foco em "Situação"; a tabela numa section com o nome "Lista de pedidos" e na região "Tabela de pedidos" (textos novos), com as colunas Tipo, Origem, Conta, Recebido em, Prazo, Situação, Alerta de prazo e, pela Q5 (A), "Ações" visível no lugar do "Abrir" só para leitores de tela; o link de cada linha continua "Abrir" (data-requests-row-open). As datas ficam com data e hora (Q4).'
    category: constraint
    applies_to: AdminDataRequestList, messages.dataRequests
    trigger: abertura de /pedidos
    logic: 'SE há pedidos ENTÃO uma linha por pedido, com a situação no selo e o alerta de prazo de hoje'
    violation: 'o AdminDataRequests.test.tsx (casos ajustados), o u4-admin-width e os specs data-requests e anonymization reprovam'
    source: FR22, AC5.2.2, Q5, Q4
  - id: BR9.2
    statement: 'O registro por e-mail segue AdminPedidoNovo: "← Voltar para os pedidos" no alto (a seta é ícone do lucide-react com aria-hidden; o texto do link é o de hoje); o formulário com Tipo de pedido (select nativo), Texto do pedido com o contador "N de 1.000 caracteres", E-mail do titular e Recebido em lado a lado quando cabem, "Identificador da conta (opcional)" e "Registrar". Pela Q9 (B), sai a ajuda do identificador ("Preencha só quando a pessoa disser qual é a conta. Sem conta, o pedido fica sem tenant.") e o aria-describedby dela; o campo continua opcional, com a recusa de conta inexistente de hoje. A validação e as recusas não mudam.'
    category: constraint
    applies_to: RegisterEmailRequestForm
    trigger: abertura de /pedidos/novo
    logic: 'SE um campo é inválido ENTÃO o erro de hoje aparece ligado a ele, sem envio'
    violation: 'o AdminDataRequests.test.tsx e o u4-admin-width (register-form) reprovam'
    source: 'FR22.3, AC5.2.3, Q9'
  - id: BR9.3
    statement: 'O detalhe do pedido segue AdminPedido: "← Voltar para os pedidos" (data-request-back); a section "Dados do pedido" com, no alto, os selos da situação (data-request-status), do alerta de prazo e de "Identidade confirmada por assinatura" (data-request-verified, com o ícone de visto aria-hidden), quando valem; a lista com Conta ligada (data-request-account), Recebido em e Prazo; "Texto do pedido" (h2) com o texto puro (data-request-details); "Resposta" com a ajuda de hoje; "Concluir" (data-request-done) e "Recusar" (data-request-refuse). O h1 "Pedido de <tipo>" com o foco ao carregar continua da moldura (U1).'
    category: constraint
    applies_to: AdminDataRequestDetail
    trigger: abertura de /pedidos/[id]
    logic: 'SE o pedido carregou ENTÃO os selos, os dados, o texto e as ações aparecem na ordem da prancheta'
    violation: 'o AdminDataRequests.test.tsx e os specs data-requests e anonymization reprovam'
    source: FR22, AC5.2.2
  - id: BR9.4
    statement: 'Pela Q9 (B, decisão do fundador em 2026-12-15), os controles de LGPD que a prancheta não desenha ficam, com os data-testid, os textos e o comportamento de hoje, no visual de Estilo, depois dos elementos da prancheta: Origem e Contato na lista de dados; "Respostas modelo" com os três botões; "Motivo da recusa" com a ajuda; "Liberar o resumo de Acesso na conclusão" com a prévia; "Iniciar atendimento" (data-request-start); "Anonimizar conta" (anonymize-open); "Verificação de identidade"; "Resposta ao contato"; a resposta e o motivo finais. É o desvio nº 41, ampliado pelo complemento da Q9 (a frase curta de irreversibilidade no diálogo da anonimização, BR9.5). Saem só os textos que a prancheta não tem: o resto da abertura e "O que sai" do diálogo da anonimização (BR9.5) e a ajuda do identificador da conta (BR9.2). Os specs data-requests e anonymization não perdem caso.'
    category: 'constraint'
    applies_to: AdminDataRequestDetail, RegisterEmailRequestForm, VerificationPanel, ReplyToContact, AnonymizeAccountButton
    trigger: detalhe ou registro aberto
    logic: 'SE o pedido está num estado que hoje mostra um controle ENTÃO o controle aparece, depois dos elementos da prancheta'
    violation: 'o AdminDataRequests.test.tsx, o AnonymizeAccount.test.tsx e os specs data-requests e anonymization reprovam'
    source: 'FR22, AC5.2.2, AC1.6.2, Q9, desvio nº 41'
  - id: BR9.5
    statement: 'O diálogo "Anonimizar a conta deste pedido" segue a prancheta (Q9, B): o h2, a frase curta "A anonimização não pode ser desfeita." (anonymize-dialog-irreversible; complemento da Q9 do fundador em 2026-12-15, que amplia o desvio nº 41), o h3 "O que fica, sem ligação com a carteira" com a lista (anonymize-dialog-kept), "Digite ANONIMIZAR para confirmar", "Cancelar" e "Anonimizar" desabilitado até o texto exato; saem o resto da abertura ("A anonimização atende o pedido de Exclusão… A pessoa não entra mais com esta conta.") e "O que sai" com a lista (anonymize-dialog-removed). Continua modal, com o nome acessível de hoje. A anonimização, a confirmação exata, a recusa de conta de administrador e as mensagens de resultado não mudam.'
    category: constraint
    applies_to: AnonymizeAccountDialog
    trigger: '"Anonimizar conta"'
    logic: 'SE o texto digitado é exatamente ANONIMIZAR ENTÃO "Anonimizar" habilita; SENÃO fica desabilitado com o motivo em texto'
    violation: 'o AnonymizeAccount.test.tsx e o anonymization reprovam'
    source: 'FR22, AC5.2.2, Q9'
  - id: BR9.6
    statement: 'Nenhum caminho dos pedidos de titular muda: as transições de situação, a verificação de identidade por assinatura, o resumo de Acesso, a anonimização (que mantém o histórico PAPER, o ledger, os aceites e a auditoria sem ligação com a carteira), os prazos e os alertas continuam os de hoje; o admin continua mostrando só o necessário para o atendimento.'
    category: policy
    applies_to: features/data-requests
    trigger: qualquer mudança desta Unit
    logic: 'SE uma mudança toca uma tela de pedidos ENTÃO ela é só de visual ou de texto decidido, nunca de condição'
    violation: 'os testes obrigatórios de dados pessoais (team.md) e os specs data-requests e anonymization reprovam'
    source: FR22, AC5.2.2

  # BR10 — Telas do REAL do admin (AdminReal*; FR22, FR22.1, FR22.3)
  - id: BR10.1
    statement: 'Usuários (/real) segue AdminRealUsuarios: section "Usuários do REAL" e região "Tabela de usuários do REAL" (textos novos), colunas Usuário, Modo, Teto, Saldo REAL, Liberação, Divergência e Detalhe; o teto e o saldo só por solText do features/real/money.ts do admin, na JetBrains Mono; a liberação no selo com "Vigente" no lugar de "Ativa" (FR22.1; o mesmo texto no detalhe); "Detalhe" leva ao detalhe (admin-real-user-detail-<id>). Pela Q11 (A, decisão do fundador em 2026-12-15), a coluna Divergência mostra "Aberta" em texto na cor de erro quando a pessoa tem pelo menos uma divergência aberta e "—" sem nenhuma; o número de cada uma fica na aba Divergências. Sem desvio.'
    category: constraint
    applies_to: RealUsersScreen, adminRealMessages
    trigger: abertura de /real
    logic: 'SE a liberação está ACTIVE ENTÃO o selo diz "Vigente"; um valor ausente é "sem dado", nunca zero'
    violation: 'o real-admin.test.tsx (caso de "Ativa" ajustado), o real-ui (caso 5, "Ativa" vira "Vigente") e o u4-admin-width reprovam'
    source: FR22.1, FR22.3, AC5.3.2, AC5.3.3, Q11
  - id: BR10.2
    statement: 'O detalhe do usuário segue AdminRealUsuario: a section "Dados do usuário" com a lista (admin-real-detail-data) Carteira principal, Carteira do bot, Modo, Teto, Saldo total, Liberação e Pausas (valores pelo money.ts do admin e endereços abreviados, como hoje) e, logo abaixo, "Ações" (h2) com Liberar (admin-real-release), Baixar teto (admin-real-cap) e Desligar REAL (admin-real-revoke), nessa ordem (hoje Desligar REAL vem antes de Baixar teto); depois a section "Ordens recentes" (h2) com a região e a tabela de hoje (admin-real-detail-orders). Os diálogos de liberar (rede, quarentena de 24 horas), baixar o teto (só baixa) e desligar, as chaves de idempotência e as recusas não mudam.'
    category: constraint
    applies_to: RealUserDetailScreen
    trigger: abertura de /real/usuarios/[id]
    logic: 'SE a pessoa foi lida ENTÃO os dados e as ações vêm antes das ordens'
    violation: 'o real-admin.test.tsx e o real-ui (caso 5) reprovam'
    source: FR22.3, AC5.3.2
  - id: BR10.3
    statement: 'Pela Q12 (A, decisão do fundador em 2026-12-15), na linha Liberação do detalhe a data de efeito continua depois do selo ("Vigente · <data e hora>" no fuso do navegador) quando a liberação a tem, como hoje: é onde o administrador vê o fim da quarentena de 24 horas. É o desvio nº 42.'
    category: 'constraint'
    applies_to: RealUserDetailScreen
    trigger: pessoa com liberação
    logic: 'SE a liberação tem data de efeito ENTÃO ela aparece depois do selo; SENÃO só o selo'
    violation: 'o real-admin.test.tsx e a comparação lado a lado reprovam'
    source: 'FR22.1, AC5.3.2, AC5.3.3, AC1.6.2, Q12, desvio nº 42'
  - id: BR10.4
    statement: 'Pela Q7 (A), na tabela "Ordens recentes" o lado e o estado vêm do catálogo do REAL do admin, com os textos do catálogo do REAL do web (Compra, Venda; Proposta, Cotada, Assinada, Enviada, Confirmada, Falhou, Em conferência, Cancelada), em texto, nunca em selo; um código desconhecido aparece como a API o manda.'
    category: constraint
    applies_to: RealUserDetailScreen, adminRealMessages
    trigger: pessoa com ordens recentes
    logic: 'SE o código está no catálogo ENTÃO o texto em português; SENÃO o código'
    violation: 'o real-admin.test.tsx (caso das ordens ajustado para "Confirmada") reprova'
    source: FR22.3, AC5.3.2, Q7
  - id: BR10.5
    statement: 'Tokens bloqueados segue AdminRealTokens: as abas do REAL e "+ Bloquear token" (admin-real-token-block) na mesma linha, o botão à direita; section "Tokens bloqueados" e região "Tabela de tokens bloqueados" (texto novo), colunas Token, Motivo, Bloqueado em e Ações com "Desbloquear"; abaixo da tabela, a frase do efeito "Nenhuma carteira do bot compra um token bloqueado a partir do registro." (texto novo da prancheta, FR22). O bloqueio e o desbloqueio, com o motivo, a validação do mint e a confirmação, não mudam.'
    category: constraint
    applies_to: RealTokensScreen, adminRealMessages
    trigger: abertura de /real/tokens
    logic: 'SE a lista está vazia ENTÃO "Nenhum token bloqueado." e a frase do efeito continua'
    violation: 'o real-admin.test.tsx e o u4-admin-width reprovam'
    source: FR22, AC5.3.1
  - id: BR10.6
    statement: 'Kill switch REAL segue AdminRealKillSwitch: a frase "Este é o kill switch das carteiras do bot (REAL). O do PAPER fica em “Kill switch”." (com as aspas curvas da prancheta); o cartão do estado (section "Estado do kill switch REAL") com a linha de estado (admin-real-kill-switch-state: o selo Ligado ou Desligado e a frase, "As carteiras do bot podem operar." desligado, texto novo, ou "Novas ordens REAL bloqueadas para todos; saques liberados" ligado, texto de hoje), o "Ligado desde" e o botão (admin-real-kill-switch-toggle); o cartão "O que muda" (h2, section "Efeito") com "Ligado: novas ordens REAL bloqueadas para todos; saques liberados." e "Desligado: as carteiras do bot voltam a poder operar; nenhum bot é religado sozinho." e, pela Q10 (A, decisão do fundador em 2026-12-15), o campo "Motivo (obrigatório, de 1 a 500 caracteres)" (admin-real-kill-switch-reason) com o contador de hoje. O motivo é um estado da tela. O botão roda o reasonProblem de hoje (1 a 500 caracteres depois do trim) sobre o motivo da tela: com problema, mostra o erro ligado ao campo e não abre nada; sem problema, abre a confirmação de hoje (admin-real-kill-switch-dialog) e passa o motivo por propriedade (reasonText). Com reasonText, o AdminActionDialog não desenha o campo, não usa o estado interno do motivo, mostra o motivo como texto (admin-real-kill-switch-dialog-reason-text), roda de novo o reasonProblem sobre reasonText antes de chamar onSubmit e envia exatamente reasonText.trim(); se o motivo for inválido ali, o botão Confirmar fica desabilitado com o erro em texto e nada é enviado. "Confirmar" envia pela mesma rota, com o mesmo corpo ({ reason, activate }) e a mesma Idempotency-Key numa nova tentativa dentro do mesmo diálogo, e a mesma auditoria. Ciclo de vida do campo: depois de uma troca com sucesso (o estado muda), o campo é limpo; depois de Cancelar, Esc ou erro do servidor, o campo mantém o texto. Os outros usos do AdminActionDialog (liberar, desligar REAL, baixar teto, bloquear e desbloquear token, compensar, restaurar) continuam com o campo do motivo dentro do diálogo, sem mudança. As ordens canceladas e os saques liberados com o kill switch ligado não mudam. Sem desvio.'
    category: 'constraint'
    applies_to: RealKillSwitchScreen, AdminActionDialog, adminRealMessages
    trigger: abertura de /real/kill-switch; ligar ou desligar
    logic: 'SE o motivo da tela é inválido ENTÃO o botão mostra o erro e não abre a confirmação; SE é válido ENTÃO a confirmação recebe o motivo por reasonText, valida de novo e envia exatamente reasonText.trim(); SE a troca dá certo ENTÃO o campo é limpo; SE é cancelada ou falha ENTÃO o campo mantém o texto'
    violation: 'o real-admin.test.tsx (casos do motivo na tela, do envio exato, da chave repetida e do ciclo de vida do campo), o real-ui (caso 5) e os testes de saque sempre disponível reprovam'
    source: 'FR22, AC5.3.1, Q10'
  - id: BR10.7
    statement: 'Divergências segue AdminRealDivergencias: section "Divergências" e região "Tabela de divergências" (texto novo), colunas na ordem Carteira do bot, Aberta em, Medida (rede menos registro), Estado e Ações (hoje Situação vem primeiro e o cabeçalho é "Situação"); o estado no selo com Aberta, Compensada ou Resolvida; "Compensar" só na divergência aberta (desvio nº 16), que abre o lançamento compensatório de hoje com os valores da medida, sem a pessoa digitar valor.'
    category: constraint
    applies_to: RealDivergencesScreen, adminRealMessages
    trigger: abertura de /real/divergencias
    logic: 'SE a divergência está OPEN ENTÃO "Compensar"; a compensação é sempre um lançamento compensatório, nunca edição'
    violation: 'o real-admin.test.tsx (cabeçalho e ordem ajustados), o real-ui (caso 5) e os testes de ledger sem edição reprovam'
    source: FR22, AC5.3.1
  - id: BR10.8
    statement: 'Restauração segue AdminRealRestauracao: section "Restauração" com a explicação de hoje, a frase do efeito "As pausas da restauração saem e o REAL volta a operar." na tela (hoje só no diálogo) e "Confirmar restauração" (admin-real-restore-confirm) habilitado, que abre a confirmação de hoje com o motivo. O aviso "Ainda há carteiras sem conferência limpa…" aparece só quando a confirmação é recusada (RESTORE_NOT_CLEAN), em role="status", como texto de hoje; o botão desabilitado e o aviso fixo da prancheta são dado de exemplo.'
    category: constraint
    applies_to: RealRestoreScreen, adminRealMessages
    trigger: abertura de /real/restauracao
    logic: 'SE a confirmação é recusada por carteira sem conferência limpa ENTÃO o aviso; SE não há restauração pendente ENTÃO "Não há restauração pendente." no diálogo, como hoje'
    violation: 'o real-admin.test.tsx, o real-ui (caso 5) e o u4-admin-width reprovam'
    source: FR22.3, AC5.3.2
  - id: BR10.9
    statement: 'Os valores do REAL do admin continuam formatados e lidos só por features/real/money.ts do admin (solText, parseSol, toBaseUnits), em lamports e sem ponto flutuante; PAPER e REAL nunca são somados; a liberação continua com a quarentena de 24 horas e o limite de 20 convidados; o administrador só baixa o teto; o saque da pessoa continua disponível em qualquer estado; nenhuma tela do REAL vai ao armazenamento do navegador.'
    category: policy
    applies_to: features/real/** do admin
    trigger: cada commit da Unit
    logic: 'SE uma tela do REAL mostra um valor ENTÃO ele passa pelo money.ts do admin'
    violation: 'o real-lint.test.ts, o money.test.ts e o real-admin.test.tsx (armazenamento, idempotência, limites) reprovam'
    source: FR22, AC5.3.1, AC5.3.2

  # BR11 — Termos públicos do admin (AdminTermos com o cabeçalho e o rodapé de WebTermos; FR23)
  - id: BR11.1
    statement: 'Termos de uso (/termos) e Política de privacidade (/privacidade) continuam públicos, sem sessão e fora da moldura (desvio nº 15): o cabeçalho com a marca "MemeTrade Admin" (legal-brand-link), "Tema escuro" e "Entrar" (legal-sign-in-link); o conteúdo até 960 px; o rodapé legal (site-footer).'
    category: constraint
    applies_to: LegalPage, AdminEntryHeader, SiteFooter
    trigger: abertura de /termos ou /privacidade
    logic: 'SE a página legal abre ENTÃO nunca pede sessão e não mostra menu nem topo com sessão'
    violation: 'o LegalPage.test.tsx e a comparação reprovam'
    source: FR23, AC5.4.1
  - id: BR11.2
    statement: 'Acima do documento ficam as abas "Termos de uso" e "Política de privacidade" (textos de hoje do catálogo legal). Pela Q6 (A), elas são uma navegação com o nome "Documentos" (texto novo) com dois links, o da página atual com aria-current="page", no visual de abas da prancheta; nas páginas de versão antiga (?versao=), o link leva à versão vigente do outro documento.'
    category: constraint
    applies_to: LegalPage, legalMessages
    trigger: página legal aberta
    logic: 'SE a página é /termos ENTÃO a aba "Termos de uso" é a atual; SE é /privacidade ENTÃO a "Política de privacidade"'
    violation: 'o LegalPage.test.tsx (casos novos) reprova'
    source: FR23, AC5.4.1, Q6
  - id: BR11.3
    statement: 'O documento continua o de hoje: o h1 com o nome do documento (legal-title, o único h1), a linha "Versão N · vigente desde <data>" (legal-version) e todo o conteúdo que a API manda (resumo, seções, índice "Nesta página", aviso do ambiente PAPER, aviso de risco, retenção, local e encarregado, pedidos de titulares, histórico e os avisos de versão antiga e não publicada). O texto legal não muda: os blocos da prancheta entre colchetes são marcadores do conteúdo, "o mesmo que os convidados leem".'
    category: constraint
    applies_to: LegalDocument, LegalPage
    trigger: página legal carregada
    logic: 'SE o documento carregou ENTÃO o texto da API aparece inteiro; o erro e o não encontrado como hoje'
    violation: 'o LegalDocument.test.tsx e o LegalPage.test.tsx reprovam'
    source: FR23, AC5.4.1

  # BR12 — Régua comum e provas da parte (US1.6)
  - id: BR12.1
    statement: 'Os textos e rótulos que specs e testes Jest leem mudam junto com o catálogo; cada ajuste confere o mesmo comportamento, nunca apaga caso, não baixa a cobertura e é listado no resumo da Unit (tabela "Casos afetados"); data-testid, data-status, data-state, data-deleted, os id procurados, os papéis e a estrutura (um h1 por tela, tabelas com tbody, tr e td, diálogos com nome, columnheader, listitem) ficam, exceto a tabela do Feedback, que vira cartões pelo FR22.'
    category: policy
    applies_to: specs do verify.sh, zz-admin-default-filter e testes Jest do apps/admin
    trigger: cada mudança de texto ou de layout
    logic: 'SE um teste lê um texto que muda ENTÃO o teste muda no mesmo commit; SE lê um elemento que sai ENTÃO o caso passa a conferir a ausência ou o lugar novo, sem sair'
    violation: 'a contagem de casos ou a revisão do fundador reprova'
    source: NFR1, AC1.6.4, AC5.1.1, AC5.2.2
  - id: BR12.2
    statement: 'No fim da parte, os casos do verify.sh, contados com playwright test --list sobre as pastas dele, são pelo menos 111, sem nenhum caso da base apagado; o Jest do apps/admin fica com pelo menos 80% de linhas, com os componentes de src/components/ui contando; o Jest do apps/web também, porque o PageHeading muda nos dois apps.'
    category: policy
    applies_to: o resumo da Unit
    trigger: fim da parte
    logic: 'SE a contagem fica abaixo de 111 ou um caso some ENTÃO a parte não fecha'
    violation: 'a parte não fecha'
    source: NFR1.1, NFR2, AC1.6.4, AC1.6.5
  - id: BR12.3
    statement: 'Nenhuma tela usa style nem gera o atributo style, nenhum <style> entra sem o nonce, a CSP do admin não muda, nenhum pacote de produção entra, todo texto de interface (inclusive aria-label e os nomes das regiões e das seções novas) vem dos três catálogos do admin, que a varredura de termos proibidos lê, e real-lint.test.ts, lint-rules e os testes de guarda ficam verdes e sem mudança.'
    category: constraint
    applies_to: apps/admin/src
    trigger: cada commit
    logic: 'SE um texto novo entra ENTÃO ele vai ao catálogo do admin; SE uma cor depende do estado ENTÃO vira classe do tema'
    violation: 'o ESLint, o prohibited-terms.test.ts, o real-lint.test.ts, o styles.test.ts e o h1-guard.test.ts reprovam'
    source: NFR12, NFR13, NFR14, NFR15, AC1.6.10, AC1.6.11, AC1.6.12, AC1.6.13
  - id: BR12.4
    statement: 'Os desvios conferidos na parte B5 são os nº 15, 16, 17 e 18 (FR1.6) e os dois aceitos pelo fundador em 2026-12-15: nº 41 (Q9, B: os controles de LGPD que a prancheta não desenha) e nº 42 (Q12, A: a data de efeito da liberação no detalhe do usuário REAL); o próximo livre é o nº 43. As Q3 (B), Q8 (C), Q10 (A) e Q11 (A) seguem a prancheta ou o FR22, e as Q1, Q2 e Q4 a Q7 seguem a prancheta ou um requisito aprovado, sem desvio. Uma diferença nova encontrada depois volta ao fundador antes do código.'
    category: policy
    applies_to: o plano da geração de código, a lista fechada de desvios e o resumo da Unit
    trigger: cada diferença encontrada
    logic: 'SE uma diferença não está na lista ENTÃO ela vira pergunta; SE a resposta aceita a diferença ENTÃO ela ganha o próximo número livre'
    violation: 'a comparação lado a lado do fim do intent encontra diferença sem decisão'
    source: 'FR1.4, FR1.5, FR1.6, AC1.6.1, AC1.6.2, Q9, Q12'
  - id: BR12.5
    statement: 'Os estados que o canvas não desenha (carregando, vazio, erro, não encontrado, avisos, os diálogos sem prancheta, "Carregar mais", o menu em painel) mantêm os textos e a estrutura de hoje, com os cartões, as tabelas e os avisos de Estilo, nos dois temas; nenhum estado novo é inventado.'
    category: constraint
    applies_to: todas as telas do apps/admin
    trigger: qualquer estado sem prancheta
    logic: 'SE o estado não está numa prancheta ENTÃO o texto de hoje fica e só o visual muda'
    violation: 'um spec ou teste Jest de estado reprova'
    source: FR2, AC1.6.3
  - id: BR12.6
    statement: 'Toda ação funciona só pelo teclado, com foco visível (anel grafite), rótulos visíveis, cor sempre com texto e grupos de campos em fieldset com legend; a ordem do HTML segue a ordem da prancheta, e o primeiro foco de cada tela é o do wireframes.md; em 360 px nenhuma página rola para o lado, as tabelas rolam dentro do TableScroll e os textos longos quebram; o contraste das duas paletas continua passando, inclusive a cor grafite do admin e os selos novos.'
    category: constraint
    applies_to: todas as telas do apps/admin
    trigger: cada tela, nos dois temas
    logic: 'SE um texto é mais largo que o cartão ENTÃO ele quebra dentro do cartão'
    violation: 'o u4-admin-width, o teste de contraste e o TableScroll.test.tsx reprovam'
    source: NFR9, NFR10, NFR11, AC1.6.7, AC1.6.8, AC1.6.9
  - id: BR12.7
    statement: 'O ponto de controle da parte é o run verde do ci do commit e a aprovação do fundador; o run do captures nos dois temas (álbum u4-admin, A00 a A17, já nos dois temas desde a U1) e a comparação lado a lado das 20 pranchetas Admin* acontecem uma vez só, no fim do intent, depois desta Unit (project.md, 2026-12-14). A suíte e2e-captures não muda, porque espera cada tela por data-testid que ficam.'
    category: policy
    applies_to: o resumo da Unit
    trigger: fim da parte
    logic: 'SE a parte fecha ENTÃO o resumo lista os ajustes de teste, a contagem de casos e os desvios aceitos'
    violation: 'o ponto de controle não é aprovado'
    source: AC1.6.1, AC1.6.6, NFR4
  - id: BR12.8
    statement: 'A Unit não muda a API, o banco, o contrato openapi-admin.yaml, os tipos gerados, as chamadas, as Idempotency-Key nem o comportamento do admin (kill switch, liberação do REAL com quarentena de 24 horas, convites, feedback, pedidos de titular e LGPD, filtro padrão auditado e só do ADMIN, metas, divergências, restauração, usuários); é mudança só de visual e texto e não aciona o portão de carga (team.md, Testing Posture, "Desempenho"). Fora do apps/admin, as mudanças autorizadas são só: o PageHeading do apps/web e o seu apps/web/src/components/ui/page-heading.test.tsx (BR1.4, BR12.10); o caso 5 de apps/web/e2e/real-ui/real-ui.spec.ts ("Vigente" e, pela Q10, o motivo na tela); e apps/web/e2e/zz-admin-default-filter/admin-default-filter.spec.ts (Q8, C). Nenhum workflow nem linha do verify.sh muda.'
    category: policy
    applies_to: a Unit inteira
    trigger: cada commit da Unit
    logic: 'SE o código gerado tocar um arquivo fora do apps/admin além desses ENTÃO a mudança volta ao fundador antes do push'
    violation: 'a revisão do ponto de controle reprova'
    source: FR20, FR22, AC5.2.4, AC5.3.1
  - id: BR12.9
    statement: 'Os controles que os testes dirigem continuam nativos (o select do tenant, da situação, da rede, do tipo de pedido; as caixas de seleção; os campos de texto), com o visual do Tailwind; o elemento com data-state="known|unknown" do Estado do sistema nunca vira componente do Radix; o select da rede do REAL (admin-real-network, que o real-ui dirige com selectOption) continua nativo.'
    category: constraint
    applies_to: todas as telas do apps/admin
    trigger: cada commit
    logic: 'SE um teste dirige um controle ENTÃO ele continua nativo'
    violation: 'os specs que usam selectOption e o SystemStatusPage.test.tsx reprovam'
    source: FR22.2, NFR1, AC5.2.1
  - id: BR12.10
    statement: 'Os componentes de src/components/ui continuam com o mesmo código nos dois apps (paridade) e o theme.css do admin continua diferente do web só na cor de marca grafite; uma peça nova do kit, como a propriedade describedBy do PageHeading, entra nos dois apps no mesmo commit, com testes nos dois.'
    category: constraint
    applies_to: src/components/ui dos dois apps, theme.css
    trigger: cada commit
    logic: 'SE um componente do kit muda ENTÃO a cópia do outro app muda igual'
    violation: 'o parity.test.ts e o theme.test.ts reprovam'
    source: NFR1.3, AC1.6.7
```

## Casos afetados (BR12.1)

Cada caso abaixo continua existindo e entra na lista do resumo da Unit. A tabela vale com as respostas do fundador de 2026-12-15 (Q3 B, Q8 C, Q9 B, Q10 A, Q11 A, Q12 A) e as recomendadas das demais.

### Specs de ponta a ponta

| Spec | O que muda ou por que não muda | Regra |
|---|---|---|
| `apps/web/e2e/real-ui/real-ui.spec.ts` (caso 5, no `verify.sh`) | **muda**: `admin-real-user-<id>` passa de `toContainText('Ativa')` para `'Vigente'` (FR22.1); pela Q10 (A), nas duas trocas do kill switch REAL o motivo passa a ser preenchido na tela (`admin-real-kill-switch-reason`) antes de `admin-real-kill-switch-toggle`, e a confirmação (`admin-real-kill-switch-dialog-submit`) fica igual; a conferência do ligado ("Novas ordens REAL bloqueadas para todos; saques liberados") e a do desligado ("Desligado") continuam em `admin-real-kill-switch-state`; o caso continua, sem perder conferência | BR10.1, BR10.6 |
| `apps/web/e2e/u8-admin-feedback/smoke.spec.ts` | sem mudança: lê `data-testid`, "REVOGADO" e "Kill switch ACIONADO", que ficam; entra por `admin-sign-in-connect-phantom`, que fica | BR2.2, BR3.5, BR4.1, BR5.1, BR8.1 |
| `apps/web/e2e/u4-admin-width/admin-width.spec.ts` | sem mudança: espera cada tela por `data-testid` que ficam (`feedback-list` passa à lista de cartões) | BR5.1, BR12.6 |
| `apps/web/e2e/data-requests/smoke.spec.ts`, `apps/web/e2e/anonymization/smoke.spec.ts` | sem mudança com a Q9 (B): `data-request-start`, `anonymize-open`, o diálogo (`getByRole('dialog')`), `anonymize-dialog-submit` e os demais `data-testid` ficam; nenhum dos dois lê a abertura, "O que sai" nem a ajuda do identificador; nenhum caso sai | BR9.2 a BR9.5 |
| `apps/web/e2e/zz-admin-default-filter/admin-default-filter.spec.ts` (fora do `verify.sh`) | **muda** pela Q8 (C), sem apagar caso nem passo: no passo 2, `default-filter-current` continua visível (agora o "Versão vigente: N" do cabeçalho do formulário) e a conferência de `default-filter-next-cycle` visível passa a conferir que o aviso fixo não existe na tela (`toHaveCount(0)`); no passo 5, antes de confirmar o afrouxamento, o diálogo (`default-filter-dialog`) passa a conferir o texto do próximo ciclo, e a conferência final de `default-filter-current-LIQUIDITY` com "50000" passa à primeira linha do histórico (`default-filter-history-row-*`), que tem "vigente" e "→ 50000", e ao campo `default-filter-input-LIQUIDITY` com o valor 50000 | BR6.1 a BR6.3 |
| `apps/web/e2e-captures/captures.spec.ts` (fora do `verify.sh`) | sem mudança: A00 a A17 esperam `data-testid` que ficam | BR12.7 |

A contagem de casos do `verify.sh` não muda: nenhum caso entra nem sai.

### Testes Jest do `apps/admin`

| Arquivo e caso de hoje | O que muda na tela | Conferência equivalente depois da U5 | Regra |
|---|---|---|---|
| `features/layout/AdminFrame.test.tsx` — "shows the name of the app, \"Administração\"…" e "draws the single h1 in the top bar, with \"Administração\" below it…" | "Administração" sai do topo (Q1) | o topo não tem "Administração" e o menu tem; o h1 continua o único, no topo; caso novo: o h1 tem `aria-describedby` com o id de `admin-no-personal-data` | BR1.1, BR1.4 |
| `features/real/real-admin.test.tsx` — "the REAL label is the real badge of the kit, with the hidden \"◆\"" e o `admin-real-badge` com "◆ REAL" no caso da lista | o selo perde o "◆" | o selo tem o texto exato "REAL" e nenhum filho `aria-hidden`; o título do caso troca "with the hidden ◆" por "with its text" | BR1.2 |
| `features/real/real-admin.test.tsx` — caso da lista com "Ativa" | "Vigente" (FR22.1) | a liberação ACTIVE mostra "Vigente" | BR10.1 |
| `features/real/real-admin.test.tsx` — "the tabs are a rail of pills…" | nome da navegação "Áreas do REAL" | o caso confere o nome novo; os rótulos, a ordem, os `data-testid` e o `aria-current` sem mudança | BR1.3 |
| `features/real/real-admin.test.tsx` — "the recent REAL orders of the detail stay text, never a badge" (`CONFIRMED`) | estado em português (Q7) | o caso confere "Confirmada" e "Compra", sem selo; caso novo: código desconhecido aparece como veio | BR10.4 |
| `features/real/real-admin.test.tsx` — os casos do kill switch REAL ("has its own title…", "switching it on with a reason…", "switching it off…", "wraps only the word of the state…", "…off is the success highlight badge") | motivo na tela e frase do desligado (Q10, A) | o motivo é preenchido em `admin-real-kill-switch-reason` antes do botão; a chamada continua com o motivo e a chave; a linha ligada continua "Ligado · Novas ordens REAL bloqueadas para todos; saques liberados"; a desligada passa a "Desligado · As carteiras do bot podem operar."; casos novos: o cartão "O que muda" com os dois efeitos; motivo vazio e acima de 500 não abrem a confirmação e não chamam a API; um motivo válido com espaços chega ao servidor igual ao da tela aparado; a confirmação mostra o motivo como texto, sem campo; uma nova tentativa depois de erro reaproveita a mesma chave; o diálogo com reasonText inválido nunca chama onSubmit; o campo é limpo depois do sucesso e mantém o texto depois de Cancelar e de erro | BR10.6 |
| `features/real/real-admin.test.tsx` — divergências | colunas na ordem da prancheta, cabeçalho "Estado" | caso novo: a ordem dos `columnheader`; os selos e "Compensar" sem mudança | BR10.7 |
| `features/real/real-admin.test.tsx` — restauração e tokens | frase do efeito na tela | casos novos: as duas frases à vista; o fluxo sem mudança | BR10.5, BR10.8 |
| `features/status/SystemStatusPage.test.tsx` — "shows the loading state and then every count" (`Pendentes: 3`, `Ativo: 12`, `Encerramento pendente: 0`) | cada contagem numa linha de rótulo e valor | cada linha tem o rótulo e o número esperados, no mesmo grupo | BR3.3 |
| `features/status/SystemStatusPage.test.tsx` — "shows the state of each source…" (`Simulada D: Falhou`) | nome, linha "simulada · última coleta…" e selo | a fonte tem o nome, a linha da coleta e o selo "Falhou" | BR3.3 |
| `features/status/SystemStatusPage.test.tsx` — "shows an UNKNOWN part as \"desconhecido\" with its reason…" e "…keeps an unknown value as text, never in a badge" | sem "?" e sem parênteses | "desconhecido" e o motivo em duas linhas, nunca zero, nunca em selo | BR3.4 |
| `features/status/SystemStatusPage.test.tsx` — "keeps data-state=\"known|unknown\" on a plain <div> card…" | o cartão passa de `div` a `section` | o elemento com `data-state` é um elemento HTML comum, sem atributo do Radix, nas sete partes | BR3.5 |
| `features/feedback/FeedbackListPage.test.tsx` — "shows each comment with the tenant name, the screen and the time" | tabela vira cartões, ordem tela, tenant, hora | cada cartão é um `article` com "Tela", "Tenant:" e "em", nessa ordem; o caso confere `feedback-list`, `feedback-item-<id>` e `feedback-text` presentes e `feedback-scroll` ausente (removido; listado no resumo da Unit) | BR5.1 |
| `features/killswitch/KillSwitchPage.test.tsx` — "shows OFF/ON in the highlight … badge, inside the same kill-switch-state" | "Estado:" entra no selo | o selo tem "Estado: DESLIGADO" ou "Estado: ACIONADO", dentro de `kill-switch-state` | BR8.1 |
| `features/data-requests/AdminDataRequests.test.tsx` — cabeçalho da coluna de abrir | "Ações" visível (Q5) | caso novo: `columnheader` "Ações" visível; o link "Abrir" sem mudança; caso novo: o filtro antes do link de registro no HTML | BR9.1 |
| `features/default-filter/DefaultFilterPage.test.tsx` — os três casos que acham o campo por `getByLabelText(text.fields.<campo>)` | o rótulo passa a ter o operador entre parênteses | os casos acham o campo pelo rótulo com o operador ("Holders mínimos (pelo menos)", "Liquidez mínima (US$) (pelo menos)") ou pelo `data-testid` de hoje, com as mesmas conferências de descrição e de atributo | BR6.1 |
| `features/default-filter/DefaultFilterPage.test.tsx` — o caso que lê `default-filter-next-cycle` com `text.nextCycle` e `default-filter-current-LIQUIDITY` com "60000" (linhas 319 e 320 de hoje) e os demais que leem o cartão da versão vigente | saem o cartão e o aviso fixo (Q8, C) | o caso confere que o aviso fixo e o cartão não existem, que `default-filter-current` tem "Versão vigente: N", que `default-filter-input-LIQUIDITY` tem 60000 e que a linha vigente do histórico tem o valor; casos novos: o diálogo de afrouxamento mostra `text.nextCycle` | BR6.1, BR6.3 |
| `features/data-requests/AnonymizeAccount.test.tsx` — "opens the dialog that says what leaves and what stays" | saem o resto da abertura e "O que sai" (Q9, B); fica a frase curta de irreversibilidade (complemento da Q9) | o caso passa a conferir que o diálogo tem `anonymize-dialog-irreversible` com "A anonimização não pode ser desfeita.", não tem a lista `anonymize-dialog-removed` nem o resto da abertura, e continua conferindo o nome acessível, `aria-modal` e a lista `anonymize-dialog-kept`; o título do caso troca "what leaves and what stays" por "that it cannot be undone and what stays" | BR9.5 |
| `features/data-requests/AdminDataRequests.test.tsx` — casos do registro por e-mail | sai a ajuda do identificador (Q9, B) | caso novo: o campo do identificador não tem descrição acessível nem o texto da ajuda; a recusa de conta inexistente sem mudança | BR9.2 |
| `features/real/real-admin.test.tsx` — divergência na lista e data da liberação | "Aberta" ou "—" (Q11, A); data depois do selo (Q12, A) | casos novos: com divergência aberta, a célula tem "Aberta"; sem nenhuma, "—"; no detalhe, a liberação com data mostra "Vigente · <data e hora>" | BR10.1, BR10.3 |
| `features/beta-goals/BetaGoalsPage.test.tsx` | nome da meta em h2 | caso novo: três h2 nos cartões; os status sem mudança | BR7.1 |
| `features/auth/auth.test.tsx`, `features/layout/AdminEntryHeader.test.tsx` | os dois botões sempre à vista (Q2); textos da prancheta (Q3, B) | o caso "shows the entry and no page when the cookie cannot be renewed" continua lendo `text.neverAskSecret` pelo catálogo, que passa a "Nunca pedimos frase secreta nem chave privada."; caso novo: a entrada tem a abertura e o aviso com o texto exato da prancheta e não tem "não autoriza operações" nem "Desconfie"; casos novos da Q2: sem carteira, os dois botões e o aviso; botão de carteira não encontrada não chama a API e mostra o aviso; com a Phantom, ela conecta | BR2.2, BR2.3 |
| `features/legal/LegalPage.test.tsx` | abas (Q6) | casos novos: a navegação "Documentos" com os dois links e `aria-current` na página atual | BR11.2 |
| `components/ui/page-heading.test.tsx` (nos dois apps) | propriedade `describedBy` | caso novo: com `describedBy`, o h1 tem `aria-describedby`; sem ela, nada muda | BR1.4, BR12.10 |

Ficam sem mudança: `badge-alert.test.tsx` (testa o `Badge` do kit com um glifo de exemplo), `TableScroll.test.tsx` (rótulo próprio do teste), `route-titles.test.tsx`, `h1-guard.test.ts`, `InvitesPage.test.tsx` (lê `data-testid` e textos que ficam), os demais casos do `AnonymizeAccount.test.tsx`, `LegalDocument.test.tsx`, `parity.test.ts` e `theme.test.ts` (com a cópia igual do `PageHeading`), `prohibited-terms.test.ts` (lê os textos novos dos três catálogos).

## Resumo

| Grupo | Regras | Do que trata |
|---|---|---|
| BR1 | BR1.1 a BR1.7 | moldura: topo sem "Administração" (Q1), selo REAL sem "◆", abas "Áreas do REAL", nota ligada ao h1 (desvio nº 17), rodapé (desvio nº 18), menu, estados |
| BR2 | BR2.1 a BR2.4 | entrada: layout de `AdminEntrar`, os dois botões sempre (Q2), textos da prancheta (Q3, B), estados |
| BR3 | BR3.1 a BR3.5 | Estado do sistema: linha da hora, quatro cartões, três grupos, "desconhecido" em duas linhas, `data-state` fora do Radix |
| BR4 | BR4.1 a BR4.2 | Convites: seção, região e datas (Q4), diálogo |
| BR5 | BR5.1 | Feedback em cartões |
| BR6 | BR6.1 a BR6.4 | Filtro padrão: formulário e histórico da prancheta, sem o cartão e o aviso fixo (Q8, C), auditoria e papel ADMIN |
| BR7 | BR7.1 a BR7.2 | Metas: cartões com h2, nota, convidados |
| BR8 | BR8.1 a BR8.2 | Kill switch: selo com "Estado:", diálogo |
| BR9 | BR9.1 a BR9.6 | Pedidos LGPD: lista com "Ações" (Q5), registro, detalhe, controles sem prancheta (Q9, B, desvio nº 41), anonimização, nada muda no atendimento |
| BR10 | BR10.1 a BR10.9 | REAL: usuários com "Vigente" e a coluna Divergência (Q11, A), detalhe com a data da liberação (Q12, A, desvio nº 42) e as ordens em português (Q7), tokens, kill switch REAL com o motivo na tela (Q10, A), divergências, restauração, invariantes |
| BR11 | BR11.1 a BR11.3 | termos públicos: cabeçalho "MemeTrade Admin" (desvio nº 15), abas (Q6), documento sem mudança |
| BR12 | BR12.1 a BR12.10 | régua comum: ajustes de teste, 111 casos e 80%, CSP e catálogo, desvios nº 41 e nº 42 (próximo livre nº 43), estados, teclado e 360 px, ponto de controle, nada no servidor, controles nativos, paridade |

## Assumptions & Open Questions

- A propriedade `describedBy` do `PageHeading` é um acréscimo opcional ao contrato C4 (dono U1), necessário para o `aria-describedby` do FR20.2; ela não muda nenhuma tela do web.
