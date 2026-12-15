# Resumo da geração de código — U3 `u3-resto-paper`

Base: `code-generation-plan.md` e `unit-test-instructions.md` desta pasta, `functional-design/` (`rules.md` com a tabela "Casos afetados (BR9.1)"), `nfr-requirements/`, `nfr-design/`, `infrastructure-design/cicd-pipeline.md` e as decisões do fundador Q4 a Q12 e Q17 a Q20 (opção A) [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## O que foi construído

- **API (BR1.8, BR1.9).** `BotSummaryView` ganhou o último componente opcional `selectionKind` (`DISCOVERY`, `CUSTOM_RULES`, `TOKENS`), preenchido em `of(Bot, Instant)` com `bot.selection().kind().name()`. **A assinatura `of(Bot, Instant)` não mudou** e nenhuma consulta, junção, repositório ou porta entrou no caminho da lista, dos comandos ou do canal ao vivo: o valor é copiado da seleção que o agregado já carrega (coluna da própria linha do bot). Por isso o portão do fundador do passo 2 não foi acionado, e a Q19 (A) vale como decidida: o campo não pede cenário de carga. Os cinco chamadores de `of` ficaram sem mudança; o `BotDetailDto` não ganhou o campo; nenhum log, métrica ou auditoria o recebe. O `openapi-guest.yaml` foi gerado de novo pelo `-Dopenapi.write=true` (8 linhas, só o campo) e o `schema.d.ts` do web pelo `openapi-typescript` (5 linhas).
- **`parseSelectionKind`** (`features/bots/selection-kind.ts`, puro): lista fechada na ordem do canvas, com verificação de tipos que reprova no `tsc` um valor novo no enum ou uma diferença entre o `BotSummary` e o `SelectionKind` do detalhe. `kindOf` passou a usá-la.
- **Lista de bots (BR1.1 a BR1.7).** h1 "Bots PAPER"; a linha de controles (filtro por modo, "Filtrar por estado", `bots-counter` e "Criar bot" à direita, quebrando abaixo de 1280 px); o cartão "Lista de bots" (seção nomeada) com a região "Tabela de bots"; a coluna "Seleção" entre Estado e P&L, com o rótulo do catálogo ou "desconhecido" no selo neutro (`data-status="UNKNOWN"`); "Retomar" só no rascunho e "Abrir" nos demais (BR1.5 e BR2.9: um bot `VALIDATED` abre o detalhe, que mantém o `bot-open-wizard`); botões rápidos e "Excluir o bot" na mesma célula (desvio nº 24); o `listIntro` saiu do componente e do catálogo.
- **Assistente (BR2.1 a BR2.13, BR3.1).** `WizardStepList` (lista "Etapas", número `aria-hidden`, `aria-current="step"`) e `SelectionKindField` (grupo "Como o bot escolhe os tokens", rádios nativos na ordem Descoberta automática, Escolher tokens, Meus filtros, com as descrições do canvas). A etapa 1 tem Modo, Estratégia modelo, o tipo (padrão `TOKENS` com `mint`, senão `DISCOVERY`, só no estado da tela), Nome, "Voltar" e "Criar rascunho"; o foco abre no rádio "Simulado"; `openWizard` leva `kind`. O `BotWizard` lê `kind`, `chain` e `mint` uma vez por bot (`entryQuery`), não depende mais de `useSearchParams` na carga e tira os três do endereço com `router.replace` depois do `wizard-next-1`. PAPER: Seleção de tokens (grava o passo 1, sem "Voltar"), Saldo virtual (só confere), Limites (grava o passo 2 e, se der certo, o 3; falha do 3 fica na etapa e repete os dois), Revisão (h3 focável, hipóteses, "Iniciar bot PAPER"). REAL com as páginas e gravações de hoje (Q4). Reabertura: `VALIDATED` na etapa 5, senão `min(max(draftStep, 1), 3) + 1`. A cada troca, foco no primeiro campo da etapa nova (na Revisão, o h3). O h2 de progresso ficou `sr-only`, com os mesmos `id` e `data-testid`.
- **Detalhe do bot (BR4.1 a BR4.8).** Seção "Estado do bot" com selo, motivos, volta, a linha "<tipo> · ciclo a cada 5 min" (só o tipo num rascunho sem seleção), `bot-mode-line`, comandos, `bot-notice` e `bot-paused-positions`. `BotSummaryCards`: no PAPER, "Saldo virtual", "P&L", "Posições abertas" e "Ordens PAPER" (`page.total`); no REAL, só "P&L" em SOL (desvio nº 32). A falha de `getPnl` virou estado de erro do cartão (antes virava zero posições); a leitura `listBotTrades({ limit: 1 })` subiu do `TradesPanel` para o `BotDetail`, uma por carga e uma por comando; no REAL nem `getPnl` nem `listBotTrades`. "Filtros em uso" ao lado de "Tokens do último ciclo" a partir de 1280 px, cada um com h2; as partes result, limits e activity ficam com os h2 `bot-part-*`; saíram `DetailShortcuts` e as partes summary e filters. `LastCycleTokens` diz "no máximo 10 por ciclo, nunca com dado desconhecido" só no `DISCOVERY`.
- **P&L (BR5.1 a BR5.8).** h1 "P&L PAPER"; período em cima, rádios nativos no visual do segmento (`--segment-active`), na ordem Hoje, 7 dias, 30 dias, Tudo, Intervalo, com os mesmos valores e endereços. Bloco PAPER: cartões Realizado, Não realizado, "Total do período" e "Taxas" (desvio nº 31; "desconhecido" quando falta ou não é decimal), "P&L por bot" com "Simulado: não é dinheiro real." e a tabela Bot, Realizado, Não realizado, Total (estado em texto na célula Bot), "Ver por token" e "Ledger e conciliação" (reconciliação e ledger viraram filhos do bloco PAPER). Bloco REAL: três cartões e a linha de taxas de hoje (desvio nº 33), tabela por bot, "Sem bot" e rateadas sem mudança. A comparação fica no fim; nenhuma caixa "Comparar com o período anterior".
- **Conta (BR6.1 a BR6.5).** Cartão "Seus dados" (h2) com Carteira, "Termos aceitos" (versão e data visíveis, e o botão do texto aceito), os links Termos de uso e Política de privacidade, o painel "Situação dos termos", provedor e sessão; `account-real-mode` saiu. Pedidos LGPD: título "Pedidos sobre os seus dados (LGPD)", tipos Acesso, Correção, Exclusão, Outro (mesmos valores), "Texto do pedido" e "Fazer um pedido"; prazo de 15 dias e o aviso sobre segredos ficam.
- **Convite, novo aceite e páginas legais (BR7.1 a BR8.2).** Convite: marca "MemeTrade"; sem código, "O beta é só por convite. Cole o código que você recebeu."; com código, h2 "Você foi convidado", a validade com a frase do canvas, a lista dos dois links com a versão (a da política só quando a API a traz), os textos dos termos e do risco por extenso, as caixas de hoje, "Conectar <carteira>" e, no fim, "Nunca pedimos sua frase secreta nem sua chave privada.". Novo aceite: a abertura do canvas; cada resumo num `article` com h2 e o link "Ler os termos de uso completos" ou "Ler a política de privacidade completa", com "(abre em outra aba)" só para leitores de tela; nota dos bots e versão ficam. Páginas legais: a partir de 1280 px o índice "Nesta página" é a coluna da esquerda, sem mudar a ordem do HTML.

## Decisões de implementação

1. **Assinatura `of(Bot, Instant)` sem mudança e Q19 sem portão de carga:** o `selectionKind` sai do bot já carregado; nenhuma consulta nova. O portão de carga da publicação continua o do scanner com a busca, como antes.
2. **O grupo do tipo saiu do `SelectionStep` para o `SelectionKindField`, e o `SelectionStep` passou a compô-lo.** Assim o diálogo "Editar seleção" (que usa o `SelectionStep`) mantém o grupo e o `EditSelectionDialog.test.tsx` ficou sem mudança; os casos do grupo no `SelectionStep.test.tsx` continuam lá, e o componente novo tem testes próprios.
3. **Foco da etapa 1 sem mudar o `BotsShell`.** O teste de guarda `h1-guard.test.ts` lê o código do `BotsShell` (`focusTitleKey={testId}`). Em vez de abrir uma opção no `BotsShell`, o `BotCreate` move o foco para o rádio "Simulado" no próprio efeito, que roda depois do efeito da moldura (o `BotsShell` é filho dele). O guarda continua sem mudança.
4. **Linha do ciclo com a data.** O canvas diz "Ciclo das 21:10"; o texto ficou "Ciclo de <data e hora>" (`formatInstant`), para um ciclo antigo de um bot parado nunca ser lido como de hoje. O caso de hoje do `LastCycleTokens.test.tsx` que lê "28/10/2026" ficou sem mudança. É uma escolha de texto dentro da BR4.6; se o fundador preferir só a hora, é uma linha do catálogo.
5. **Rótulos "7 dias" e "30 dias".** Além de "Tudo" para `ALL`, os rótulos de `LAST_7` e `LAST_30` passaram aos do canvas ("7 dias", "30 dias"), como a ordem do passo 14 lista. Valores e endereços não mudaram.
6. **"P&L por bot" como `div` com h2.** O canvas tem a seção e a região com o mesmo nome "P&L por bot"; para não haver duas regiões com o mesmo nome, só a região rolável (`TableScroll`) leva o nome, e o h2 fica acima dela. O h2 "Ledger e conciliação" fica numa `section` própria dentro do bloco PAPER.
7. **"Saldo virtual" sem sinal.** Entrou `formatUsdAmount` em `features/pnl/money-format.ts` (o `formatUsd` sem o "+" de ganho), com testes. Só PAPER; o REAL continua só por `features/real/money.ts`.
8. **Estado na célula Bot.** `PnlBotNameCell` (`PnlDeletedRow.tsx`) ganhou a propriedade opcional `status`, usada só na tabela PAPER; a do REAL ficou como hoje.
9. **Convite sem o resumo.** O convite passou a mostrar a lista dos dois links com a versão (BR7.3) no lugar do resumo; o contêiner manteve o `data-testid="invite-summary"` e os links mantiveram `invite-terms-link` e `invite-privacy-link`, em outra aba. O `LegalSummary` continua só no novo aceite.

## Desvios da lista fechada aplicados

nº 24 (lista de bots com os botões rápidos e os avisos de hoje), nº 25 (detalhe com as partes de hoje), nº 26 (P&L com "Ver por token", intervalo, "Sem bot", rateadas e a comparação), nº 27 (sem "Comparar com o período anterior"), nº 28 (conta com provedor, sessão, texto aceito e situação dos termos), nº 29 (convite com o texto por extenso), nº 30 (novo aceite com a nota dos bots e a versão), nº 31 (cartão "Taxas"), nº 32 (detalhe REAL só com o cartão "P&L"), nº 33 (linha de taxas do REAL). Nenhuma diferença nova fora da lista: as decisões 4 a 6 acima são escolhas de texto e de estrutura dentro das regras, registradas para a comparação do fim do intent.

## Testes ajustados (regra da tabela "Casos afetados", BR9.1)

Nenhum caso foi apagado. Cada ajuste confere o mesmo comportamento com o texto ou a estrutura nova.

| Arquivo e caso | Ajuste | Regra |
|---|---|---|
| `e2e/u5-bots-decision/smoke.spec.ts` (o único caso) | `bots-title` "Bots PAPER"; "Etapa 2 de 5: Seleção de tokens"; "Etapa 3 de 5: Saldo virtual"; `wizard-limits-maxOrderSize` depois de `wizard-next-2` com "Etapa 4 de 5: Limites"; "Etapa 5 de 5: Revisão" com as hipóteses; `wizard-start` visível na Revisão | BR1.1, BR2.2, BR2.8 a BR2.10 |
| `e2e/zz-discovery-paper/discovery-paper.spec.ts` | "Etapa 2 de 5: Seleção de tokens" e "Etapa 3 de 5: Saldo virtual"; cliques e colunas sem mudança | BR2.2, BR2.7 |
| `e2e/zz-paper-real-unico/paper-real-unico.spec.ts` | `bot-create-step` "Etapa 1 de 5: Estratégia"; `bot-create-submit` "Criar rascunho"; `finishWizard`: "Etapa 2 de 5: Seleção de tokens" e, no PAPER, `wizard-balance` visível, `wizard-next-2`, `wizard-limits-maxOrderSize` visível; ramo REAL sem mudança; `pnl-title` `/^P&L PAPER/`; `bots-title` "Bots PAPER" | BR1.1, BR2.2, BR2.4, BR2.8, BR2.9, BR3.1, BR5.1 |
| `e2e/zz-u2-screen-width/screen-width.spec.ts` — W7 | título "… shows the state section and the summary cards"; mesma medida de 360 px; `bot-shortcuts` `toHaveCount(0)`; `bot-header` e `bot-summary-cards` visíveis | BR4.4, BR4.8, BR9.6 |
| `e2e/u7-ledger-pnl/smoke.spec.ts` | `pnl-title` `/^P&L PAPER/` | BR5.1 |
| `e2e/u3-identity-access/smoke.spec.ts` | `account-real-mode` `toHaveCount(0)` | BR6.2 |
| `BotScreens.test.tsx` — "shows loading, then the empty state…" | título "Bots PAPER" | BR1.1 |
| `BotScreens.test.tsx` — "creates the draft … keeping the scanner token" | endereço com `&kind=TOKENS` | BR2.6 |
| `BotScreens.test.tsx` — "step 1 starts in the automatic discovery…" | "Etapa 2 de 5: Seleção de tokens" | BR2.2 |
| `BotScreens.test.tsx` — "goes through the 4 steps…" | saldo na própria página (sem gravar), limites na seguinte (`wizard-back-limits`), gravação dos passos 2 e 3 no `wizard-next-3`, Revisão com o início | BR2.8 a BR2.10 |
| `BotScreens.test.tsx` — "shows local and server field errors…" | depois do saldo válido, `wizard-next-3` na página dos limites mostra o erro do servidor | BR2.8, BR2.9 |
| `BotList.test.tsx` — "shows PAPER and REAL bots together…" | título "Bots PAPER" | BR1.1 |
| `BotListTable.test.tsx` — cabeçalhos e "five cells" | "Seleção" entre Estado e P&L; seis células, ações na sexta | BR1.3 |
| `BotCreate.test.tsx` — "reads the eligibility once…" | "Etapa 1 de 5: Estratégia" e "Criar rascunho" | BR2.2, BR2.4 |
| `WizardSteps.test.tsx` — os quatro casos do assistente e o da etapa 1 | h2 novos (`sr-only`), foco no primeiro campo (na Revisão, o h3); "the review is Etapa 5 de 5 and holds the start" no PAPER | BR2.1 a BR2.3, BR2.10 |
| `SelectionStep.test.tsx` — "works with the keyboard…" | ordem do canvas: duas setas até "Meus filtros" | BR2.4 |
| `DetailShortcuts.test.tsx` (12 casos) | o arquivo saiu com o componente; os 12 casos passaram ao `BotDetail.test.tsx` ("BotDetail parts, after the shortcuts"), cada um conferindo o que os atalhos garantiam (ausência do `nav`, h2 `bot-part-*` com `tabIndex=-1`, nada rola a página na abertura, ids únicos, nenhuma parte vazia, abre sem `matchMedia`, sem `outline-none`, as partes por estado do bot e a ordem da tela para o teclado) | BR4.8 |
| `PeriodSelector.test.tsx` — os dois primeiros casos | rótulos e ordem do canvas ("Tudo" marcado por padrão) | BR5.3 |
| `PnlScreenViews.test.tsx` — quatro casos | rádios por "Tudo", "7 dias", "30 dias" | BR5.3 |
| `PnlScreen.test.tsx` — três casos | título "P&L PAPER" | BR5.1 |
| `PnlModeBlock.test.tsx` — "the PAPER block shows its total…" | o total é o cartão "Total do período" (antes a linha "Total simulado, em dólares"), ainda com `aria-live` | BR5.4 |
| `PnlModeBlock.test.tsx` — "each bots table scrolls…" | a região do PAPER chama "P&L por bot" | BR5.4 |
| `PnlModeBlock.test.tsx` — "turns an available result…" | o h2 focado é lido pelo nome (o bloco tem também o h2 "P&L por bot") | BR5.4 |
| `AccountScreen.test.tsx` — "ver shows the version…" | a data do aceite fica ao lado da versão, antes de "ver" | BR6.3 |
| `AccountScreen.test.tsx` — "shows Modo REAL…" | vira "has no line Modo REAL and no control for REAL at all" | BR6.2 |
| `InviteScreen.test.tsx` — dois casos dos termos | o h2 dos termos lido pelo papel (o link tem as mesmas palavras) | BR7.3 |
| `InviteScreen.test.tsx` — "shows the summary…" | vira "shows the links … with their versions, in another tab" | BR7.3 |
| `reacceptance/components.test.tsx` — "opens the full documents in another tab…" | nome acessível com "(abre em outra aba)" e cada link no `article` do seu resumo | BR7.4, BR7.5 |
| `LegalLayout.test.tsx` — dois casos | classes da grade com o índice na primeira coluna | BR8.2 |

Casos novos: `selection-kind.test.ts` (7), `SelectionKindField.test.tsx` (8), `WizardStepList.test.tsx` (5), `BotSummaryCards.test.tsx` (8), `BotDetail.test.tsx` (8 do layout do canvas), `BotWizard.test.tsx` (20), `BotCreate.test.tsx` (3), `bot-create-origin.test.tsx` (2), `BotList.test.tsx` (4), `BotListTable.test.tsx` (6), `SelectionStep.test.tsx` (1), `envelopes.test.ts` (2), `LastCycleTokens.test.tsx` (1), `PnlModeBlock.test.tsx` (6), `PnlScreen.test.tsx` (1), `money-format.test.ts` (5), `AccountScreen.test.tsx` (3), `DataRequests.test.tsx` (2), `InviteScreen.test.tsx` (3), `ReacceptanceScreen.test.tsx` (3), `LegalLayout.test.tsx` (1), `BotSummaryModeTest` (5), `GuestOpenApiContractTest` (asserções novas no caso do `deletionKind`).

## Resultados locais

| Parte | Comando | Resultado |
|---|---|---|
| Linha de base (passo 1) | `mvnw -Dtest='BotSummaryModeTest,GuestOpenApiContractTest' test`; `jest BotList BotWizard BotDetail PnlModeBlock envelopes` | API: saída 0; web: 5 suítes, 98 testes verdes |
| Contrato gerado | `mvnw -Dtest=GuestOpenApiContractTest -Dopenapi.write=true test` | 26 testes verdes; `openapi-guest.yaml` com o campo |
| API, listas fechadas | `mvnw -Dtest='GuestOpenApiContractTest,U5OpenApiContractTest,U9OpenApiContractTest,BotSummaryModeTest,RouteRegistryTest' test` | 53 testes, 0 falhas (Guest 26, U5 4, U9 3, BotSummaryMode 11, RouteRegistry 9) |
| API, integração (Docker 29.9.2) | `mvnw -Dit.test=BotRoutesIT -Dtest=none -Djacoco.skip=true verify` | `BotRoutesIT` 15 de 15 verdes (JaCoCo pulado só neste run focado) |
| API, Spotless | `mvnw spotless:check` | sem erro |
| API, suíte inteira | `mvnw verify` | **não rodada na máquina local**: na U2 o processo foi interrompido por falta de memória; o JaCoCo 80% e a suíte inteira ficam com o job `backend` da CI. Nenhuma migração entrou, então os `Migration00xxIT` não mudam; `NeverSumModesArchitectureTest` e `ModeBoundaryArchitectureTest` sem entrada nova |
| Tipos gerados | `openapi-typescript` + `prettier` (`gen:api`); `node scripts/check-api-types.mjs` nos dois apps | `schema.d.ts matches openapi-guest.yaml` e `schema.d.ts matches openapi-admin.yaml` |
| `apps/web`, Jest com cobertura | `jest --coverage` | 150 suítes, 1 909 testes verdes; linhas 95,02%, instruções 94,46%, ramos 88,10%, funções 91,79% |
| `apps/web`, lint, formatação e tipos | `eslint .`, `prettier --check .`, `tsc --noEmit` | sem erro |
| Guardas sem mudança | `prohibited-terms.test.ts`, `real-lint.test.ts`, `lint-rules`, `middleware.test.ts` (CSP inteira), `theme-script-guard.test.ts`, `h1-guard.test.ts` | verdes, arquivos sem mudança |
| Casos do `verify.sh` | `playwright test --list` sobre as pastas do `verify.sh` | **111 testes em 32 arquivos** (referência 111); nenhum caso da base apagado; `scripts/verify.sh` sem diff |

`pnpm` não está no PATH (o mesmo desvio da U1 e da U2): os comandos rodaram pelos binários de `apps/web/node_modules/.bin` e por `node scripts/check-api-types.mjs`; o Maven pelo `apps/api/mvnw`. O `apps/admin` não foi tocado (só o `check:api` e o `tsc` rodaram nele); nenhum arquivo de `src/components/ui` mudou, então os testes de paridade não precisaram rodar à parte (rodaram na suíte inteira do web, verdes).

## Testes deixados para a CI

- Os specs de ponta a ponta ajustados e o `verify.sh` inteiro: só rodam na CI (jobs `smoke` e `e2e`), pela regra do `project.md` de 2026-12-12.
- A suíte inteira da API (`mvnw verify` com JaCoCo 80% mesclado): job `backend`, pelo limite de memória da máquina local.
- As capturas (`e2e-captures/captures.spec.ts`): conferidas pela leitura do código; as esperas de W05 (`bot-create-step`) e W06 (`wizard-step`) com `toBeVisible` continuam valendo, porque o h2 `sr-only` tem caixa de 1 × 1 px. O run nos dois temas fica para o fim do intent.

## Conferências do diff

Sem mudança em `package.json`, `pnpm-lock.yaml`, `pom.xml`, `.github/workflows/`, `scripts/verify.sh`, `scripts/load/` e `apps/admin`. Nenhum `style`, nenhuma mudança na CSP, nenhum `<style>` novo, nenhum `*messages.ts` novo. Nada foi commitado.

## Pendências do fundador que continuam abertas (da U2)

- Pôr a opção `charts` com a busca no `load-test.yml` (texto pronto no `code-summary.md` da U2, seção 1) e rodar o cenário no SHA final antes da publicação.
- O passo `node:test` dos cenários de carga no job `frontend` do `ci.yml` (texto pronto da U2, seção 2).
- Subir o `timeout-minutes` do job do `captures.yml` de 90 para 180 antes do run nos dois temas.
- O desvio 3 da U2 (títulos "Simulado · PAPER" e "Real · carteira do bot") vai à comparação lado a lado do fim do intent.

A U3 não acrescenta pendência de workflow nem linha ao `verify.sh`.

## Prova do ponto de controle

O run verde do `ci` do commit (jobs `smoke` e `e2e`, mais `backend` e `contract`, porque a Unit muda a API), com a árvore limpa fora dos registros do AI-DLC e o commit no remoto, conferido por `bash scripts/verify-checkpoint.sh`. O commit e o push são do fundador; o SHA e o número do run entram aqui depois.

## Dinheiro, segurança e jurídico

- **Dinheiro.** Nenhum cálculo de P&L novo: os cartões mostram valores que as leituras já traziam. PAPER e REAL nunca somados (testes de blocos, cartões e linha). O REAL continua formatado só por `features/real/money.ts`. Entrou `formatUsdAmount` (PAPER, texto decimal, sem ponto flutuante). A falha de `getPnl` no detalhe deixou de virar zero posições e passou a ser erro do cartão; "Ordens PAPER" lê o `total`, nunca o tamanho da página.
- **Segurança.** `selectionKind` é só leitura, opcional e tratado como dado não confiável no app; o tenant continua do contexto de autenticação (`BotRoutesIT` e `RouteRegistryTest` verdes). Nada vai ao `localStorage` nem ao `sessionStorage`. CSP, dependências e testes de guarda sem mudança.
- **Jurídico.** Os textos dos termos, da política e do aviso de risco continuam vindo da API, como texto, sem mudança; o convite continua mostrando o texto por extenso antes das duas caixas, e o aceite continua sobre o texto mostrado. Mudaram só rótulos em volta: a frase de segurança do convite passou ao texto do canvas, "Nunca pedimos sua frase secreta nem sua chave privada." (sai "Desconfie de qualquer tela que peça."), como o plano aprovado pede; a abertura do novo aceite e os nomes dos links seguem o canvas. A conta deixou de mostrar "Modo REAL: indisponível no beta" (desvio nº 11 e BR6.2) e continua sem nenhuma ação do REAL.

## Assumptions & Open Questions

- A decisão 4 (linha do ciclo com a data) e a decisão 5 ("7 dias" e "30 dias") ficam para a comparação lado a lado do fim do intent; mudar uma delas é uma linha do catálogo.

## Casos instáveis no `ci` do commit `a496d1b`

No run 49551928548, o job `e2e` falhou por tempo de espera (30 s) em dois casos que passaram no `smoke` do mesmo commit: `u4-admin-width` ("the menu opens the navigation in its side panel…", espera `status-guests`) e `zz-paper-real-unico` ("U3 8. at 360 px no new screen scrolls sideways"). O fundador escolheu repetir só o `e2e` (2026-12-15), e a repetição passou. Pela prática do time, teste instável é defeito: os dois casos ficam registrados aqui para investigar a espera antes do fim do intent.
