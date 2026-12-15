# Componentes de interface — U3 `u3-resto-paper`

Base: `functional-spec.md` e `rules.md` desta pasta, `functional-design-questions.md` (Q1 a Q3 e Q13 a Q16 com a recomendada; Q4 a Q12 e Q17 a Q20 com a opção A, decisão do fundador em 2026-12-14) [Q1] [Q2] [Q3], `inception/contract-design/contract-summary.md` (C3 a C6), `inception/domain-design/components.md` (`WebPaperScreens`) e `ideation/rough-mockups/wireframes.md` (W4 a W14), conferidos no código de hoje (`features/bots`, `features/pnl`, `features/account`, `features/auth/InviteScreen.tsx`, `features/reacceptance`, `features/legal`, `features/data-requests`, `components/shell/Logo.tsx`) [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q3]: as perguntas de `functional-design-questions.md`, nesta pasta.

## Hierarquia

```text
apps/web (todas as telas com sessão dentro de AppShell, que desenha o h1 pela propriedade title — C3)
  /bots → BotList (BotsShell title="Bots PAPER", tag=null)
    linha de controles: BotModeFilter · select "Filtrar por estado" · bots-counter · Link "Criar bot"
    avisos (bots-disclaimer, bots-own-quantity-notice) · Card "Lista de bots" → TableScroll "Tabela de bots" → Table (Nome, Modo, Estado, Seleção, P&L, Ações com "Abrir"/"Retomar" e os botões rápidos)
  /bots/new → BotCreate (BotsShell title="Novo bot", tag=null)
    WizardStepList(current=1) · h2.sr-only bot-create-step
    form: ModeStep · fieldset "Estratégia modelo" · SelectionKindField(idPrefix="bot-create") · "Nome do bot" · Voltar · Criar rascunho
  /bots/new/[botId] → BotWizard (BotsShell title="Novo bot", tag=selo do modo)
    WizardStepList(current=N) · h2.sr-only wizard-step
    Etapa 2: SelectionKindField(idPrefix="wizard") · SelectionStep (conteúdo do tipo) · fieldset parâmetros · wizard-next-1
    Etapa 3: campo do saldo · Voltar · wizard-next-2
    Etapa 4: LimitFields · Voltar · wizard-next-3
    Etapa 5: h3 "Revisão" · dl · hipóteses · Voltar · wizard-start
  /bots/[botId] → BotDetail (BotsShell title=nome, tag=selo do modo)
    section "Estado do bot" (selo, motivos, linha da seleção e do ciclo, bot-mode-line, comandos, bot-notice, bot-paused-positions) · BotSummaryCards
    [ "Filtros em uso" (BotFilterPanel) | "Tokens do último ciclo" (LastCycleTokens) ] · partes de hoje (P&L do bot, limites, ordens, recusas, decisões) · diálogos
  /pnl → PnlScreen (AppShell title="P&L PAPER", titleFocusable)
    PeriodSelector (Hoje, 7 dias, 30 dias, Tudo, Intervalo) · pnl-modes:
      PnlModeBlock PAPER (cartões Realizado, Não realizado, Total do período e Taxas, "P&L por bot", "Ver por token", "Ledger e conciliação": ReconciliationPanel + LedgerList)
      PnlModeBlock REAL (cartões, tabela por bot em SOL, Sem bot, rateadas)
    ComparisonView
  /conta → AccountScreen (AppShell title="Conta", focusTitleKey)
    Card "Seus dados" (h2; dl account-details; TermsStatusPanel) · DataRequestsSection "Pedidos sobre os seus dados (LGPD)" (h2)
apps/web, telas sem sessão (h1 próprio, fora da moldura)
  /convite e /convite/[codigo] → InviteScreen: header (Logo name="MemeTrade", ThemeToggle) · Card (h1; h2 "Você foi convidado", validade, links com versão, termos e risco por extenso, caixas, Conectar, frase secreta)
  /novo-aceite → ReacceptanceScreen: header (Logo "MemeTrade Analytics", ThemeToggle) · h1 · LegalSummary (artigos) · form (TermsConsentBoxes, Aceitar e continuar)
  /termos e /privacidade → LegalPage: header (Logo "MemeTrade Analytics", ThemeToggle, Entrar) · grade [nav "Nesta página" | article] · SessionSiteFooter
```

## Componentes novos

### WizardStepList — BR2.1

| Propriedade | Tipo | Uso |
|---|---|---|
| `steps` | `readonly string[]` | os cinco nomes, do catálogo (PAPER: Estratégia, Seleção de tokens, Saldo virtual, Limites, Revisão; REAL: Estratégia, Seleção de tokens, Limites REAL da conta, Revisão, Início) |
| `current` | `number` | de 1 a 5; o item atual leva `aria-current="step"` |
| `label` | `string` | o `aria-label` da `ol`, do catálogo ("Etapas") |

