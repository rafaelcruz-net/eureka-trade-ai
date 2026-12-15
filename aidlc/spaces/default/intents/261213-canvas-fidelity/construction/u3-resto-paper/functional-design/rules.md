# Regras — U3 `u3-resto-paper`

Base: `functional-design-questions.md` desta pasta (Q1 a Q3 e Q13 a Q16 com a recomendada; Q4 a Q12 e Q17 com a opção A, decisão do fundador em 2026-12-14) [Q1] [Q2] [Q3], `inception/requirements-analysis/requirements.md` (FR1, FR2, FR12 a FR18; NFR1, NFR2, NFR9 a NFR15), `inception/user-stories/stories.md` (US3.1 a US3.3 e US1.6), `inception/domain-design/components.md` (`WebPaperScreens`), `inception/contract-design/contract-summary.md` (C3 a C6), `ideation/rough-mockups/wireframes.md` (W4 a W14), a lista fechada de desvios e `team.md` (Testing Posture e Code Style), conferidos no código do commit `08753ae` [desc] [scope].

É uma Unit `ui`: as regras são de comportamento das telas, dos textos e das provas, sem entidade de domínio nova. A única mudança no servidor é a da Q5 (A, decisão do fundador): o campo opcional `selectionKind` no `BotSummary`, calculado na leitura, sem tabela, migração nem rota nova (BR1.8); ela muda a restrição "No servidor, só a busca do FR7". Não há `entities.md`.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q3]: as perguntas de `functional-design-questions.md`, nesta pasta; as Q4 a Q17 são citadas como "Q4" a "Q17".

## Regras

