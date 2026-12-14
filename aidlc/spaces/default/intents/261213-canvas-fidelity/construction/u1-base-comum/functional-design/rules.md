# Regras — U1 `u1-base-comum`

Base: `functional-design-questions.md` desta pasta (Q1 a Q3 com A) [Q1] [Q2] [Q3], `inception/requirements-analysis/requirements.md` (FR1 a FR6; NFR1 a NFR4, NFR9 a NFR15), `inception/user-stories/stories.md` (US1.1 a US1.6), `inception/domain-design/decisions.md`, `inception/contract-design/contract-summary.md` (C3, C4, C5) e `team.md` (Testing Posture e Code Style) [desc] [scope].

É uma Unit `ui`: as regras são de comportamento das telas, dos textos e das provas, sem entidade de domínio nova (não há `entities.md`).

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q3]: as perguntas de `functional-design-questions.md`, nesta pasta.

## Regras

```yaml
rules:
  # BR1 — Tipografia
  - id: BR1.1
    statement: Todo h1 dos dois apps usa peso 700 e espaçamento −0,02em, nos dois temas.
    category: constraint
    applies_to: PageHeading e o h1 das páginas sem moldura com sessão
    trigger: renderização de qualquer tela
    logic: SE um elemento é h1 ENTÃO recebe a classe de título do @theme (700, −0,02em)
    violation: o teste do PageHeading e as capturas reprovam
    source: FR3.1, AC1.1.1
  - id: BR1.2
    statement: O texto-base dos dois apps é de 15 px com altura de linha 1,5.
    category: constraint
    applies_to: body nos dois theme.css
    trigger: renderização de qualquer tela
    logic: SE é texto corrido sem classe de tamanho ENTÃO usa o tamanho-base de 15 px do @theme
    violation: o theme.test.ts reprova
    source: FR3.1, AC1.1.1
  - id: BR1.3
    statement: Os números usam a JetBrains Mono 500, arquivo WOFF2 em src/app/fonts/ de cada app, carregado por next/font/local, com OFL.txt, sem pacote novo e sem pedido à rede.
    category: constraint
    applies_to: layout.tsx e src/app/fonts/ dos dois apps
    trigger: build e carga da página
    logic: SE um valor é numérico ENTÃO usa a família mono no peso 500 servida pelo próprio app
    violation: font-guard.test.ts e real-lint.test.ts reprovam
    source: FR3.2, NFR13, AC1.1.2
  - id: BR1.4
    statement: A lista fechada do font-guard.test.ts passa a incluir a JetBrains Mono 500, as cópias do admin seguem iguais às do web e o layout.test.tsx espera os pesos novos; a mudança é listada no resumo da Unit como comportamento decidido no canvas.
    category: policy
    applies_to: font-guard.test.ts e layout.test.tsx dos dois apps
    trigger: troca das fontes
    logic: SE a lista de arquivos de fonte muda ENTÃO os dois testes mudam no mesmo commit e entram no resumo
    violation: a CI reprova o commit
    source: FR3.2, AC1.1.3
  # BR2 — Moldura
  - id: BR2.1
    statement: Só a moldura desenha o h1 das telas com sessão; title é obrigatório no AppShell e no AdminShell, e a U1 passa o h1 de hoje de cada tela dos dois apps como title.
    category: constraint
    applies_to: AppShell, TopBar, AdminShell, AdminLayout e todas as telas que os montam
    trigger: renderização de uma tela com sessão
    logic: SE a tela tem moldura com sessão ENTÃO o h1 vem só do PageHeading do topo, com o title recebido, e o conteúdo não tem h1 (no painel, o h1 dashboard-title sai do DashboardHeader para a moldura, e "Atualizado às" continua no conteúdo, no DashboardHeader, com o data-testid dashboard-updated-at de hoje). Ficam fora da moldura, com o próprio h1 e o comportamento de hoje, as telas sem moldura com sessão — no web LoginScreen (/entrar), InviteScreen, ReacceptanceScreen (/novo-aceite) e as páginas legais públicas; no admin AdminSignIn, RestrictedAccess e as páginas legais públicas.
    violation: o teste de guarda do h1 de cada moldura reprova
    source: FR4.1, AC1.2.2, C3, C4
  - id: BR2.2
    statement: Cada tela tem um único h1 em cada estado (carregando, não encontrado, pronto); um título dinâmico é só um valor novo de title.
    category: constraint
    applies_to: telas com título dinâmico (detalhe do bot, detalhe do pedido, telas do REAL)
    trigger: troca de estado da tela
    logic: SE o estado muda ENTÃO a tela passa outro title e continua com exatamente um h1
    violation: o teste Jest de um h1 por estado reprova
    source: FR4.1, AC1.2.2
  - id: BR2.3
    statement: O h1 mantém o id e o data-testid de hoje, e o main continua com aria-labelledby nesse id; uma tela que hoje não tem id no h1 (/pedidos/novo do admin) ganha um id novo, sem mudar o texto.
    category: constraint
    applies_to: PageHeading, AppShell, AdminShell
    trigger: renderização da tela
    logic: SE a tela passava titleId ENTÃO o PageHeading recebe o mesmo id e testId
    violation: os specs que buscam o h1 pelo id ou testid reprovam
    source: NFR1, AC1.2.2
  - id: BR2.4
    statement: Cada item do menu do web leva um ícone do lucide-react antes do texto (20 px, traço 1,8, aria-hidden), o nome do link é o texto do item, o item ativo tem aria-current="page" e a marca é "MemeTrade".
    category: constraint
    applies_to: PrimaryNav e NavItem
    trigger: renderização do menu
    logic: SE um item é desenhado ENTÃO usa NavItem com ícone aria-hidden e o texto do catálogo
    violation: os testes Jest do menu reprovam
    source: FR4.2, FR4.3, AC1.2.1, AC1.2.3
  - id: BR2.5
    statement: Com o REAL ligado no servidor, o menu mostra "Carteira do bot" com o selo "REAL" à direita; com o REAL desligado (padrão), nem o item nem o selo aparecem.
    category: policy
    applies_to: PrimaryNav
    trigger: renderização do menu
    logic: SE a configuração da sessão diz REAL ligado ENTÃO desenha o item com badge REAL SENÃO não desenha
    violation: o teste do menu nos dois estados reprova
    source: FR4.4, AC1.2.4
  - id: BR2.6
    statement: O rodapé legal (Termos de uso, Política de privacidade, a versão aceita e a marca "MemeTrade Analytics") fica dentro de <footer>, no fim do conteúdo.
    category: constraint
    applies_to: SessionSiteFooter
    trigger: renderização de tela com sessão
    logic: SE a tela tem moldura ENTÃO o rodapé legal é o último bloco, num footer
    violation: o SiteFooter.test.tsx reprova
    source: FR4.5, AC1.2.5
  - id: BR2.7
    statement: Cada h1 tem no máximo um selo, desenhado DENTRO do h1 pelo tag do PageHeading, e o titleTag tem três valores distintos — undefined (a tela não passa), null (a tela pede "sem selo") e um elemento (o selo da tela). Com undefined, a moldura do web põe no tag o selo de modo da conta, com os data-testid de hoje — "MODO PAPER (simulado)" em app-simulated-badge sem carteira do bot ativa (sempre com o REAL desligado), ou "PAPER" ao lado do RealBadge app-real-badge dentro de app-mode-tags com carteira ativa. Com null, o h1 fica sem selo. Com um elemento, o selo é o da tela e o de modo da conta não é desenhado. Cada tela mantém exatamente o valor de hoje — BotList (bots) e BotCreate (bot-create) passam null, porque misturam PAPER e REAL, e o BotScreens.test.tsx exige que bots-title não contenha paperLabel; o BotsShell mantém o padrão de hoje "MODO PAPER (simulado)" (Badge paper com botMessages.paperLabel) quando a tela não passa tag, usado pelo assistente enquanto carrega ou com erro e pelo detalhe enquanto carrega e no "não encontrado"; o assistente pronto passa RealBadge ou SimulatedBadge com testId wizard-mode-badge, conforme o mercado do bot; o detalhe pronto passa RealBadge ou SimulatedBadge com testId bot-mode-badge (o BotDetail.test.tsx lê REAL em bot-title de um bot REAL); RealArea e ActivationScreen passam o RealBadge de hoje (`<titleId>-badge` e real-activation-badge); o RealSection do admin passa o RealLabel; scanner, painel, P&L e conta não passam (undefined). O admin não tem selo de modo da conta, então undefined e null dão o mesmo resultado no admin.
    category: policy
    applies_to: PageHeading, AppShell, AdminShell, TopBar, BotsShell, BotList, BotCreate, BotWizard, BotDetail, RealArea, ActivationScreen, RealSection
    trigger: renderização do topo
    logic: SE titleTag === null ENTÃO sem selo; SE titleTag é um elemento ENTÃO tag = titleTag; SE titleTag === undefined ENTÃO tag = selo de modo da conta (SE há carteira do bot ativa ENTÃO PAPER + REAL SENÃO MODO PAPER (simulado))
    violation: TopBar.test.tsx, AppShell.test.tsx, BotScreens.test.tsx (bots-title sem paperLabel), BotDetail.test.tsx (REAL em bot-title) e os specs que leem bot-title e wizard-title com toContainText('SIMULADO') reprovam; um segundo selo no topo reprova o teste de um selo por h1
    source: FR4.6, AC1.2.6, NFR1
  - id: BR2.8
    statement: "Pular para o conteúdo" é a primeira parada do Tab nos dois apps, inclusive na entrada; os testes que contam paradas esperam o número medido na U1, listado no resumo, e um número maior que o de hoje vira linha da comparação ao fundador.
    category: constraint
    applies_to: AppShell, AdminLayout, LoginScreen, keyboard.spec.ts, LoginScreen.test.tsx
    trigger: navegação pelo teclado
    logic: SE a página carrega ENTÃO o primeiro Tab foca o link de pular
    violation: keyboard.spec.ts e LoginScreen.test.tsx reprovam
    source: NFR10, AC1.2.7, AC1.6.8
  - id: BR2.9
    statement: Abaixo de 1280 px, o topo tem duas linhas (1 — menu, h1 e selo; 2 — Tema escuro, Enviar feedback, carteira abreviada e Sair), cada controle uma vez no DOM e na ordem do Tab da interaction-spec; o topo do web deixa de ser sticky abaixo de 1280 px.
    category: constraint
    applies_to: TopBar e AdminLayout
    trigger: largura abaixo de 1280 px
    logic: SE a largura é menor que 1280 px ENTÃO o topo quebra em duas linhas sem duplicar controle
    violation: os specs de 320 e 360 px e o de foco de volta ao botão de feedback reprovam
    source: NFR11, AC1.2.1, AC1.6.9
  - id: BR2.11
    statement: O comportamento de foco de hoje continua igual. A moldura tem focusTitleKey — quando definido, o h1 ganha tabIndex=-1 e recebe o foco ao montar e a cada troca do valor — e titleFocusable — só tabIndex=-1, sem foco automático. Usam focusTitleKey o AccountScreen e o BotsShell (valor fixo, foco ao abrir) e o AdminDataRequestDetail (o valor muda quando o pedido carrega); usa titleFocusable o PnlScreen. O DashboardScreen continua focando o título do primeiro cartão (h2 no conteúdo), sem mudança. Os focos em h2, h3 e títulos de etapa (BotWizard, BotCreate, PnlModeBlock, BotPnlLines, BotDetail, BotRow, BotsCard, DashboardModeCards, DataRequestDetail) não mudam. As telas fora da moldura (LoginScreen, InviteScreen, ReacceptanceScreen, LegalDocument) mantêm o foco no próprio h1.
    category: constraint
    applies_to: PageHeading, AppShell, AdminShell, AccountScreen, BotsShell, PnlScreen, AdminDataRequestDetail, DashboardScreen
    trigger: abertura da tela e troca de estado
    logic: SE a tela focava o h1 ENTÃO passa focusTitleKey; SE o h1 só tinha tabIndex=-1 ENTÃO passa titleFocusable; SE o foco era em outro elemento ENTÃO nada muda
    violation: os testes Jest de foco ao abrir e os specs de teclado reprovam
    source: NFR10, AC1.6.8, NFR1
  - id: BR2.12
    statement: A moldura nova não tira nada da acessibilidade de teclado de hoje — o foco fica visível em todo controle da moldura e do kit (anel de 2 px na cor primária, grafite no admin, com 2 px de afastamento, nas duas paletas), todo campo e controle tem rótulo visível vindo do catálogo (o placeholder nunca é o nome) e todo grupo de campos é fieldset com legend; nas telas que a U1 muda (entrada, moldura dos dois apps) e nos componentes PageHeading e NavItem isso é conferido nesta Unit, e nas demais partes pela régua comum.
    category: constraint
    applies_to: PageHeading, NavItem, AppShell, TopBar, AdminLayout, LoginScreen e os formulários de cada parte
    trigger: navegação pelo teclado e renderização de controles
    logic: SE um controle recebe foco ENTÃO o anel do tema aparece; SE é campo ENTÃO tem label visível; SE é grupo ENTÃO fieldset com legend
    violation: o teste de contraste do anel, os testes Jest de rótulo e as capturas reprovam
    source: NFR10, AC1.6.8
  - id: BR2.10
    statement: No admin, o AdminShell recebe title, titleId e titleTag e o AdminLayout desenha o único h1 no topo; cada rota passa o título de hoje e as telas com título dinâmico montam o próprio AdminShell. Títulos das 15 rotas — / "Estado do sistema" (status-title); /convites "Convites" (invites-title); /feedback "Feedback dos convidados" (feedback-title); /filtro-padrao "Filtro padrão da descoberta automática" (default-filter-title); /kill-switch "Kill switch" (kill-switch-title); /metas "Metas do beta" (beta-goals-title); /pedidos "Pedidos de titular (LGPD)" (data-requests-title); /pedidos/novo "Registrar pedido recebido por e-mail" (id novo data-request-new-title); /pedidos/[id] dinâmico (data-request-title, montado pelo AdminDataRequestDetail); /real "REAL · Usuários"; /real/usuarios/[id] "REAL · Detalhe do usuário"; /real/tokens "REAL · Tokens bloqueados"; /real/kill-switch "Kill switch REAL"; /real/divergencias "REAL · Divergências"; /real/restauracao "REAL · Restauração" — as seis do REAL montadas pelo RealSection, com o id `<testId>-title` de hoje e o RealLabel no titleTag.
    category: constraint
    applies_to: AdminShell, AdminLayout e as 15 rotas do admin
    trigger: renderização de uma tela do admin
    logic: SE a rota monta AdminShell ENTÃO passa title SENÃO o componente da tela monta AdminShell com o título calculado
    violation: o teste de guarda do h1 do admin reprova
    source: FR4.1, C4, AC1.2.2
  # BR3 — desconhecido
  - id: BR3.1
    statement: Em todo texto de tela dos dois apps, o dado de mercado ausente aparece como "desconhecido" no selo neutro, e nas frases como a palavra em português concordando com a frase; nunca como zero. É uma ampliação declarada do unit-of-work.md e do C5, que citavam só o texto do scanner na U1, porque o FR5 e a US1.3 valem para qualquer tela dos dois apps [Q1]; os textos a mais são — web messages.ts — a frase dos tokens fora por dado ausente, "Dados parciais … campos unknown", columns/riskBand unknown, "unknown (conta como risco máximo)" e a frase do não realizado "fica unknown até o preço voltar"; admin — o texto do estado unknown do Estado do sistema.
    category: policy
    applies_to: catálogos dos dois apps
    trigger: dado de mercado ausente
    logic: SE o valor é do tipo unknown ENTÃO a tela mostra o texto do catálogo "desconhecido" no selo neutro
    violation: os testes Jest e o spec da fatia reprovam
    source: FR5, AC1.3.1
  - id: BR3.2
    statement: O código mantém o tipo unknown explícito (união discriminada, data-state="unknown", enums da API); só o texto da tela muda, e os testes que liam unknown na tela passam a ler "desconhecido" e entram no resumo.
    category: constraint
    applies_to: código dos dois apps
    trigger: troca do texto
    logic: SE um valor de código é unknown ENTÃO continua unknown; só a string do catálogo muda
    violation: os testes de tipo e de unknown nunca zero reprovam
    source: FR5, NFR1, AC1.3.2
  - id: BR3.3
    statement: Toda leitura de unknown como texto de tela nos specs e nos testes Jest passa a ler "desconhecido", e toda asserção negativa passa a negar "desconhecido" (por exemplo, not.toContainText('unknown') no zz-discovery-paper vira not.toContainText('desconhecido')), para nenhuma asserção passar no vazio depois da troca; as leituras de valor de código (data-state="unknown", tipos) não mudam.
    category: validation
    applies_to: specs de apps/web/e2e e testes Jest dos dois apps
    trigger: troca do texto
    logic: SE um teste lê ou nega unknown como texto de tela ENTÃO passa a ler ou negar "desconhecido"
    violation: uma asserção negativa sobre o texto antigo é defeito de teste e reprova a revisão
    source: FR5, NFR1, AC1.3.2
  # BR4 — Entrada
  - id: BR4.1
    statement: A entrada mostra o painel "Sobre o MemeTrade" (section com nome do catálogo, frases e pílulas da prancheta, marca "MemeTrade") ao lado do cartão; em 360 px, painel compacto em cima e cartão embaixo, na ordem do HTML.
    category: constraint
    applies_to: LoginScreen
    trigger: abertura de /entrar
    logic: SE a entrada abre ENTÃO desenha o painel e o cartão; a frase do painel não é heading; o único h1 é "Entrar"
    violation: LoginScreen.test.tsx e o spec da fatia reprovam
    source: FR6, FR6.1, AC1.4.1, AC1.4.2
  - id: BR4.2
    statement: Os links "Termos de uso" e "Política de privacidade" da entrada abrem as páginas públicas, sem sessão.
    category: constraint
    applies_to: LoginScreen
    trigger: ativação do link
    logic: SE a pessoa ativa um link legal ENTÃO navega para /termos ou /privacidade sem pedir sessão
    violation: o spec da fatia reprova
    source: FR6.2, AC1.4.3
  - id: BR4.3
    statement: A frase "Ao entrar, você aceita…" não aparece na entrada, "Conectar Phantom" fica sempre visível e o aceite explícito continua no convite e no novo aceite.
    category: policy
    applies_to: LoginScreen
    trigger: abertura de /entrar
    logic: SE a entrada abre ENTÃO não há a frase e o botão Phantom está visível
    violation: LoginScreen.test.tsx reprova
    source: FR6.3, FR6.4, AC1.4.4
  # BR5 — Textos e varredura
  - id: BR5.1
    statement: Nenhum texto de interface, inclusive aria-label, fica escrito direto no código das telas; tudo vem do catálogo do app, e os componentes de src/components/ui recebem o texto por propriedade.
    category: constraint
    applies_to: os dois apps
    trigger: qualquer texto novo ou mudado
    logic: SE um texto aparece na tela ENTÃO vem de messages ou de um messages.ts de feature
    violation: o prohibited-terms.test.ts reprova
    source: NFR14, AC1.6.12
  - id: BR5.2
    statement: Em cada app, a varredura de termos proibidos lê uma lista fechada de catálogos (no web, o principal e todos os de feature, inclusive os sete de hoje fora dela), e um teste de guarda falha se algum *messages.ts de src/ ficar fora da lista.
    category: constraint
    applies_to: prohibited-terms.test.ts dos dois apps
    trigger: CI
    logic: SE existe um *messages.ts fora da lista ENTÃO o guarda reprova
    violation: a CI reprova
    source: NFR14, AC1.6.12
  - id: BR5.3
    statement: O admin ganha o mesmo teste de varredura, lendo pelo caminho a lista de termos do web (apps/web/src/content/prohibited-terms.json), com as funções de varredura copiadas iguais e paridade; nos dois apps, um termo plantado reprova. A lista fechada de catálogos do admin é src/lib/i18n/messages.ts, src/features/real/messages.ts e src/features/legal/messages.ts; o guarda do admin procura todo arquivo src/**/*messages.ts que não seja teste e reprova se algum estiver fora da lista ou se um da lista não existir (o mesmo guarda do web, com a lista do web).
    category: constraint
    applies_to: apps/admin prohibited-terms.test.ts e prohibited-terms.ts
    trigger: CI
    logic: SE um catálogo do admin tem termo da lista ENTÃO o teste reprova
    violation: a CI reprova
    source: NFR14, AC1.6.12
  # BR6 — Tema
  - id: BR6.1
    statement: As duas paletas dos dois theme.css declaram as seis variáveis novas (--hero, --hero-border, --row-selected, --segment-active, --option-selected, --trend-flat), com paridade de nomes e a única diferença entre os apps sendo a cor grafite do admin.
    category: constraint
    applies_to: theme.css dos dois apps
    trigger: CI
    logic: SE uma variável existe numa paleta ENTÃO existe na outra e no outro app
    violation: theme.test.ts reprova
    source: NFR9, AC1.6.7, C5
  - id: BR6.2
    statement: Os pares das variáveis novas passam no contraste (texto 4,5:1; borda e anel 3:1) nas duas paletas antes de qualquer tela usar a variável; uma cor reprovada é ajustada só no theme.css e vai ao fundador.
    category: validation
    applies_to: teste de contraste dos dois apps
    trigger: CI
    logic: SE um par fica abaixo do limite ENTÃO o teste reprova e a cor volta ao fundador
    violation: a CI reprova
    source: NFR9, AC1.6.7
  - id: BR6.3
    statement: Nenhum componente usa ou gera o atributo style, nenhum <style> entra sem o nonce e a CSP do web não muda; ícones usam atributos SVG.
    category: constraint
    applies_to: os dois apps
    trigger: CI e navegador
    logic: SE um valor é calculado ENTÃO vira classe ou atributo data-*
    violation: ESLint (react/forbid-dom-props) e o spec de CSP reprovam
    source: NFR12, AC1.6.10
  # BR7 — Provas da fatia e régua comum
  - id: BR7.1
    statement: O spec da fatia (apps/web/e2e/canvas-fidelity-slice/, só leitura, sem zz-) passa pelos dois temas com uma única entrada da conta do smoke, por causa do limite de 10 entradas por minuto por IP (429) — tema claro, confere a entrada com o painel e os dois links públicos; entra uma vez; confere o h1 no topo com o selo e a marca "MemeTrade" e "desconhecido" no scanner; troca para o tema escuro na sessão, recarrega e confere o mesmo; sai e confere a entrada no tema escuro. Falha em qualquer violação de CSP.
    category: policy
    applies_to: SliceSpec
    trigger: verify.sh na CI
    logic: SE qualquer passo ou a coleta de CSP falha ENTÃO o spec falha
    violation: os jobs smoke e e2e ficam vermelhos
    source: NFR3, AC1.5.1
  - id: BR7.2
    statement: A prova do ponto de controle da U1 é o run verde do ci do commit (smoke e e2e), com a árvore limpa fora dos registros do AI-DLC e o commit no remoto.
    category: policy
    applies_to: ponto de controle da U1
    trigger: fim da Unit
    logic: SE o run do ci do SHA está verde E a árvore está limpa E o commit está no remoto ENTÃO a prova vale
    violation: o verify-checkpoint.sh devolve código diferente de zero
    source: NFR3, AC1.5.2
  - id: BR7.3
    statement: A causa da diferença entre os 125 casos do 6dab7e7 e os 110 do 0367a99 é apurada e registrada no resumo da Unit e levada ao fundador; até lá vale a medida de 110.
    category: policy
    applies_to: resumo da U1
    trigger: fim da Unit
    logic: SE a Unit fecha ENTÃO o resumo traz a causa
    violation: o ponto de controle não fecha
    source: NFR1.2, AC1.5.3
  - id: BR7.4
    statement: Antes de fechar a U1, o timeout-minutes do captures.yml já está em 180 (passo do fundador) e o tempo do primeiro run nos dois temas fica no resumo; acima de 180 minutos, a divisão volta ao fundador com o tempo medido.
    category: policy
    applies_to: captures.yml e resumo da U1
    trigger: fim da Unit
    logic: SE o run passa de 180 min ENTÃO a escolha da divisão vai ao fundador
    violation: o ponto de controle não fecha
    source: NFR4.1, NFR4.2, AC1.5.4
  - id: BR7.5
    statement: Cada parte fecha só com a comparação lado a lado das suas pranchetas (cinco itens do FR1.1 em 1280 px de cada tema; em 360 px, os três primeiros e sem rolagem lateral), com a lista de diferenças vazia ou só com os desvios da parte (B1 nº 1, 2, 7 e 8).
    category: policy
    applies_to: fim de cada parte
    trigger: ponto de controle
    logic: SE há item reprovado fora dos desvios da parte ENTÃO a parte não fecha
    violation: o ponto de controle não fecha
    source: FR1.1, FR1.2, FR1.3, FR1.4, FR1.6, AC1.6.1
  - id: BR7.6
    statement: Uma diferença nova, fora da lista, volta ao fundador como pergunta antes do código e só fica com a decisão dele, que entra na lista.
    category: policy
    applies_to: toda a construção
    trigger: diferença achada
    logic: SE a diferença não está na lista ENTÃO para e pergunta
    violation: a diferença entra na lista de reprovados
    source: FR1.5, AC1.6.2
  - id: BR7.7
    statement: Telas e estados que o canvas não desenha mantêm os textos e a estrutura de hoje, com o visual de Estilo nos dois temas; nenhum estado novo é inventado além dos dois da busca.
    category: constraint
    applies_to: estados sem prancheta
    trigger: renderização desses estados
    logic: SE o estado não tem prancheta ENTÃO texto e estrutura de hoje
    violation: os testes desses estados reprovam
    source: FR2, AC1.6.3
  - id: BR7.8
    statement: No fim de cada parte, os casos do verify.sh contados com playwright test --list são pelo menos 110 e nenhum caso da base do 0367a99 foi apagado; os ajustes de texto em testes ficam listados no resumo.
    category: validation
    applies_to: verify.sh e resumo da Unit
    trigger: fim da parte
    logic: SE a contagem cai ou um caso da base some ENTÃO a parte não fecha
    violation: o ponto de controle não fecha
    source: NFR1.1, AC1.6.4
  - id: BR7.9
    statement: Jest dos dois apps e JaCoCo da API ficam com pelo menos 80% de linhas, com src/components/ui contando.
    category: validation
    applies_to: CI
    trigger: CI
    logic: SE a cobertura cai abaixo de 80% ENTÃO o build falha
    violation: a CI reprova
    source: NFR2, AC1.6.5
  - id: BR7.10
    statement: O captures fotografa num só run todas as telas dos dois apps nos dois temas, em 1280 e 360 px, nos três motores, inclusive a entrada do admin (já na U1) e o detalhe do token (quando a U2 o entrega), e o fundador aprova o run.
    category: policy
    applies_to: CapturesSuite
    trigger: fim de cada parte e antes da publicação
    logic: SE uma tela falta ou um tema falta ENTÃO o run não vale
    violation: o ponto de controle não fecha
    source: NFR4, AC1.6.6
  - id: BR7.11
    statement: Em 360 px nenhuma página rola para o lado nos dois temas; tabelas largas rolam dentro de TableScroll; os specs de 320 e 360 px continuam verdes.
    category: constraint
    applies_to: os dois apps
    trigger: largura de 360 px
    logic: SE a página é mais larga que a janela ENTÃO o spec de largura reprova
    violation: a CI reprova
    source: NFR11, AC1.6.9
  - id: BR7.12
    statement: A lista fechada de dependências do real-lint.test.ts não muda e nenhum pacote novo de produção entra; os testes de guarda real-lint.test.ts, lint-rules.test.ts e guest-bundle-test.mjs continuam verdes e sem mudança.
    category: constraint
    applies_to: package.json e testes de guarda dos dois apps
    trigger: CI
    logic: SE uma dependência nova aparece ou um guarda muda ENTÃO precisa de decisão registrada do fundador
    violation: a CI reprova
    source: NFR13, NFR15, AC1.6.11, AC1.6.13
```

## Resumo

| Grupo | Regras | Tema |
|---|---|---|
| BR1 | BR1.1 a BR1.4 | tipografia do canvas e testes de fonte |
| BR2 | BR2.1 a BR2.12 | moldura dos dois apps: h1 por `title`, menu, rodapé, um selo dentro do h1, teclado e foco, topo abaixo de 1280 px, títulos do admin |
| BR3 | BR3.1 a BR3.3 | "desconhecido" na tela (ampliação declarada), `unknown` no código, asserções negativas trocadas [Q1] |
| BR4 | BR4.1 a BR4.3 | entrada com o painel e os links legais |
| BR5 | BR5.1 a BR5.3 | textos só nos catálogos e varredura nos dois apps |
| BR6 | BR6.1 a BR6.3 | tema, contraste e CSP |
| BR7 | BR7.1 a BR7.12 | spec da fatia [Q3], prova pelo `ci` e régua comum de cada parte |

## Assumptions & Open Questions

None.