Sem estado. Uma `ol` com cinco `li`; o número de cada item fica num `span` com `aria-hidden`, e o texto do item é o nome. O realce do atual vem das classes do tema (`aria-[current=step]:…`), sem cor solta e sem `style`. Vive em `features/bots`, usado pelo `BotCreate` e pelo `BotWizard`. Em 360 px, a lista quebra em linhas.

### SelectionKindField — BR2.4, BR2.5, BR2.7

| Propriedade | Tipo | Uso |
|---|---|---|
| `value` | `'DISCOVERY' \| 'TOKENS' \| 'CUSTOM_RULES'` | o tipo marcado |
| `onChange` | `(kind) => void` | troca o tipo |
| `idPrefix` | `'bot-create' \| 'wizard'` | dá os ids e os `data-testid` `<idPrefix>-kind-<tipo>` (os `wizard-kind-*` de hoje ficam) |

O grupo "Como o bot escolhe os tokens" em `fieldset` com `legend`, três rádios nativos em cartões de opção, com o nome e a descrição da prancheta vindos do catálogo (`botMessages.discovery.kinds` e uma lista de descrições da prancheta). Hoje o grupo está dentro do `SelectionStep`; ele sai para este componente e o `SelectionStep` passa a receber o tipo pronto, sem mudar o conteúdo de cada tipo. A ordem das opções segue a prancheta: Descoberta automática, Escolher tokens, Meus filtros.

## Componentes que mudam

### BotList — BR1.1 a BR1.7

- Título pelo catálogo (`botListModeMessages.title` = "Bots PAPER").
- Linha de controles (BR1.2): `BotModeFilter` (rádios nativos `bots-mode-filter-*`, foco de hoje depois de "Ver todos os bots"), o `select` nativo `bots-filter`, `bots-counter` e o link `bots-create` à direita.
- Tabela: `Table` de hoje com a coluna nova "Seleção" entre Estado e P&L; a célula mostra o rótulo do tipo, lido de `bot.selectionKind`, ou "desconhecido" no selo neutro (BR1.4, BR1.8).
- Ações por linha: link "Abrir" (`bots-open-<id>`) ou "Retomar" (rascunho), e os botões rápidos e "Excluir o bot" de hoje (BR1.5, desvio nº 24).
- Avisos: `bots-disclaimer` e `bots-own-quantity-notice` com as condições de hoje; o parágrafo `listIntro` sai do componente e do catálogo.
- Estado local de hoje sem mudança (filtro, modo, página, P&L, exclusão, "Desfazer").

### BotCreate — BR2.1 a BR2.6, BR2.12, BR2.13

| Estado | Tipo | Regra |
|---|---|---|
| `market` | `'PAPER' \| 'REAL'` | como hoje |
| `templateId` | `string` | como hoje |
| `kind` | tipo de seleção | novo; começa em `TOKENS` com `mint` no endereço, senão `DISCOVERY`; só em memória |
| `name` | `string` | 1 a 60 caracteres depois de aparado |

- A ordem do formulário: `ModeStep`, "Estratégia modelo", `SelectionKindField idPrefix="bot-create"`, "Nome do bot", ações ("Voltar" como link para `/bots`, "Criar rascunho").
- `openWizard(botId)` passa a acrescentar `kind=<tipo>` à query que já repassa (`chain`, `mint`).
- O foco ao abrir vai ao rádio "Simulado" (BR2.3); o `BotsShell` deixa de focar o h1 nesta tela.
- `botCreateOrigin` não muda (C6).

### BotWizard — BR2.1 a BR2.3, BR2.6 a BR2.11

| Estado | Tipo | Regra |
|---|---|---|
| `step` | `2 \| 3 \| 4 \| 5` (número da tela) | vem de BR2.11 na carga; muda por "Continuar" e "Voltar" |
| `selection` | `KindedSelection` | na carga: `kind` do endereço só quando a seleção gravada está vazia (sem tokens e sem regras); senão a regra de hoje. `kind`, `chain` e `mint` são lidos uma só vez, na primeira carga (`useRef` ou estado inicial), e `fetchDraft` e o efeito da carga deixam de depender de `scanQuery`; depois que o `wizard-next-1` grava, `router.replace` tira os três do endereço sem nova leitura (BR2.6) |
| `balance`, `limits`, `touched` | como hoje | o saldo é conferido na etapa 3 e gravado com os limites na etapa 4 |

Chamadas ao servidor, sem rota nova (C1 a C6 não mudam):