```yaml
rules:
  # BR1 — Lista de bots (W4, WebBots)
  - id: BR1.1
    statement: 'O h1 da lista é "Bots PAPER", entregue à moldura pela propriedade title, com o id e o data-testid bots-title de hoje e sem selo (titleTag null, como hoje).'
    category: constraint
    applies_to: BotList, botListModeMessages.title
    trigger: abertura de /bots
    logic: 'SE a lista abre ENTÃO o título vem do catálogo com o texto "Bots PAPER" e é o único h1'
    violation: 'o teste de um h1 por tela e os specs u5-bots-decision e zz-paper-real-unico (bots-title) reprovam'
    source: FR12, AC3.1.1
  - id: BR1.2
    statement: 'A lista segue a ordem da prancheta: uma linha com o filtro por modo (desvio nº 4, rádios nativos bots-mode-filter-*), "Filtrar por estado" (select nativo bots-filter, com "Todos os estados" e os seis estados), a contagem "N de M bots ativos" (bots-counter) e "Criar bot" (bots-create) à direita; depois o cartão "Lista de bots" com a região rolável "Tabela de bots" (TableScroll, role region, aria-label do catálogo).'
    category: constraint
    applies_to: BotList, BotModeFilter
    trigger: lista carregada
    logic: 'SE a lista tem bots ENTÃO os controles ficam numa linha que quebra abaixo de 1280 px, e a tabela fica dentro da região rolável; o filtro por modo só aparece com bots, como hoje'
    violation: 'a comparação lado a lado e o BotList.test.tsx reprovam'
    source: FR12, AC3.1.1, desvio nº 4
  - id: BR1.3
    statement: 'A tabela tem as colunas Nome, Modo, Estado, Seleção, P&L e Ações, com cabeçalhos columnheader, tbody, tr e td; Modo fica logo depois de Nome, como hoje (desvio nº 4); em Estado, o selo do estado com o texto exato de hoje e, abaixo, o motivo da pausa em texto (bots-reasons-<id>).'
    category: constraint
    applies_to: BotList, BotRow
    trigger: lista com itens
    logic: 'SE um bot é listado ENTÃO a linha mantém bots-row-<id>, bots-mode-badge-<id>, data-deleted e os demais atributos de hoje, e cada célula mostra só o próprio valor'
    violation: 'os specs que leem bots-row, bots-mode-badge e data-deleted reprovam'
    source: FR12, AC3.1.1, NFR1
  - id: BR1.4
    statement: 'A coluna Seleção mostra o tipo de seleção do bot pelo rótulo do catálogo ("Descoberta automática", "Escolher tokens", "Meus filtros"), lido do campo opcional selectionKind do item da lista (Q5, A); um item sem o campo, ou com valor fora da lista, mostra "desconhecido" no selo neutro, nunca vazio.'
    category: constraint
    applies_to: BotList, BotRow, botMessages.discovery.kinds
    trigger: lista com itens
    logic: 'SE selectionKind é DISCOVERY, CUSTOM_RULES ou TOKENS ENTÃO a célula mostra o rótulo do catálogo; SENÃO "desconhecido"; nenhuma leitura a mais por bot'
    violation: 'a coluna mostra um tipo inventado ou vazio; o BotListTable.test.tsx reprova'
    source: FR12, AC3.1.1, Q5
  - id: BR1.5
    statement: 'Cada linha tem a ação da prancheta ("Abrir" leva ao detalhe; "Retomar" leva o rascunho ao assistente) e, na mesma célula Ações, os botões rápidos de hoje (os comandos rápidos e "Excluir o bot", com os data-testid e os nomes acessíveis de hoje); o aviso do simulado (bots-disclaimer) e o aviso da quantidade própria do REAL (bots-own-quantity-notice) ficam acima da tabela, com as condições de hoje; o texto de abertura (listIntro) sai. Os elementos a mais são o desvio nº 24 (Q6, A).'
    category: constraint
    applies_to: BotList, BotRow, botMessages.listIntro
    trigger: lista com itens
    logic: 'SE o bot é rascunho ENTÃO o link é "Retomar", SENÃO "Abrir"; os botões rápidos aparecem pelas regras de hoje de cada estado; o aviso do simulado aparece quando a lista mostra bot PAPER, e o do REAL com a flag de hoje'
    violation: 'o zz-bot-deletion ("Excluir o bot <nome>"), o zz-paper-real-unico (bots-disclaimer) e o BotList.test.tsx reprovam'
    source: FR12, AC1.6.2, Q6, desvio nº 24
  - id: BR1.6
    statement: 'O P&L de cada linha fica na unidade do próprio modo (PAPER em US$, REAL em SOL só por features/real/money.ts), sem total que some os modos; o rascunho mostra "—" como hoje (o "US$ 0,00" da prancheta é dado de exemplo), e um P&L sem preço mostra "desconhecido" com o motivo, nunca zero.'
    category: calculation
    applies_to: BotList, pnlOf
    trigger: leitura do P&L por modo
    logic: 'SE o valor é conhecido ENTÃO ele aparece com sinal e cor do tema acompanhada de texto; SE é desconhecido ENTÃO aparece "desconhecido (motivo)"; nenhuma linha nem rodapé soma PAPER e REAL'
    violation: 'os testes de separação dos modos e o BotList.test.tsx reprovam'
    source: AC3.2.2, C-11, FR1.2
  - id: BR1.7
    statement: 'Os estados que a prancheta não desenha (carregando, erro com "Tentar de novo", lista vazia, vazio por modo e por estado, aviso de exclusão, "Desfazer", diálogos de exclusão) mantêm os textos e a estrutura de hoje, no visual dos cartões e avisos de Estilo.'
    category: constraint
    applies_to: BotList, DeleteBotDialog, UndoToast
    trigger: qualquer estado sem prancheta
    logic: 'SE o estado não está na prancheta ENTÃO o texto e os data-testid de hoje ficam'
    violation: 'os specs zz-bot-deletion e zz-real-close-delete reprovam'
    source: FR2, AC1.6.3
  - id: BR1.8
    statement: 'O servidor acrescenta ao BotSummary o campo opcional selectionKind (DISCOVERY, CUSTOM_RULES ou TOKENS), calculado na leitura a partir da seleção de tokens gravada no bot, pela mesma regra que o app usa hoje em kindOf, sem tabela, migração, índice nem rota nova; o openapi-guest.yaml, o GuestOpenApiContractTest, os tipos do apps/web gerados de novo e o check:api mudam juntos. A mudança troca a restrição "No servidor, só a busca do FR7" por decisão do fundador (Q5, A, 2026-12-14).'
    category: constraint
    applies_to: BotSummaryView (módulo bots), openapi-guest.yaml, lib/api/schema.d.ts do apps/web
    trigger: cada leitura da lista, dos comandos e do canal ao vivo que devolve BotSummary
    logic: 'selectionKind = TokenSelection.kind() do bot carregado (o rascunho novo nasce com TokenSelection.empty(), então DISCOVERY); o campo é aditivo, o tenant continua vindo do contexto de autenticação, e PAPER e REAL não passam a compartilhar dado. Testes alcançados, todos rodados antes do push (regra do project.md de 2026-12-13) - GuestOpenApiContractTest (o caso novo fica ao lado do que hoje confere deletionKind no BotSummary e diz que selectionKind está nas propriedades e fora de required), U5OpenApiContractTest e U9OpenApiContractTest (leem o schema BotSummary e só continuam verdes, sem caso novo), BotSummaryModeTest (ganha o caso dos três tipos e do rascunho novo), os tipos do apps/web gerados de novo (lib/api/schema.d.ts) e o check:api dos dois apps; o U7ContractsTest não lê o BotSummary e não muda. Canal ao vivo - o servidor manda o campo nos envelopes de bot como em toda resposta com BotSummary; no apps/web, dashboard/envelopes.ts monta o BotSummary campo a campo e descarta campos extras, então o painel ignora selectionKind (o painel não mostra a seleção), e um caso novo do teste de envelopes confere que o campo extra é ignorado sem erro'
    violation: 'um dos testes de contrato ou de lista fechada acima, o check:api ou o BotSummaryModeTest reprovam'
    source: FR12, AC3.1.1, Q5, NFR1.3
  - id: BR1.9
    statement: 'O campo selectionKind não aciona o portão de carga da publicação (Q19, A, decisão do fundador): é aditivo e calculado do bot que a leitura já carrega, sem consulta, junção ou leitura nova e sem mudar o caminho do REAL; o custo é copiar um enum por item. A publicação continua pedindo o run verde do cenário de carga do scanner com a busca (team.md, Deployment), como antes.'
    category: policy
    applies_to: a publicação do intent, o resumo da Unit
    trigger: a decisão de implantar o SHA final
    logic: 'SE a única mudança de servidor da U3 é o selectionKind ENTÃO nenhum cenário de carga novo é pedido por ela; SE a geração de código acrescentar consulta ao caminho da lista de bots ENTÃO a decisão volta ao fundador'
    violation: 'a publicação pede um portão que o fundador dispensou, ou deixa de pedir o da busca'
    source: Q19, NFR1.3, AC1.6.2

  # BR2 — Assistente do bot PAPER (W5 e W6, WebBotNovo)
  - id: BR2.1
    statement: 'A etapa 1 (/bots/new) e o assistente (/bots/new/<id>) mostram a mesma lista "Etapas" da prancheta (ol com aria-label do catálogo, cinco itens numerados com o número aria-hidden), com aria-current="step" no item atual; no PAPER os itens são 1 Estratégia, 2 Seleção de tokens, 3 Saldo virtual, 4 Limites e 5 Revisão.'
    category: constraint
    applies_to: BotCreate, BotWizard, um componente WizardStepList
    trigger: abertura de qualquer etapa
    logic: 'SE a etapa N está aberta ENTÃO o item N tem aria-current="step" e o realce do tema (sem cor solta), e os demais ficam neutros'
    violation: 'o WizardSteps.test.tsx e a comparação lado a lado reprovam'
    source: FR13, AC3.1.2
  - id: BR2.2
    statement: 'O h2 de progresso continua com o id e o data-testid de hoje (bot-create-step, wizard-step) e com o texto "Etapa N de 5: <nome da etapa>", só para leitores de tela (classe sr-only); os nomes vêm do catálogo.'
    category: constraint
    applies_to: BotCreate, BotWizard, botMessages.wizard.steps, modeStepMessages.stepIndicator
    trigger: abertura de qualquer etapa
    logic: 'SE a etapa N está aberta ENTÃO o h2 diz "Etapa N de 5: <nome>" (etapa 1 "Estratégia"; PAPER 2 "Seleção de tokens", 3 "Saldo virtual", 4 "Limites", 5 "Revisão"); o h2 não aparece na tela'
    violation: 'os specs que leem bot-create-step e wizard-step reprovam'
    source: FR13, AC3.1.2, Q3
  - id: BR2.3
    statement: 'O foco segue o wireframes.md: ao abrir a etapa 1, o rádio "Simulado"; ao trocar de etapa, o primeiro campo da etapa nova; na Revisão, o h3 "Revisão", visível e com tabIndex=-1; o foco é sempre visível.'
    category: constraint
    applies_to: BotCreate, BotWizard, BotsShell
    trigger: abertura da etapa 1 e cada troca de etapa
    logic: 'SE a etapa muda ENTÃO o foco vai ao primeiro campo da etapa nova, nunca a um elemento invisível; SE a etapa 1 abre ENTÃO o foco vai ao rádio "Simulado" (o BotCreate deixa de pedir foco no h1)'
    violation: 'o WizardSteps.test.tsx (casos de foco ajustados) reprova'
    source: FR13, AC1.6.8, Q3
  - id: BR2.4
    statement: 'A etapa 1 tem, de cima para baixo, os grupos nativos "Modo" (Simulado e Real em cartões de opção, com os avisos de hoje sobre a disponibilidade do Real; desvio nº 19), "Estratégia modelo" (cartões de opção de hoje; desvio nº 20) e "Como o bot escolhe os tokens" (as três opções da prancheta com as descrições dela), o campo "Nome do bot" com "De 1 a 60 caracteres.", o link "Voltar" para /bots e o botão "Criar rascunho"; num bot REAL o botão continua "Continuar para a confirmação", com o diálogo de hoje.'
    category: constraint
    applies_to: BotCreate, ModeStep, catálogo botMessages
    trigger: abertura de /bots/new
    logic: 'SE o modo é Simulado ENTÃO o botão diz "Criar rascunho" (antes "Criar rascunho simulado"); SE é Real ENTÃO o texto e o fluxo de hoje ficam; cada grupo é fieldset com legend'
    violation: 'o BotCreate.test.tsx e o spec zz-paper-real-unico (bot-create-submit) reprovam'
    source: FR13, FR13.1, AC3.1.2, desvios nº 19 e nº 20
  - id: BR2.5
    statement: 'Na etapa 1, "Como o bot escolhe os tokens" começa em "Escolher tokens" quando o endereço traz mint e em "Descoberta automática" nos demais casos; a escolha fica só no estado da tela, nada vai ao armazenamento do navegador, e sair ou recarregar sem "Criar rascunho" não cria bot e volta ao padrão.'
    category: constraint
    applies_to: BotCreate
    trigger: abertura, recarga ou saída da etapa 1
    logic: 'SE a etapa 1 abre ENTÃO o tipo é TOKENS com mint no endereço, SENÃO DISCOVERY; SE a pessoa sai sem "Criar rascunho" ENTÃO nenhuma chamada de criação é feita'
    violation: 'o BotCreate.test.tsx (casos novos de padrão e de recarga) reprova'
    source: FR13.2, AC3.1.3, AC2.2.3
  - id: BR2.6
    statement: '"Criar rascunho" cria o bot como hoje (estratégia, nome e modo) e abre o assistente com o tipo escolhido no endereço (/bots/new/<id>?kind=<tipo>, junto com chain e mint quando vieram). O assistente só usa o kind do endereço quando a seleção gravada no servidor está vazia (sem tokens e sem regras, como TokenSelection.isEmpty, o estado do rascunho novo); quando o wizard-next-1 grava o passo 1 com sucesso, o assistente tira kind, chain e mint do endereço com router.replace, sem nova entrada no histórico. kind, chain e mint são lidos uma só vez, na primeira carga do assistente (guardados em useRef ou no estado inicial); fetchDraft e o useEffect da carga deixam de depender de scanQuery (useSearchParams().toString()), para o router.replace não refazer a leitura nem voltar à Etapa 2 (revisão 2). Valor fora da lista é ignorado, e o token do scanner só entra na seleção quando o tipo é TOKENS, sem repetir um mint que já esteja nela. (Correção da revisão 1, R-01: draftStep não serve de critério, porque o rascunho novo já nasce com draftStep 1 e o passo 1 grava max(draftStep, 1).)'
    category: validation
    applies_to: BotCreate.openWizard, BotWizard (carga do rascunho e wizard-next-1)
    trigger: 'o botão "Criar rascunho", a carga do assistente e o wizard-next-1'
    logic: 'SE a seleção gravada não tem tokens nem regras e kind é DISCOVERY, CUSTOM_RULES ou TOKENS ENTÃO a seleção começa nesse tipo; SE a seleção gravada tem tokens ou regras, ou kind falta ou é inválido, ENTÃO vale a regra de hoje (TOKENS com mint, SENÃO o tipo gravado); SE o tipo é TOKENS e há mint ENTÃO o token entra uma vez só; SE o wizard-next-1 grava ENTÃO o endereço fica /bots/new/<id>, e recarregar depois disso abre o tipo gravado'
    violation: 'o BotWizard.test.tsx e o bot-create-origin.test.tsx (casos novos) reprovam'
    source: FR13.2, AC3.1.4, AC2.2.4, C6, Q2
  - id: BR2.7
    statement: 'A etapa 2 "Seleção de tokens" tem o grupo "Como o bot escolhe os tokens" com os rádios wizard-kind-* de hoje, já marcado com a escolha da etapa 1, o conteúdo do tipo como hoje (o filtro padrão com a versão, minhas regras ou os tokens por mint) e os parâmetros da estratégia; wizard-next-1 grava o passo 1 do servidor, como hoje.'
    category: constraint
    applies_to: BotWizard, SelectionStep
    trigger: abertura da etapa 2
    logic: 'SE a seleção não está pronta ENTÃO wizard-next-1 fica desabilitado com o motivo de hoje; SE a pessoa troca o tipo ENTÃO o conteúdo troca como hoje; o rótulo "Usar meus filtros" passa a "Meus filtros"; a Etapa 2 não tem "Voltar", como hoje a primeira página do assistente (voltar à etapa 1 criaria outro rascunho), e o modo, a estratégia e o nome não mudam depois de "Criar rascunho"'
    violation: 'os specs u5-bots-decision, u9-dashboard, zz-discovery-paper e zz-paper-real-unico reprovam'
    source: FR13, AC3.1.2, AC3.1.4, Q1, Q2
  - id: BR2.8
    statement: 'A etapa 3 "Saldo virtual" tem só o campo de hoje (wizard-balance, em USDC, de 100 ao teto, padrão 1.000, "É dinheiro simulado."); wizard-next-2 confere o valor na tela e segue para a etapa 4, sem gravar.'
    category: validation
    applies_to: BotWizard
    trigger: wizard-next-2
    logic: 'SE o saldo é inválido ENTÃO o erro de hoje fica ao lado do campo, ligado e marcado inválido, e a etapa não muda; SENÃO a etapa 4 abre'
    violation: 'o BotWizard.test.tsx reprova'
    source: FR13, Q1
  - id: BR2.9
    statement: 'A etapa 4 "Limites" tem os campos de limite de hoje (wizard-limits-*), com os padrões tirados do saldo; wizard-next-3 grava o passo 2 do servidor (saldo e limites) e, em seguida, o passo 3, deixando o bot VALIDATED, e abre a Revisão.'
    category: validation
    applies_to: BotWizard
    trigger: wizard-next-3
    logic: 'SE os limites são inválidos ENTÃO os erros ficam ao lado dos campos e nada é gravado; SE o passo 2 grava e o passo 3 falha ENTÃO a etapa 4 fica aberta com a mensagem de erro de hoje e "Continuar" tenta de novo os dois passos; SE os dois gravam ENTÃO a Revisão abre. Consequência conhecida do remapeamento da Q1 (revisão 1, R-06 b) - o bot fica VALIDATED antes de a pessoa ver a Revisão; "Voltar" da Revisão abre a Etapa 4 com o bot ainda VALIDATED, e gravar o passo 2 de novo devolve o bot a DRAFT e cria outra versão de limites, como hoje ao voltar de "Início"; quem abandona na Revisão vê "Abrir" (não "Retomar") na lista, e o detalhe mostra "Retomar" para o assistente (bot-open-wizard), como hoje para um bot VALIDATED'
    violation: 'o zz-bot-deletion (bot VALIDATED depois de wizard-next-3) e o BotWizard.test.tsx (casos "passo 3 falha" e "Voltar da Revisão com o bot VALIDATED") reprovam'
    source: FR13, Q1
  - id: BR2.10
    statement: 'A etapa 5 "Revisão" mostra o resumo de hoje (estratégia, parâmetros, saldo e limites) e o texto das hipóteses, com "Voltar" e wizard-start "Iniciar bot PAPER"; iniciar leva ao detalhe do bot; as mensagens de início recusado são as de hoje.'
    category: constraint
    applies_to: BotWizard
    trigger: abertura da Revisão e wizard-start
    logic: 'SE a pessoa ativa wizard-start ENTÃO o bot é iniciado como hoje; SE o início é recusado ENTÃO aparece a frase de hoje ("3 de 3 bots ativos…", "Pausado pelo sistema…" ou "O bot não foi iniciado e continua salvo…")'
    violation: 'os specs que terminam em wizard-start e o BotWizard.test.tsx reprovam'
    source: FR13, Q1
  - id: BR2.11
    statement: 'Ao reabrir um rascunho PAPER, o assistente abre a etapa de acordo com o servidor: draftStep 1 abre a etapa 2, 2 abre a etapa 3, 3 abre a etapa 4, e um bot VALIDATED abre a Revisão; "Voltar" nunca grava.'
    category: calculation
    applies_to: BotWizard
    trigger: carga do rascunho e "Voltar"
    logic: 'SE o estado é VALIDATED ENTÃO etapa 5; SENÃO etapa = min(max(draftStep, 1), 3) + 1; SE "Voltar" ENTÃO a etapa anterior abre com os dados da tela. Consequência conhecida do remapeamento da Q1 (revisão 1, R-06 c) - o saldo digitado na Etapa 3 só é gravado pelo wizard-next-3; recarregar nas Etapas 3 ou 4 antes disso reabre pelo draftStep gravado e mostra o saldo gravado (ou o padrão de 1.000), não o digitado'
    violation: 'o BotWizard.test.tsx (casos da reabertura por draftStep e do saldo não gravado ao recarregar) reprova'
    source: FR13, Q1
  - id: BR2.12
    statement: 'O "Nome do bot" aceita de 1 a 60 caracteres depois de aparado, na tela e no servidor, como hoje.'
    category: validation
    applies_to: BotCreate
    trigger: "Criar rascunho"
    logic: 'SE o nome aparado tem 0 ou mais de 60 caracteres ENTÃO o erro "Informe um nome de 1 a 60 caracteres." fica ao lado do campo e nada é criado'
    violation: 'o BotCreate.test.tsx reprova'
    source: FR13.2, AC3.1.4
  - id: BR2.13
    statement: 'A entrada /bots/new?chain=&mint= (C6) continua: abre a etapa 1 com Simulado e "Escolher tokens", cada abertura começa um rascunho novo sem mudar os que existem, nenhum bot é criado antes de "Criar rascunho", e a origem guardada sem sessão continua a de botCreateOrigin.'
    category: constraint
    applies_to: BotCreate, botCreateOrigin, useRequireSession
    trigger: o link do detalhe do token
    logic: 'SE o endereço traz chain e mint ENTÃO o modo é Simulado, o tipo é TOKENS e o token chega à etapa 2; com o REAL desligado o cartão Real aparece indisponível, como hoje'
    violation: 'o bot-create-origin.test.tsx e o spec da fatia (link do detalhe) reprovam'
    source: C6, AC2.2.1, AC2.2.2, AC2.2.3

  # BR3 — Assistente do bot REAL
  - id: BR3.1
    statement: 'O bot REAL mantém as páginas e o aceite de hoje (Q4, A): a lista "Etapas" do REAL é 1 Estratégia, 2 Seleção de tokens, 3 Limites REAL da conta, 4 Revisão e 5 Início; a etapa 2 é a mesma do PAPER (wizard-next-1 grava o passo 1); a etapa 3 é o RealBotLimitsStep de hoje (grava o passo 2); a etapa 4 é a Revisão de hoje, com o aceite "Entendo que o bot escolhe sozinho os tokens que compra com o meu SOL" quando o tipo é DISCOVERY e wizard-next-3 desabilitado até o aceite (grava o passo 3 com realDiscoveryAccepted); a etapa 5 tem wizard-start "Iniciar bot real". Nenhuma regra do REAL muda, e os textos do REAL continuam os de hoje.'
    category: constraint
    applies_to: BotWizard, RealBotLimitsStep, RealDiscoveryAcceptance, RealConfirmDialog
    trigger: assistente de um bot REAL
    logic: 'SE o bot é REAL ENTÃO as páginas e as gravações são as de hoje, só com o h2 "Etapa 2 de 5: Seleção de tokens", "Etapa 3 de 5: Limites REAL da conta", "Etapa 4 de 5: Revisão" e "Etapa 5 de 5: Início" e com a lista "Etapas" do REAL; ao reabrir, a etapa segue a regra de hoje (VALIDATED abre a etapa 5, SENÃO min(max(draftStep, 1), 3) + 1); o aceite da descoberta REAL continua obrigatório antes do passo 3'
    violation: 'os specs zz-real-discovery e zz-paper-real-unico reprovam'
    source: FR13, FR13.1, AC3.1.2, Q4
  - id: BR3.2
    statement: 'Nenhum valor do REAL é formatado fora de features/real/money.ts, e nenhum caminho novo assina, envia ou prepara transação; o REAL continua desligado por padrão.'
    category: constraint
    applies_to: todas as telas desta Unit
    trigger: qualquer valor ou ação do REAL
    logic: 'SE um valor é do REAL ENTÃO ele vem formatado por money.ts; nenhuma tela desta Unit chama rota nova do REAL'
    violation: 'real-lint.test.ts e lint-rules.test.ts reprovam'
    source: NFR13, NFR15, AC1.6.11, AC1.6.13

  # BR4 — Detalhe do bot (W7, WebBot)
  - id: BR4.1
    statement: 'O h1 é o nome do bot, com o selo do modo dentro do h1 (bot-mode-badge), "Bots PAPER" enquanto carrega e no "não encontrado", como a U1 deixou; o "não encontrado" mantém os textos de hoje, inclusive "Voltar para Meus bots" e "Ver meus bots".'
    category: constraint
    applies_to: BotDetail, BotNotFound
    trigger: abertura de /bots/<id>
    logic: 'SE o bot carrega ENTÃO o título é o nome; SE não existe ENTÃO o título é "Bots PAPER" e o texto é o de hoje'
    violation: 'os specs zz-bot-deletion e zz-paper-real-unico (bot-not-found, bot-title) reprovam'
    source: FR14, AC3.1.5, AC1.6.3, Q15
  - id: BR4.2
    statement: 'A seção "Estado do bot" (aria-label do catálogo) mostra o selo do estado com o texto exato de hoje (bot-state), os motivos (bot-reasons) e a volta (bot-restart), a linha da seleção e do ciclo e os botões de comando de hoje (Pausar, Retomar, Encerrar, Excluir, com os data-testid bot-<comando> e bot-delete); um bot VALIDATED mantém "Retomar" para o assistente (bot-open-wizard).'
    category: constraint
    applies_to: BotDetail
    trigger: bot carregado
    logic: 'SE o bot tem estado ENTÃO o selo vem antes da linha da seleção; os comandos aparecem pelas regras de hoje de cada estado'
    violation: 'os specs u5-bots-decision, u9-dashboard e zz-bot-deletion reprovam'
    source: FR14, AC3.1.5
  - id: BR4.3
    statement: 'A linha abaixo do estado mostra o rótulo do tipo de seleção do bot e "ciclo a cada 5 min", os dois do catálogo; num rascunho sem seleção gravada, só o tipo.'
    category: constraint
    applies_to: BotDetail
    trigger: bot carregado
    logic: 'SE o tipo é DISCOVERY, CUSTOM_RULES ou TOKENS ENTÃO a linha diz "<rótulo> · ciclo a cada 5 min"; o intervalo é o do slot fixo do servidor (5 minutos), não um dado lido'
    violation: 'o BotDetail.test.tsx (caso novo) reprova'
    source: FR14, Q16
  - id: BR4.4
    statement: 'Logo abaixo da seção "Estado do bot" ficam os cartões de resumo (Q7 e Q18, A). Num bot PAPER, quatro - "Saldo virtual" (o saldo virtual definido no assistente, virtualBalance do bot lido por getBot, em US$, sem cálculo novo); "P&L" (o total "desde o início" do bloco de P&L do bot, que BotDetail já lê em fetchBotPnl, em US$, com sinal); "Posições abertas" (o número de linhas abertas do relatório getPnl do bot, que BotDetail já lê para o aviso de pausa); e "Ordens PAPER" (o campo total de PaperTradePage, número de todas as ordens do bot, nunca o tamanho da página). Num bot REAL, um só - "P&L" (o total do bot em SOL, formatado só por money.ts); o cartão "Posições abertas" do REAL não existe, porque a tela não tem fonte para ele sem leitura nova do REAL (Q18, A, desvio nº 32). Nenhum cartão soma modos.'
    category: calculation
    applies_to: BotDetail, um componente BotSummaryCards, TradesPanel
    trigger: bot carregado e cada leitura de P&L, posições e ordens
    logic: 'Fonte das posições do PAPER (correção da revisão 1, R-02) - o catch que hoje faz setPositions([]) na falha de getPnl passa a guardar um estado de carga (carregando, erro, pronto); falha nunca vira 0 posições. SE a leitura carrega ENTÃO o cartão mostra o status de carregando; SE falha ENTÃO o cartão mostra a mensagem de indisponível do catálogo com "Tentar de novo", que repete só essa leitura; SE fica pronta ENTÃO o número; o aviso de pausa com posições (bot-paused-positions) só aparece com o estado pronto e pelo menos uma posição. Fonte das ordens - a leitura listBotTrades(botId, limit 1) que o TradesPanel já faz sobe para o BotDetail, uma só por carga do bot; o cartão usa page.total, e o TradesPanel decide mostrar o BotTradesTable por page.total maior que 0 (hoje page.items.length maior que 0, o mesmo resultado); a falha dessa leitura mostra erro no cartão com "Tentar de novo" e mantém a regra de hoje do TradesPanel (na falha, mostra a tabela, que tem o próprio erro). SE o P&L é desconhecido ENTÃO "desconhecido (motivo)", nunca zero; num rascunho sem saldo gravado, o cartão "Saldo virtual" mostra "—"; os valores ficam na fonte Mono 500'
    violation: 'o BotDetail.test.tsx reprova nos casos novos - quatro cartões do PAPER; só o cartão P&L no REAL, sem "Posições abertas"; falha de getPnl mostra erro e não 0; carregando; Tentar de novo repete só a leitura; Ordens PAPER usa total e não o tamanho da página (total 120 com 1 item na página mostra 120)'
    source: FR14, AC3.1.5, Q7, Q18, desvio nº 25, desvio nº 32
  - id: BR4.8
    statement: 'Ordem do detalhe (Q7, A; revisão 1, R-05) - a seção "Estado do bot" com o selo, os motivos, a volta, a linha "<tipo> · ciclo a cada 5 min", a linha do modo de hoje (bot-mode-line, texto sem mudança, "Modo: <Simulado ou Real> · não pode ser trocado"), os comandos (inclusive "Editar limites" e "Editar seleção"), o aviso de comando (bot-notice) e o aviso de pausa com posições (bot-paused-positions); os cartões; "Filtros em uso" e "Tokens do último ciclo" lado a lado a partir de 1280 px, cada um com o próprio h2; e as partes result, limits e activity de hoje, com os cartões de parte (DetailPartCard) e os h2 de hoje (bot-part-result, bot-part-limits, bot-part-activity): o P&L do bot com o aviso do simulado (bot-pnl-disclaimer) e as linhas do P&L REAL, "Limites em uso" com o uso do dia, as ordens (com a coluna "Origem"), as recusas e as decisões. Saem os atalhos (bot-shortcuts, DetailShortcuts) e os cartões de parte summary e filters, cujo conteúdo passa à seção "Estado do bot" e às duas seções da prancheta. As partes a mais são o desvio nº 25.'
    category: constraint
    applies_to: BotDetail, DetailShortcuts, BotFilterPanel, LastCycleTokens, botMessages.detailParts
    trigger: bot carregado
    logic: 'SE o bot carrega ENTÃO a ordem é a acima; bot-mode-line, bot-notice e bot-paused-positions mantêm o texto, o papel e o data-testid de hoje; nenhuma parte some, só o nav de atalhos e os dois cartões de parte cujo conteúdo foi realocado'
    violation: 'os specs zz-paper-real-unico (bot-mode-line, bot-pnl-disclaimer, coluna Origem), u5-bots-decision (bot-mode-line), zz-u2-screen-width e o BotDetail.test.tsx reprovam'
    source: FR14, AC3.1.5, Q7, desvio nº 25
  - id: BR4.5
    statement: 'A seção "Filtros em uso" (h2) mostra a versão do filtro padrão (bot-filter-default-version) e a lista das regras em texto, como hoje, no lugar da prancheta.'
    category: constraint
    applies_to: BotFilterPanel
    trigger: bot carregado
    logic: 'SE o bot usa o filtro padrão ENTÃO a linha "Filtro padrão, versão N" vem antes da lista; SE usa minhas regras ou tokens ENTÃO o conteúdo de hoje fica'
    violation: 'os specs zz-discovery-paper e zz-real-discovery reprovam'
    source: FR14, AC3.1.5
  - id: BR4.6
    statement: '"Tokens do último ciclo" (h2) fica sem a coluna "Decisão" (desvio nº 12), dentro da região rolável de hoje, com o horário do ciclo, e mantém as seis colunas de hoje (Token e os cinco campos do filtro, com os cabeçalhos de hoje), para a prova de que a descoberta nunca escolhe token com campo unknown não enfraquecer (Q7, A, parte do desvio nº 25); a frase "no máximo 10 por ciclo, nunca com dado desconhecido" só aparece num bot de descoberta automática, porque só ali ela é regra testada; os estados de hoje (procurando, ciclo vazio, só saídas, erro) ficam.'
    category: constraint
    applies_to: LastCycleTokens
    trigger: bot fora de rascunho
    logic: 'SE o tipo é DISCOVERY ENTÃO a linha diz "Ciclo das HH:MM · no máximo 10 por ciclo, nunca com dado desconhecido"; SENÃO só "Ciclo das HH:MM"; nenhum campo ausente vira zero'
    violation: 'o LastCycleTokens.test.tsx e o zz-discovery-paper reprovam'
    source: FR14, AC3.1.5, desvio nº 12, desvio nº 25
  - id: BR4.7
    statement: 'Os diálogos e avisos do detalhe (encerrar, excluir, apagar rascunho, vender e encerrar do REAL, editar seleção, editar limites, dado atrasado, pausa com posições) mantêm os textos, os papéis e os data-testid de hoje.'
    category: constraint
    applies_to: BotDetail e os seus diálogos
    trigger: cada diálogo ou aviso
    logic: 'SE um diálogo abre ENTÃO o nome acessível e os botões são os de hoje'
    violation: 'os specs zz-bot-deletion e zz-real-close-delete reprovam'
    source: FR2, AC1.6.3

  # BR5 — P&L (W8, WebPnl)
  - id: BR5.1
    statement: 'O h1 é "P&L PAPER", entregue à moldura com o id e o data-testid pnl-title e com titleFocusable, como hoje (desvio nº 5).'
    category: constraint
    applies_to: PnlScreen, modeMessages.title
    trigger: abertura de /pnl
    logic: 'SE o P&L abre ENTÃO o único h1 diz "P&L PAPER"'
    violation: 'os specs u7-ledger-pnl e zz-paper-real-unico (pnl-title, ajustados de /^Resultado/) reprovam'
    source: FR15, AC3.2.1
  - id: BR5.2
    statement: 'A tela tem dois blocos, PAPER e REAL, cada um com h2 e selo próprios, cada um só com o próprio modo e a própria unidade (US$ e SOL, o REAL só por money.ts); nenhum total, linha ou texto soma os dois, e o aviso do simulado fica no bloco PAPER (pnl-block-PAPER-disclaimer).'
    category: constraint
    applies_to: PnlScreen, PnlModeBlock
    trigger: abertura de /pnl e cada troca de período
    logic: 'SE os blocos aparecem ENTÃO pnl-modes não contém "total geral" nem soma, o bloco PAPER não contém SOL e o REAL não contém US$'
    violation: 'o zz-paper-real-unico, o PnlModeBlock.test.tsx e o NeverSumModesArchitectureTest reprovam'
    source: FR15, AC3.2.1, AC3.2.2, C-11
  - id: BR5.3
    statement: 'O grupo "Período" fica em cima, valendo para os dois blocos, com os rádios nativos de hoje (pnl-period-*) no visual do segmento da prancheta, na ordem Hoje, 7 dias, 30 dias, Tudo e Intervalo; "Tudo" é o rótulo novo do valor ALL (antes "Desde o início"); os valores (ALL, TODAY, LAST_7, LAST_30, RANGE), os endereços (hoje, 7d, 30d e o intervalo) e os campos de data do Intervalo são os de hoje (Q8, A). O Intervalo é parte do desvio nº 26.'
    category: constraint
    applies_to: PeriodSelector, periodText.options
    trigger: troca de período
    logic: 'SE a pessoa escolhe um período ENTÃO os dois blocos leem o mesmo período, como hoje; o grupo é fieldset com legend; a linha do período dentro de cada bloco continua com o texto de hoje ("desde o início" para ALL)'
    violation: 'o spec zz-paper-real-unico (check em pnl-period-LAST_7 e pnl-period-TODAY) e o PeriodSelector.test.tsx reprovam'
    source: FR15, AC1.6.8
  - id: BR5.4
    statement: 'O bloco PAPER segue a prancheta (Q8, A): h2 de hoje ("Simulado, em dólares") com o selo PAPER; os cartões Realizado, Não realizado e "Total do período" do bloco que a tela já lê, mais o quarto cartão "Taxas" (BR5.6, desvio nº 31); a seção "P&L por bot" (h2) com o aviso "Simulado: não é dinheiro real." e a tabela Bot, Realizado, Não realizado e Total das linhas por bot de hoje (o estado do bot, inclusive "excluído", em texto na célula Bot, e os data-testid pnl-block-PAPER-bot-*); logo abaixo, "Ver por token" de hoje (pnl-paper-section); por fim, a seção "Ledger e conciliação" (h2) com o estado da reconciliação de hoje ("Reconciliado às HH:MM", reconciliation-ok) e a lista do ledger de hoje (ledger). O aviso do simulado de hoje (pnl-block-PAPER-disclaimer) fica. "Ver por token" e os textos de hoje que a prancheta não tem são parte do desvio nº 26.'
    category: constraint
    applies_to: PnlScreen, PnlModeBlock (PAPER), ReconciliationPanel, LedgerList
    trigger: abertura de /pnl e cada troca de período
    logic: 'SE o bloco PAPER carrega ENTÃO a ordem é cartões, "P&L por bot", "Ver por token" e "Ledger e conciliação"; os valores ficam em US$, na fonte Mono 500, com sinal em texto além da cor; SE o bloco falha ENTÃO o erro de hoje com "Tentar de novo" só nele'
    violation: 'os specs u7-ledger-pnl e zz-paper-real-unico e o PnlModeBlock.test.tsx reprovam'
    source: FR15, AC3.2.1, Q8, desvio nº 26
  - id: BR5.6
    statement: 'O quarto cartão do bloco PAPER na tela de P&L é "Taxas" (rótulo do catálogo), com as taxas do período que o bloco já traz (fees do PaperModeBlock), em US$, no lugar do "Ordens PAPER" da prancheta, porque nenhuma leitura da tela traz o número de ordens do período (Q17, A, desvio nº 31). Sem leitura nem cálculo novo; o cartão completa a conta Realizado + Não realizado − Taxas = Total.'
    category: constraint
    applies_to: PnlModeBlock (PAPER), modeMessages.PAPER.fees
    trigger: abertura de /pnl e cada troca de período
    logic: 'SE o bloco PAPER carrega ENTÃO o cartão mostra as taxas em US$, na fonte Mono 500; SE o valor não chega ou não é um decimal válido ENTÃO "desconhecido", nunca zero; SE o bloco está carregando ou com erro ENTÃO o cartão segue o estado do bloco; a linha separada das taxas de BR5.4 deixa de existir, porque o cartão a substitui'
    violation: 'o PnlModeBlock.test.tsx (caso novo do cartão "Taxas", com "desconhecido") e os testes de separação dos modos reprovam'
    source: FR15, AC3.2.1, AC1.6.2, Q17, desvio nº 31
  - id: BR5.7
    statement: 'O bloco REAL vem depois do PAPER (Q8, A): h2 de hoje ("Real, em SOL") com o selo REAL; os cartões Realizado, Não realizado e "Total do período", sem "Ordens PAPER"; a linha de taxas de hoje (text.REAL.fees, com o valor negativo), no lugar de hoje, para o total, que é o realizado bruto menos as taxas, fechar com os cartões (Q20, A, desvio nº 33); a tabela por bot em SOL com a linha "Sem bot" e as linhas rateadas de hoje; todos os valores formatados só por features/real/money.ts. As linhas "Sem bot" e rateadas são parte do desvio nº 26.'
    category: constraint
    applies_to: PnlModeBlock (REAL), BotPnlLines, ProratedLines, PnlDeletedRow
    trigger: abertura de /pnl e cada troca de período
    logic: 'SE o bloco REAL carrega ENTÃO nenhum texto dele contém US$ e nenhum total o soma ao PAPER; SE não há bots reais ENTÃO o vazio de hoje ("Sem bots reais.")'
    violation: 'o zz-paper-real-unico (pnl-block-REAL-*, Sem bot, rateadas) e o NeverSumModesArchitectureTest reprovam'
    source: FR15, AC3.2.1, AC3.2.2, Q8, Q20, desvio nº 26, desvio nº 33
  - id: BR5.8
    statement: 'A comparação entre um bot PAPER e um bot REAL (ComparisonView, compare-*) fica no fim da tela, como hoje, sem total nem diferença (desvio nº 26); "Comparar com o período anterior" da prancheta não entra (Q9, A, desvio nº 27).'
    category: constraint
    applies_to: PnlScreen, ComparisonView
    trigger: abertura de /pnl
    logic: 'SE a tela abre ENTÃO não há caixa "Comparar com o período anterior" nem segunda leitura do período anterior; a comparação entre bots segue os selects nativos de hoje (compare-paper-select, compare-real-select)'
    violation: 'o zz-paper-real-unico (compare-*) reprova; uma regra de P&L nova entra sem decisão'
    source: FR15, AC3.2.2, Q8, Q9, desvio nº 26, desvio nº 27
  - id: BR5.5
    statement: 'Um valor sem preço confiável aparece como "desconhecido" com o motivo (sem preço, preço desatualizado, sem liquidez), nunca como zero, e o dado parcial mantém o aviso de hoje.'
    category: calculation
    applies_to: PnlModeBlock, PnlScreen, SignedValue
    trigger: resposta do P&L com valor desconhecido
    logic: 'SE amount.status é UNKNOWN ENTÃO a célula diz "desconhecido (<motivo>)"; o total que depende dele também diz "desconhecido"'
    violation: 'os testes de unknown nunca zero e o PnlModeBlockVariants.test.tsx reprovam'
    source: AC3.2.2, C-05

  # BR6 — Conta (W9, WebConta)
  - id: BR6.1
    statement: 'A conta tem o h1 "Conta" e as seções "Seus dados" e "Pedidos sobre os seus dados (LGPD)", cada uma com h2, na ordem da prancheta.'
    category: constraint
    applies_to: AccountScreen, DataRequestsSection, dataRequestMessages.title
    trigger: abertura de /conta
    logic: 'SE a conta carrega ENTÃO "Seus dados" vem antes de "Pedidos sobre os seus dados (LGPD)"'
    violation: 'o AccountScreen.test.tsx e o DataRequests.test.tsx reprovam'
    source: FR16, AC3.3.1
  - id: BR6.2
    statement: '"Conta criada em" não aparece (desvio nº 11), e a linha "Modo REAL: indisponível no beta" (account-real-mode) sai; a conta continua sem nenhuma ação do REAL.'
    category: constraint
    applies_to: AccountScreen
    trigger: conta carregada
    logic: 'SE a conta carrega ENTÃO account-real-mode não existe e nenhum botão com "real" no nome aparece'
    violation: 'o spec u3-identity-access (ajustado para conferir a ausência) reprova'
    source: FR16, AC3.3.1, desvio nº 11
  - id: BR6.3
    statement: '"Seus dados" (Q10, A) é um cartão com a lista account-details nesta ordem: Carteira (account-wallet), "Termos aceitos" com a versão e a data do aceite (account-terms-version, account-terms-accepted-at) e o botão de hoje que mostra o texto aceito dos termos e do aviso de risco (account-terms-toggle), os links Termos de uso e Política de privacidade, o painel "Situação dos termos" de hoje (terms-status-*) e, no fim, o provedor (account-provider) e o fim da sessão (account-session). Provedor, sessão, o texto aceito e a situação dos termos são o desvio nº 28.'
    category: constraint
    applies_to: AccountScreen, TermsStatusPanel
    trigger: conta carregada
    logic: 'SE a conta tem aceite ENTÃO "Termos aceitos" diz a versão e a data; SE não tem ENTÃO o texto de hoje (account-no-terms); nenhum texto legal muda'
    violation: 'o AccountScreen.test.tsx, o components.test.tsx e o spec reacceptance (terms-status-accepted) reprovam'
    source: FR16, AC3.3.1, Q10, desvio nº 28
  - id: BR6.5
    statement: 'Na seção "Pedidos sobre os seus dados (LGPD)" (Q10, A), os rótulos e os tipos seguem a prancheta: "Tipo de pedido" com Acesso, Correção, Exclusão e Outro (os mesmos valores ACCESS, CORRECTION, DELETION e OTHER), "Texto do pedido" e o botão "Fazer um pedido"; a abertura com o prazo ("Respondemos em até 15 dias corridos.") e a ajuda "Não inclua frase secreta, chave privada nem senha." ficam, como parte do desvio nº 28.'
    category: constraint
    applies_to: dataRequestMessages, DataRequestForm, DataRequestList
    trigger: abertura da seção
    logic: 'SE a pessoa escolhe um tipo ENTÃO o valor enviado é o de hoje; os rótulos novos valem também na lista e no detalhe dos pedidos; nenhum compromisso de prazo nem aviso de segurança sai'
    violation: 'o DataRequests.test.tsx e o spec data-requests (selectOption em data-request-type) reprovam'
    source: FR16, AC3.3.1, Q10, desvio nº 28
  - id: BR6.4
    statement: 'Os pedidos LGPD mantêm o comportamento, os campos nativos, o limite de 1.000 caracteres, as mensagens de resultado e os data-testid de hoje (data-request-*), lidos pelo spec data-requests.'
    category: constraint
    applies_to: DataRequestsSection, DataRequestForm, DataRequestList
    trigger: um pedido
    logic: 'SE a pessoa envia um pedido ENTÃO o fluxo é o de hoje; só o visual e os rótulos decididos na Q10 mudam'
    violation: 'o spec data-requests reprova'
    source: FR16, AC3.3.1, NFR1

  # BR7 — Convite e novo aceite (W10 a W12)
  - id: BR7.1
    statement: 'O convite tem o cabeçalho com a marca "MemeTrade" (desvio nº 7) e "Tema escuro", o h1 "Entrar com convite" e, com código válido, o h2 "Você foi convidado"; os rótulos de endereço da prancheta não aparecem.'
    category: constraint
    applies_to: InviteScreen, Logo (name)
    trigger: abertura de /convite e /convite/<código>
    logic: 'SE o código é válido ENTÃO o h2 "Você foi convidado" abre a parte dos documentos; o Logo recebe o nome "MemeTrade"'
    violation: 'o InviteScreen.test.tsx e a comparação lado a lado reprovam'
    source: FR17, AC3.3.2, desvio nº 7, Q13
  - id: BR7.2
    statement: 'O convite e o novo aceite mantêm as duas caixas de hoje, a dos termos e a do aviso de risco (desvios nº 13 e nº 14), com os rótulos, a ordem e o motivo do botão desabilitado de hoje ("Marque os dois aceites…", "Marque as duas caixas para continuar.").'
    category: constraint
    applies_to: TermsConsentBoxes, InviteScreen, ReacceptanceScreen
    trigger: abertura da parte de aceite
    logic: 'SE as duas caixas não estão marcadas ENTÃO "Conectar …" e "Aceitar e continuar" ficam desabilitados com o motivo de hoje'
    violation: 'os specs u3-identity-access e reacceptance reprovam'
    source: FR17, AC3.3.2, desvios nº 13 e nº 14
  - id: BR7.3
    statement: 'No convite (Q11, A), o estado sem código traz abaixo do h1 a frase da prancheta "O beta é só por convite. Cole o código que você recebeu."; o estado com código traz a validade com a frase da prancheta ("Convite válido até <data>. Leia os documentos e conecte a sua carteira para criar a conta.", invite-valid-until), a lista dos links Termos de uso e Política de privacidade com a versão de cada um (a da política só quando a API a traz) e, abaixo dela, o texto dos termos e o do aviso de risco por extenso, como hoje (invite-terms, invite-risk), antes das duas caixas; "Nunca pedimos sua frase secreta nem sua chave privada." vai para o fim do cartão. O texto por extenso é o desvio nº 29; nenhum texto legal muda de sentido.'
    category: constraint
    applies_to: InviteScreen, messages.invite
    trigger: abertura de /convite e /convite/<código>
    logic: 'SE o código é válido ENTÃO a ordem é h2, validade, links com a versão, texto dos termos, aviso de risco, caixas e "Conectar <carteira>"; o aceite continua sobre o texto mostrado na tela'
    violation: 'o InviteScreen.test.tsx e o spec u3-identity-access reprovam'
    source: FR17, AC3.3.2, C-16, C-23, Q11, desvio nº 29
  - id: BR7.5
    statement: 'No novo aceite (Q12, A), a abertura passa ao texto da prancheta ("Os documentos mudaram. Leia o resumo da versão vigente e aceite para continuar usando o app."); os links passam a "Ler os termos de uso completos" e "Ler a política de privacidade completa", com "(abre em outra aba)" só para leitores de tela; a nota dos bots PAPER (reacceptance-bots-note) e a linha "Versão …" (reacceptance-version) ficam, como desvio nº 30.'
    category: constraint
    applies_to: ReacceptanceScreen, LegalSummary, reacceptanceMessages
    trigger: abertura de /novo-aceite
    logic: 'SE a tela abre ENTÃO o nome acessível de cada link inclui "(abre em outra aba)" e o texto visível é o da prancheta; os textos dos documentos vêm da API e não mudam'
    violation: 'o spec reacceptance e o components.test.tsx reprovam'
    source: FR17, AC3.3.2, Q12, desvio nº 30
  - id: BR7.4
    statement: 'O novo aceite tem o cabeçalho com a marca "MemeTrade Analytics" e "Tema escuro", o h1 "Novo aceite dos termos" (reacceptance-title), a região "Resumo da versão vigente" com os dois resumos em artigos com h2, cada um com o link do documento completo, e o formulário com as caixas e "Aceitar e continuar"; os tópicos dos resumos vêm da API, e os da prancheta são exemplo.'
    category: constraint
    applies_to: ReacceptanceScreen, LegalSummary
    trigger: abertura de /novo-aceite
    logic: 'SE os documentos carregam ENTÃO cada resumo fica no seu artigo; SE um resumo falta ENTÃO o texto de hoje ("Esta versão não tem resumo…") fica'
    violation: 'o spec reacceptance e o components.test.tsx reprovam'
    source: FR17, AC3.3.2, FR1.2

  # BR8 — Termos de uso e Política de privacidade do web (W13, W14)
  - id: BR8.1
    statement: 'As duas páginas públicas têm o cabeçalho da prancheta (marca "MemeTrade Analytics", "Tema escuro" e "Entrar"), o índice "Nesta página", o h1, a linha "Versão N · vigente desde …" (legal-version) e as seções, e o rodapé legal; o texto legal vem da API e não muda.'
    category: constraint
    applies_to: LegalPage, LegalDocument
    trigger: abertura de /termos e /privacidade
    logic: 'SE o documento carrega ENTÃO o texto é o da API, como texto e nunca como HTML; as partes de hoje (aviso do PAPER, retenção, encarregado, pedidos, histórico, versão antiga, versão não encontrada) ficam'
    violation: 'o spec legal-documents e o LegalDocument.test.tsx reprovam'
    source: FR18, AC3.3.3
  - id: BR8.2
    statement: 'A partir de 1280 px, o índice "Nesta página" fica na coluna da esquerda pela grade, sem mudar a ordem do HTML (o h1 continua o primeiro conteúdo do main); entre 768 e 1280 px fica acima das seções; abaixo de 768 px o botão "Mostrar o índice" de hoje continua.'
    category: constraint
    applies_to: LegalDocument (TableOfContents)
    trigger: largura da janela
    logic: 'SE a largura é de 1280 px ou mais ENTÃO o nav ocupa a primeira coluna e o texto a segunda; cada link do índice continua levando o foco ao h2 da seção'
    violation: 'o LegalLayout.test.tsx e os specs de 320 e 360 px reprovam'
    source: FR18, AC3.3.3, Q14

  # BR9 — Régua comum e provas da parte (US1.6)
  - id: BR9.1
    statement: 'Os textos e rótulos que specs e testes Jest leem mudam junto com o catálogo; cada ajuste confere o mesmo comportamento, nunca apaga caso, não baixa a cobertura e é listado no resumo da Unit; data-testid, data-status, data-state, data-deleted, os id procurados, os papéis e a estrutura (um h1 por tela, tabelas com tbody, tr e td, diálogos com nome, columnheader, listitem) ficam.'
    category: policy
    applies_to: specs do verify.sh e testes Jest das telas desta Unit
    trigger: cada mudança de texto ou de layout
    logic: 'SE um teste lê um texto que muda ENTÃO o teste muda no mesmo commit e entra na tabela "Casos afetados"; SE um teste lê um elemento que sai por decisão do fundador ENTÃO o caso passa a conferir a ausência ou o lugar novo, sem sair'
    violation: 'a contagem de casos ou a revisão do fundador reprova'
    source: NFR1, AC1.6.4, AC3.1.1, AC3.1.5, AC3.2.1, AC3.3.1, AC3.3.2, AC3.3.3
  - id: BR9.2
    statement: 'No fim da parte, os casos do verify.sh, contados com playwright test --list sobre as pastas dele, são pelo menos 111 (a referência depois da U2), sem nenhum caso da base apagado; o Jest do apps/web fica com pelo menos 80% de linhas, com os componentes de src/components/ui contando.'
    category: policy
    applies_to: o resumo da Unit
    trigger: fim da parte
    logic: 'SE a contagem fica abaixo de 111 ou um caso some ENTÃO a parte não fecha'
    violation: 'a parte não fecha'
    source: NFR1.1, NFR2, AC1.6.4, AC1.6.5
  - id: BR9.3
    statement: 'Nenhuma tela desta Unit usa style nem gera o atributo style, nenhum <style> entra sem o nonce, a CSP não muda, nenhum pacote de produção entra, todo texto de interface (inclusive aria-label) vem dos catálogos que a varredura de termos proibidos lê, e real-lint.test.ts, lint-rules.test.ts e guest-bundle-test.mjs ficam verdes e sem mudança.'
    category: constraint
    applies_to: apps/web/src/features/bots, pnl, account, auth, reacceptance, legal, data-requests
    trigger: cada commit
    logic: 'SE um texto novo entra ENTÃO ele vai ao catálogo da feature; SE uma cor é calculada ENTÃO vira classe ou atributo data-*'
    violation: 'o ESLint, o prohibited-terms.test.ts, os testes de guarda e a CSP no navegador reprovam'
    source: NFR12, NFR13, NFR14, NFR15, AC1.6.10, AC1.6.11, AC1.6.12, AC1.6.13
  - id: BR9.4
    statement: 'Uma diferença nova, fora da lista fechada, volta ao fundador antes do código. Pelas respostas das Q6 a Q12 (A, 2026-12-14), a lista fechada ganha os desvios nº 24 (lista de bots, Q6), nº 25 (detalhe do bot, Q7), nº 26 (P&L, Q8), nº 27 (sem "Comparar com o período anterior", Q9), nº 28 (conta, Q10), nº 29 (convite com o texto por extenso, Q11) e nº 30 (novo aceite, Q12), e a Q5 (A) troca a restrição "No servidor, só a busca do FR7". Pela Q17 (A, 2026-12-14), a lista ganha também o desvio nº 31 (cartão "Taxas" no lugar de "Ordens PAPER" na tela de P&L); pela Q18 (A), o nº 32 (sem o cartão "Posições abertas" no detalhe do bot REAL); e pela Q20 (A), o nº 33 (a linha de taxas do bloco REAL fica). A Q19 (A) não abre desvio: o selectionKind não aciona o portão de carga (BR1.9).'
    category: policy
    applies_to: o plano da geração de código, a lista fechada de desvios e o resumo da Unit
    trigger: cada diferença encontrada
    logic: 'SE uma diferença não está na lista ENTÃO ela vira pergunta; SE a resposta aceita a diferença ENTÃO ela entra na lista com o próximo número livre (hoje, nº 34) e na comparação do fim do intent'
    violation: 'a comparação lado a lado do fim do intent encontra diferença sem decisão'
    source: FR1.4, FR1.5, AC1.6.1, AC1.6.2
  - id: BR9.5
    statement: 'Os estados que o canvas não desenha (carregando, vazio, erro, não encontrado, avisos, o menu em painel e o aviso de 360 px) mantêm os textos e a estrutura de hoje, com os cartões, as tabelas e os avisos de Estilo, nos dois temas; nenhum estado novo é inventado.'
    category: constraint
    applies_to: todas as telas desta Unit
    trigger: qualquer estado sem prancheta
    logic: 'SE o estado não está numa prancheta ENTÃO o texto de hoje fica e só o visual muda'
    violation: 'um spec ou teste Jest de estado reprova'
    source: FR2, AC1.6.3
  - id: BR9.6
    statement: 'Toda ação funciona só pelo teclado, com foco visível, rótulos visíveis, cor sempre com texto e grupos de campos em fieldset com legend; em 360 px a página não rola para o lado, e as tabelas rolam dentro de TableScroll; o contraste das duas paletas continua passando.'
    category: constraint
    applies_to: todas as telas desta Unit
    trigger: cada tela, nos dois temas
    logic: 'SE uma tabela é mais larga que a tela ENTÃO ela rola na própria região (role region, aria-label e tabIndex=0)'
    violation: 'os specs de 320 e 360 px (zz-u2-screen-width, zz-bot-deletion) e o teste de contraste reprovam'
    source: NFR9, NFR10, NFR11, AC1.6.7, AC1.6.8, AC1.6.9
  - id: BR9.7
    statement: 'O ponto de controle da parte é o run verde do ci do commit e a aprovação do fundador; o run do captures nos dois temas e a comparação lado a lado das pranchetas WebBots, WebBotNovo, WebBot, WebPnl, WebConta, WebConvite, WebNovoAceite e WebTermos acontecem uma vez só, no fim do intent (project.md, 2026-12-14).'
    category: policy
    applies_to: o resumo da Unit
    trigger: fim da parte
    logic: 'SE a parte fecha ENTÃO o resumo lista os ajustes de teste, a contagem de casos e os desvios aceitos, e a comparação fica para o fim do intent'
    violation: 'o ponto de controle não é aprovado'
    source: AC1.6.1, AC1.6.6, NFR4
```