| Botão | Chamada | Depois |
|---|---|---|
| `wizard-next-1` | passo 1 (parâmetros e seleção), como hoje | Etapa 3 |
| `wizard-next-2` | nenhuma | Etapa 4 |
| `wizard-next-3` | passo 2 (saldo e limites) e, se der certo, passo 3 | Etapa 5 (bot `VALIDATED`) |
| `wizard-start` | início, como hoje | detalhe do bot |

Mudanças de texto: `steps` do PAPER, o indicador "Etapa N de 5: <nome>" (agora com a etapa 1 contada pelo número da tela), "Meus filtros" no lugar de "Usar meus filtros". O bot REAL mantém as páginas de hoje (Q4, A; BR3.1): etapa 2 igual à do PAPER, etapa 3 `RealBotLimitsStep`, etapa 4 Revisão com `RealDiscoveryAcceptance` e `wizard-next-3`, etapa 5 Início com `wizard-start`; só a lista "Etapas" e o h2 mudam de nome.

### BotDetail, LastCycleTokens — BR4.1 a BR4.7

- Seção "Estado do bot" (hoje o `CardSection` `bot-header`): selo `bot-state`, `bot-reasons`, `bot-restart`, a linha nova "<tipo> · ciclo a cada 5 min" (catálogo) e `bot-controls` com os botões de hoje.
- `BotSummaryCards` (novo, BR4.4): recebe o mercado do bot e quatro cargas, cada uma com `loading`, `error` (com `onRetry`) ou `ready`: o bot (`virtualBalance`), o P&L do bot (`fetchBotPnl`), as posições do PAPER (a leitura `getPnl` de hoje, que deixa de engolir a falha com `setPositions([])` e passa a guardar o estado de carga) e as ordens (a leitura `listBotTrades(botId, { limit: 1 })`, que sobe do `TradesPanel` para o `BotDetail`; o cartão usa `page.total`, nunca `items.length`, e o `TradesPanel` recebe o resultado por propriedade). No PAPER, quatro cartões ("Saldo virtual", "P&L", "Posições abertas", "Ordens PAPER"); no REAL, só "P&L" em SOL por `money.ts` (desvio nº 32). Falha nunca vira 0; cada cartão tem rótulo do catálogo, valor em Mono 500 e o estado da própria carga; sem `style`, sem texto próprio.
- Ordem (BR4.8): a seção "Estado do bot" (com `bot-mode-line`, texto sem mudança, os comandos, `bot-notice` e `bot-paused-positions`, este só com as posições prontas e pelo menos uma), os cartões, "Filtros em uso" ao lado de "Tokens do último ciclo" a partir de 1280 px, e as partes result, limits e activity (`DetailPartCard` com os h2 `bot-part-*` de hoje). Saem o `DetailShortcuts` e os cartões de parte summary e filters; "Editar limites" e "Editar seleção" ficam em `bot-controls`.
- `LastCycleTokens`: sem "Decisão" (já não tem) e com as seis colunas de hoje; a frase "no máximo 10 por ciclo, nunca com dado desconhecido" só com o tipo `DISCOVERY`.

### PnlScreen, PeriodSelector, PnlModeBlock — BR5.1 a BR5.5

- `modeMessages.title` = "P&L PAPER"; `titleFocusable` como hoje.
- `PeriodSelector`: os rádios nativos de hoje com as classes do segmento da prancheta (`pillRadioClasses` ganha o visual do segmento), na ordem Hoje, 7 dias, 30 dias, Tudo, Intervalo; "Tudo" é o rótulo novo de `ALL`; valores, endereços e os campos de data sem mudança (BR5.3).
- `PnlModeBlock` PAPER (BR5.4): h2 e selo; os cartões Realizado, Não realizado, "Total do período" e "Taxas" (fees do bloco, US$, "desconhecido" quando faltar; BR5.6, desvio nº 31), que substitui a linha das taxas de hoje; "P&L por bot" com "Simulado: não é dinheiro real." e a tabela Bot, Realizado, Não realizado, Total (estado em texto na célula Bot, `pnl-block-PAPER-bot-*` de hoje); `TokensSection` ("Ver por token"); "Ledger e conciliação" com `ReconciliationPanel` e `LedgerList`, que passam a ser filhos do bloco PAPER.
- `PnlModeBlock` REAL (BR5.7): h2 e selo; os três cartões; a linha de taxas de hoje, no lugar de hoje (desvio nº 33); a tabela por bot em SOL com `PnlDeletedRow`, "Sem bot" e `ProratedLines`, como hoje.
- `ComparisonView` fica no fim (BR5.8); nenhuma caixa "Comparar com o período anterior".

### AccountScreen — BR6.1 a BR6.4

- O `Card` ganha o h2 "Seus dados"; `account-real-mode` sai (BR6.2).
- `dataRequestMessages.title` passa a "Pedidos sobre os seus dados (LGPD)".
- A lista `account-details` na ordem de BR6.3: Carteira, "Termos aceitos" (versão, data e o botão do texto aceito), os links, o `TermsStatusPanel` (dentro do mesmo cartão), provedor e sessão (desvio nº 28).
- Seção de pedidos (BR6.5): `typeLabel` "Tipo de pedido", tipos curtos (Acesso, Correção, Exclusão, Outro) com os mesmos valores, `detailsLabel` "Texto do pedido", `submit` "Fazer um pedido"; `intro` (prazo de 15 dias) e `detailsHelp` (frase secreta) sem mudança.

### InviteScreen, ReacceptanceScreen, LegalSummary — BR7.1 a BR7.4

- `InviteScreen` (BR7.1, BR7.3): `<Logo name="MemeTrade" />` no cabeçalho (desvio nº 7); sem código, a frase "O beta é só por convite. Cole o código que você recebeu." abaixo do h1; com código, o h2 "Você foi convidado", `invite-valid-until` com a frase nova, a lista de links com a versão, `invite-terms` e `invite-risk` por extenso (desvio nº 29), as caixas, "Conectar <carteira>" e, no fim, `neverAskSecret` com o texto da prancheta.
- `ReacceptanceScreen` (BR7.4, BR7.5): o `Logo` padrão ("MemeTrade Analytics"); a abertura da prancheta; `reacceptance-bots-note` e `reacceptance-version` ficam (desvio nº 30); `LegalSummary` com cada resumo num `article` com h2 e o link com o texto da prancheta e "(abre em outra aba)" num `span` `sr-only`.
- `TermsConsentBoxes`: sem mudança (as duas caixas de hoje).

### LegalPage, LegalDocument — BR8.1, BR8.2

- A partir de 1280 px, a grade do `article` põe o `nav` "Nesta página" na primeira coluna e o resto na segunda (`xl:grid-cols-[16rem_minmax(0,70ch)]`, `nav` em `xl:col-start-1`, os demais filhos em `xl:col-start-2`), sem mudar a ordem do HTML; entre 768 e 1280 px, o índice acima das seções; abaixo de 768 px, o botão de hoje.
- Nenhum texto legal muda; o `Logo` padrão já diz "MemeTrade Analytics".

## Validação dos formulários

| Campo | Regra | Mensagem (catálogo de hoje) |
|---|---|---|
| Nome do bot | 1 a 60 caracteres depois de aparado | "Informe um nome de 1 a 60 caracteres." |
| Tipo de seleção | um dos três; padrão por BR2.5 | — (sempre há um marcado) |
| Seleção (etapa 2) | a regra de hoje por tipo | "Escolha pelo menos um token ou uma regra para continuar." |
| Saldo virtual | de 100 ao teto, decimal | as mensagens de hoje de `validateBalance` |
| Limites | as regras de hoje de `validateLimits` | as mensagens de hoje, ao lado de cada campo |
| Pedido LGPD | 1 a 1.000 caracteres | as mensagens de hoje |

## Integração com a API

Nenhuma rota nova. A única mudança de contrato é a da Q5 (A, decisão do fundador): o campo opcional `selectionKind` (`DISCOVERY`, `CUSTOM_RULES`, `TOKENS`) no `BotSummary` do `openapi-guest.yaml`, calculado na leitura pelo servidor, com o `GuestOpenApiContractTest`, os tipos do web gerados de novo e o `check:api` (BR1.8); ela troca a restrição "No servidor, só a busca do FR7" e não aciona o portão de carga (Q19, BR1.9). O canal ao vivo também passa a trazer o campo; `features/dashboard/envelopes.ts` monta o `BotSummary` campo a campo e o descarta, sem mudança, e o `envelopes.test.ts` ganha o caso do campo extra. O detalhe do bot não ganha leitura nova: a leitura `listBotTrades` com `limit` 1 só sobe do `TradesPanel` para o `BotDetail`. As telas usam as chamadas de hoje: lista e comandos de bots, criação, rascunho (`/draft` com os passos 1 a 3), início, detalhe, último ciclo, P&L por modo e por período, conta, pedidos LGPD, convite, novo aceite e documentos legais. O tenant continua vindo do contexto de autenticação no servidor.

## Assumptions & Open Questions

- O nome do componente `SelectionKindField` e o lugar do `WizardStepList` são sugestões de desenho; a geração de código pode ajustar o nome, desde que os `data-testid` e o comportamento fiquem.