## Casos afetados (BR9.1)

Cada caso abaixo continua existindo, com o mesmo título ou um título que diz o mesmo comportamento, e entra na lista do resumo da Unit. Os de ponta a ponta contam para a referência do `verify.sh` (111 ou mais). Pelas respostas das Q4 a Q12 (A), nenhuma conferência de ponta a ponta sai; as que mudam trocam o texto lido ou passam a conferir a ausência de um elemento que saiu por decisão do fundador.

| Arquivo e caso de hoje | O que muda na tela | Conferência equivalente depois da U3 | Regra |
|---|---|---|---|
| `e2e/u5-bots-decision/smoke.spec.ts` — criação, assistente, pausa e encerramento | h1 "Bots PAPER"; etapas novas | `bots-title` com "Bots PAPER"; depois de `wizard-next-1`, "Etapa 3 de 5: Saldo virtual"; a conferência de `wizard-limits-maxOrderSize` (100.000000) passa para depois de `wizard-next-2`, com "Etapa 4 de 5: Limites"; depois de `wizard-next-3`, "Etapa 5 de 5: Revisão" com `wizard-hypotheses`; a conferência de "Etapa 5 de 5: Início" passa a conferir `wizard-start` visível na Revisão; o resto sem mudança | BR1.1, BR2.2, BR2.8 a BR2.10 |
| `e2e/zz-discovery-paper/discovery-paper.spec.ts` — descoberta no PAPER | etapas novas; o detalhe ganha cartões e perde os atalhos | "Etapa 2 de 5: Seleção de tokens"; "Etapa 3 de 5: Saldo virtual"; os cliques na mesma ordem; a lista dos seis cabeçalhos de `bot-last-cycle-table` ("Token", "Liquidez (US$)", "Volume 24 h (US$)", "Holders (holders)", "Idade (minutos)", "Risco (de 0 a 100)") e as negações de "desconhecido" e "unknown" sem mudança (Q7, A); `bot-filter-default-version`, `bot-edit-selection-blocked` e `bot-last-cycle-empty` sem mudança | BR2.2, BR2.7, BR4.5, BR4.6 |
| `e2e/zz-paper-real-unico/paper-real-unico.spec.ts` — criação PAPER e REAL, lista, P&L, detalhe | etapa 1, ordem das etapas do PAPER, h1 da lista e do P&L | `bot-create-step` com "Etapa 1 de 5: Estratégia"; `bot-create-submit` com "Criar rascunho" no PAPER ("Continuar para a confirmação" no REAL, sem mudança); em `finishWizard`, `wizard-step` com "Etapa 2 de 5: Seleção de tokens" nos dois modos, e o ramo PAPER muda de ordem (revisão 1, R-04): depois de `wizard-next-1`, confere `wizard-balance` visível, clica `wizard-next-2`, confere `wizard-limits-maxOrderSize` visível e clica `wizard-next-3` (hoje confere os limites antes de `wizard-next-2`); o ramo REAL (`real-limits-values`, `wizard-balance` ausente, `real-limits-continue`, `wizard-next-3`, `wizard-start` "Iniciar bot real") sem mudança (Q4, A); `bots-title` com "Bots PAPER"; `bots-disclaimer` e os filtros por modo sem mudança (Q6, A); `pnl-title` com "P&L PAPER"; `pnl-block-*`, a ausência de "total geral", `pnl-period-*`, `compare-*`, "Sem bot" e as rateadas sem mudança (Q8, A); no detalhe, `bot-mode-line` ("Modo: Real"), a coluna "Origem" e `bot-pnl-disclaimer` sem mudança (Q7, A) | BR1.1, BR1.5, BR2.2, BR2.4, BR2.8, BR2.9, BR3.1, BR4.8, BR5.1 a BR5.4, BR5.7, BR5.8 |
| `e2e/zz-real-discovery/real-discovery.spec.ts` — descoberta no REAL | nenhuma que o spec leia | sem mudança (correção da revisão 1, R-04: o spec não lê `wizard-step`): `wizard-kind-DISCOVERY` marcado na Etapa 2 (a etapa 1 sem `mint` começa em "Descoberta automática" e o `kind` chega ao assistente), `wizard-filter-version`, `wizard-next-1`, o aviso REAL, `wizard-next-3` desabilitado até a caixa do aceite, "Iniciar bot real" e `bot-filter-default-version` ficam (Q4, A) | BR2.6, BR3.1, BR4.5 |
| `e2e/zz-bot-deletion/bot-deletion.spec.ts` — exclusão pela lista e pelo detalhe | nenhuma que o spec leia | sem mudança: o bot fica `VALIDATED` depois de `wizard-next-3` (Q1), "Excluir o bot <nome>" continua na linha (Q6, A, desvio nº 24), o diálogo, "Desfazer", "Apagar rascunho" e "Ver meus bots" (Q15) ficam | BR1.5, BR1.7, BR2.9, BR4.1 |
| `e2e/zz-u2-screen-width/screen-width.spec.ts` — "W7 /bots/[botId] does not scroll sideways at 360 px and shows its bar of shortcuts" | os atalhos das partes saem (Q7, A) | vira "W7 … does not scroll sideways at 360 px and shows the state section and the summary cards": a medida de 360 px sem mudança, `bot-shortcuts` com `toHaveCount(0)` e a seção "Estado do bot" (`bot-header`) e os cartões visíveis; os demais casos (W4, W8, W9 e o assistente pelo `wizard-step`) sem mudança | BR4.4, BR4.8, BR9.6 |
| `e2e/u9-dashboard/smoke.spec.ts` — criação pelo assistente | os cliques mudam de página por dentro | sem mudança: `wizard-kind-CUSTOM_RULES` na Etapa 2 e `wizard-next-1` a `wizard-start` na mesma ordem | BR2.7, BR2.9 |
| `e2e/u7-ledger-pnl/smoke.spec.ts` — P&L e ledger | h1; os blocos no layout da prancheta | `pnl-title` com "P&L PAPER" no lugar de `/^Resultado/`; `pnl-paper-section` ("Ver por token"), `pnl-empty`, `ledger` com "MODO PAPER (simulado)", o saldo inicial, a ausência de botões de editar e apagar e `reconciliation-ok` com "Reconciliado às HH:MM" sem mudança (Q8, A) | BR5.1, BR5.4 |
| `e2e/u3-identity-access/smoke.spec.ts` — convite, entrada e conta | a linha do REAL sai da conta | `account-real-mode` com `toHaveCount(0)` no lugar do texto; o botão com "real" no nome continua com contagem 0; `account-wallet`, `account-terms-version` e `invite-connect-reason` sem mudança | BR6.2, BR6.3, BR7.2 |
| `e2e/data-requests/smoke.spec.ts` — pedido LGPD pela conta | rótulos e tipos da prancheta | sem mudança: o spec escolhe o tipo pelo valor (`selectOption('OTHER')`) e lê `data-request-counter`, `data-request-created` e as linhas pelo `data-testid` | BR6.4, BR6.5 |
| `e2e/reacceptance/smoke.spec.ts` — novo aceite | abertura e links da prancheta | sem mudança: o h1, `reacceptance-version`, `reacceptance-accept-reason` e `terms-status-accepted` ficam (Q12, A) | BR7.2, BR7.4, BR7.5 |
| `BotScreens.test.tsx`, `BotList.test.tsx`, `BotListTable.test.tsx` | h1, ordem dos controles, coluna Seleção, sem o texto de abertura | o título esperado vira "Bots PAPER"; os cabeçalhos ganham "Seleção" entre Estado e P&L; casos novos para os três rótulos e o "desconhecido" sem `selectionKind`; o caso que lia o texto de abertura passa a conferir que ele não existe e que `bots-disclaimer` continua | BR1.1 a BR1.5 |
| API: `GuestOpenApiContractTest`, `U5OpenApiContractTest`, `U9OpenApiContractTest`, `BotSummaryModeTest` | campo opcional `selectionKind` no `BotSummary` | o `GuestOpenApiContractTest` ganha o caso novo, ao lado do que confere `deletionKind`: `selectionKind` nas propriedades do `BotSummary` e fora de `required`; o U5 e o U9 só continuam verdes; o `BotSummaryModeTest` ganha os casos dos três tipos e do rascunho novo (`DISCOVERY`); os tipos do web são gerados de novo e o `check:api` dos dois apps passa; o `U7ContractsTest` não lê o `BotSummary` e não muda | BR1.8 |
| `WizardSteps.test.tsx` — "step 2 opens with its progress as the h2…", "Continuar moves to Etapa 3 de 5…", "Voltar moves back…", "the review is Etapa 4 de 5 and the start Etapa 5 de 5", "shows Etapa 1 de 5: Modo e nome…" | h2 só para leitores de tela; foco no primeiro campo; etapas novas | cada caso confere o texto novo do h2 e o foco no primeiro campo da etapa (na Revisão, o h3); "the review is Etapa 4 de 5…" vira "the review is Etapa 5 de 5 and holds the start" no PAPER e continua "Etapa 4 de 5" e "Etapa 5 de 5: Início" no REAL; "Etapa 1 de 5: Estratégia" com os rádios nativos | BR2.1 a BR2.3, BR2.10, BR3.1 |
| `BotCreate.test.tsx`, `bot-create-origin.test.tsx`, `ModeStep.test.tsx` | grupo do tipo na etapa 1; "Criar rascunho"; foco no rádio "Simulado" | os casos de hoje com os textos novos; casos novos para o padrão do tipo (com e sem `mint`), o `kind` no endereço e a recarga sem rascunho | BR2.4 a BR2.6, BR2.13 |
| `BotWizard.test.tsx`, `SelectionStep.test.tsx` | etapas novas; "Meus filtros"; o grupo do tipo sai do `SelectionStep` | os casos de hoje seguem as páginas novas; os casos do grupo do tipo passam ao componente do grupo, com os mesmos `wizard-kind-*`; casos novos: `kind` válido com a seleção gravada vazia; `kind` ignorado com a seleção gravada com tokens ou regras (o caso que antes se chamava "kind depois do passo 1"); `kind` inválido; `router.replace` sem `kind`, `chain` e `mint` depois de `wizard-next-1` gravar; depois do `wizard-next-1`, o `router.replace` não refaz a leitura e a Etapa 3 continua aberta; a reabertura por `draftStep` nos dois modos; a Etapa 2 sem "Voltar"; o saldo digitado e não gravado que não volta ao recarregar; "passo 3 falha" (fica na Etapa 4 e repete os dois passos); "Voltar da Revisão" com o bot `VALIDATED` | BR2.6 a BR2.11, BR3.1 |
| `BotDetail.test.tsx` | linha da seleção e do ciclo; cartões; ordem; partes summary e filters realocadas | casos novos da linha; dos quatro cartões do PAPER e do único cartão do REAL, sem "Posições abertas"; falha de `getPnl` mostra erro no cartão e não 0; carregando; "Tentar de novo" repete só a leitura; "Ordens PAPER" com `total` 120 e um item na página mostra 120; uma só leitura `listBotTrades` com `limit` 1 por carga; `bot-mode-line`, `bot-notice` e `bot-paused-positions` na seção "Estado do bot" com o texto de hoje; os casos de hoje das partes continuam, na ordem nova | BR4.3, BR4.4, BR4.8 |
| `features/dashboard/envelopes.test.ts` | o servidor passa a mandar `selectionKind` nos envelopes de bot | caso novo: um envelope com `selectionKind` é aceito e o campo é descartado, como qualquer campo extra; nenhuma mudança em `envelopes.ts` | BR1.8 |
| `DetailShortcuts.test.tsx` | os atalhos saem (Q7, A) | os casos passam ao `BotDetail.test.tsx` conferindo o que os atalhos garantiam: cada parte com o seu h2 e o id `bot-part-*`, alcançável pelo teclado na ordem da tela, e a ausência do `nav` de atalhos | BR4.8 |
| `LastCycleTokens.test.tsx` | frase do limite só na descoberta | caso novo: a frase só com `DISCOVERY`; as colunas sem mudança | BR4.6 |
| `PnlScreen.test.tsx`, `PnlScreenViews.test.tsx`, `PeriodSelector.test.tsx`, `PnlModeBlock.test.tsx`, `PnlModeBlockVariants.test.tsx` | h1; "Tudo"; ordem do período; cartões e tabela por bot | o título esperado vira "P&L PAPER"; o rótulo de `ALL` vira "Tudo" e a ordem Hoje, 7 dias, 30 dias, Tudo, Intervalo; os cabeçalhos da tabela por bot do PAPER passam a Bot, Realizado, Não realizado e Total, com o estado em texto na célula Bot; casos novos dos quatro cartões do PAPER (com "Taxas" em US$ e "desconhecido" quando falta), dos três do REAL e da ausência de "Comparar com o período anterior"; o caso que lia a linha das taxas passa a ler o cartão "Taxas"; os casos de separação dos modos sem mudança | BR5.1 a BR5.8 |
| `AccountScreen.test.tsx`, `DataRequests.test.tsx`, `reacceptance/components.test.tsx` (painel da situação) | a linha do REAL sai; h2 novos; ordem de "Seus dados"; rótulos da seção LGPD | `account-real-mode` ausente; os h2 "Seus dados" e "Pedidos sobre os seus dados (LGPD)"; provedor, sessão, o texto aceito e a situação dos termos na ordem nova; os rótulos "Tipo de pedido", "Texto do pedido", "Fazer um pedido" e os tipos curtos, com os mesmos valores | BR6.1 a BR6.5 |
| `InviteScreen.test.tsx` | marca, h2, frases da prancheta, links com versão | marca "MemeTrade"; h2 "Você foi convidado"; `invite-valid-until` com a frase nova e a data; os links com a versão; `invite-terms` e `invite-risk` continuam; `neverAskSecret` com o texto da prancheta, no fim do cartão | BR7.1 a BR7.3 |
| `ReacceptanceScreen.test.tsx`, `reacceptance/components.test.tsx` (resumo) | abertura e links da prancheta | a abertura nova; os links com o texto da prancheta e "(abre em outra aba)" no nome acessível; `reacceptance-bots-note` e `reacceptance-version` sem mudança | BR7.4, BR7.5 |
| `LegalDocument.test.tsx`, `LegalLayout.test.tsx`, `LegalPage.test.tsx` | índice à esquerda a partir de 1280 px | as classes de coluna do índice; a ordem do HTML conferida sem mudança | BR8.1, BR8.2 |

## Resumo

| Grupo | Regras | Do que trata |
|---|---|---|
| BR1 | BR1.1 a BR1.9 | lista de bots: h1 "Bots PAPER", linha de controles, colunas com Modo e Seleção (`selectionKind`, Q5), "Abrir" ou "Retomar" com os botões rápidos e os avisos de hoje (desvio nº 24), P&L por modo sem soma, estados sem prancheta, o campo novo no `BotSummary` e o portão de carga que ele não aciona (Q19) |
| BR2 | BR2.1 a BR2.13 | assistente PAPER: lista "Etapas", h2 de progresso só para leitores de tela, foco, etapa 1 com modo, estratégia, tipo e nome, `kind` no endereço, Seleção de tokens, Saldo virtual sem gravar, Limites que grava os passos 2 e 3, Revisão com o início, reabertura e a entrada C6 |
| BR3 | BR3.1 a BR3.2 | assistente REAL com as páginas e o aceite de hoje (Q4) e o REAL só por `money.ts` |
| BR4 | BR4.1 a BR4.8 | detalhe do bot: título, estado e comandos, linha da seleção e do ciclo, cartões por modo (o REAL só com P&L, desvio nº 32) com fonte e estados de cada leitura, filtros em uso, último ciclo sem "Decisão" e com os cinco campos, partes de hoje sem os atalhos e com o conteúdo da parte summary na seção do estado (desvio nº 25), diálogos |
| BR5 | BR5.1 a BR5.8 | P&L: h1 "P&L PAPER", dois blocos sem soma, período com "Tudo" e "Intervalo", bloco PAPER no layout da prancheta (desvio nº 26), quarto cartão "Taxas" (Q17, desvio nº 31), bloco REAL com a linha de taxas (desvio nº 33), comparação entre bots e sem "Comparar com o período anterior" (desvio nº 27) |
| BR6 | BR6.1 a BR6.5 | conta: seções da prancheta, sem "Conta criada em" nem a linha do REAL, "Seus dados" com o que a conta mostra hoje (desvio nº 28), pedidos LGPD com os rótulos da prancheta, o prazo e o aviso |
| BR7 | BR7.1 a BR7.5 | convite e novo aceite: marca, h1 e h2, as duas caixas de hoje, o convite com o texto legal por extenso (desvio nº 29), resumos em artigos, o novo aceite com a nota dos bots e a versão (desvio nº 30) |
| BR8 | BR8.1 a BR8.2 | termos e privacidade: cabeçalho, versão, texto da API sem mudança, índice à esquerda sem mudar a ordem do HTML |
| BR9 | BR9.1 a BR9.7 | régua comum: ajustes de teste, 111 casos e 80%, CSP, catálogo e guardas, desvios nº 24 a nº 33, estados sem prancheta, teclado e 360 px, ponto de controle |

## Assumptions & Open Questions

- A Q17 nasceu de uma premissa incompleta da Q8 (nenhuma leitura da tela de P&L traz o número de ordens PAPER do período) e foi respondida pelo fundador com A em 2026-12-14: o quarto cartão é "Taxas" (BR5.6, desvio nº 31).
- O cartão "Saldo virtual" do detalhe do bot mostra o saldo virtual definido no assistente (`virtualBalance`), não um saldo recalculado com o resultado, porque calcular o saldo atual seria uma regra de P&L nova.
- A Q5 (A) muda o servidor (BR1.8); com ela, os testes de contrato e o pré-push da regra do `project.md` de 2026-12-13 entram nesta Unit, e a Unit deixa de ser só do `apps/web`. Os documentos compartilhados que ainda dizem o contrário estão listados em `functional-spec.md` ("Documentos compartilhados que a Q5 e a Q19 contrariam"); a decisão do fundador (Q5, Q19) prevalece sobre eles.
- As Q18 a Q20 vieram da revisão 1 e foram respondidas pelo fundador com A em 2026-12-14 (desvios nº 32 e nº 33; a Q19 sem desvio).
- A referência de 111 casos é a medida no fim da U2 (`code-summary.md` da U2); a medida da U1 no commit de partida era 110.
