# Desenho de segurança — U3 `u3-resto-paper`

Base: `construction/u3-resto-paper/nfr-requirements/security-requirements.md` (NFR15.1 a NFR15.8, NFR14.1 a NFR14.3, NFR12.1 a NFR12.4, NFR13.4 e a tabela "Ameaças consideradas"), `tech-stack-decisions.md`, `functional-design/rules.md` (BR1.4, BR1.6, BR1.8, BR2.5, BR2.6, BR2.13, BR3.2, BR4.4, BR5.2, BR5.5 a BR5.7, BR6.2 a BR6.5, BR7.2 a BR7.5, BR8.1, BR9.3), as decisões do fundador de 2026-12-14 (Q4 a Q12 e Q17 a Q20 do desenho funcional; desvios nº 24 a nº 33) e `inception/contract-design/contract-summary.md` (C3, C5, C6), conferidos no código do commit `abaf309`: `apps/api/.../bots/application/BotSummaryView.java`, `decision/api/SelectionKind.java`, `bots/web/DashboardMarkPoller.java`, `bots/application/BotCommandService.java`, `contract/GuestOpenApiContractTest.java`, `apps/web/src/features/dashboard/envelopes.ts`, `lib/api/guest-api.ts`, `content/prohibited-terms.test.ts` (lista `CATALOGS`), `features/pnl/money-format.ts`, `features/real/money.ts` e `features/reacceptance/LegalSummary.tsx` [desc] [scope].

A U3 não toca autenticação, sessão, tenant, limites, ordens, ledger, P&L calculado, carteira, TxSigner nem REAL. O desenho cobre quatro superfícies: o campo `selectionKind` (servidor, contrato, canal ao vivo, corpo idempotente e app), a separação PAPER/REAL e o `unknown` nas telas que ganham cartões, os textos legais e de dados pessoais, e o navegador (CSP, estilo, links e dependências). Cada controle tem um teste ou regra que reprova; os que dependem só de revisão estão listados no fim.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- As decisões citadas como "Q4" a "Q20 do desenho funcional" estão em `construction/u3-resto-paper/functional-design/functional-design-questions.md`.

## Campo `selectionKind`: do servidor à tela

Caminho do dado: `Bot.selection()` (JSONB da linha `bot`, já filtrada pelo tenant) → `BotSummaryView.of` → os cinco chamadores de `of` (`BotController` na lista `GET /api/v1/bots`, `DashboardMarkPoller` no canal ao vivo, `BotCommandService` no corpo guardado pelo `IdempotencyGuard`, `BotDeletionService` na resposta da exclusão e do desfazer, e `BotDtos.BotDetailDto.of`, que usa o resumo só para copiar campos ao `BotDetail`) → `lib/api/schema.d.ts` gerado → `BotList` (coluna "Seleção") e, no painel, `envelopes.ts`, que descarta o campo.

| Requisito | Desenho | Controle |
|---|---|---|
| NFR15.2 | No record, depois de `deletionKind`: `@Schema(allowableValues = {"DISCOVERY", "CUSTOM_RULES", "TOKENS"}, description = "261213-canvas-fidelity U3 (BR1.8): tipo da seleção, calculado na leitura")` sobre `String selectionKind`, sem `requiredMode = REQUIRED`, como `deletionKind`. Valor: `bot.selection().kind().name()`; o `TokenSelection` nunca é nulo (o construtor de `Bot` troca nulo por `TokenSelection.empty()`), então o campo sai sempre preenchido no servidor de hoje. Só o nome do enum sai: nem `tokens`, nem `rules`, nem a versão do filtro. O `openapi-guest.yaml` e o `schema.d.ts` do web entram no mesmo commit. | `GuestOpenApiContractTest`, no método que já confere `deletionKind`: `selectionKind` nas `properties` do `BotSummary` e ausente das do `BotDetail`, fora de `required`, e o `enum` do campo igual a `DISCOVERY`, `CUSTOM_RULES`, `TOKENS` (`containsExactlyInAnyOrder`); `U5OpenApiContractTest` e `U9OpenApiContractTest` verdes sem caso novo; `check:api` dos dois apps |
| NFR15.2 — lista fechada do enum | Os valores do `allowableValues` copiam o enum `decision.api.SelectionKind`. Se o enum ganhar um valor, o contrato mentiria. | caso novo no `BotSummaryModeTest`: lê por reflexão o `@Schema` do componente `selectionKind` do record e compara o `allowableValues` com `SelectionKind.values()`; um valor novo no enum reprova |
| NFR15.3 | Nada muda no caminho de autorização: a lista, os comandos e o canal ao vivo continuam com o `TenantScope` do contexto de autenticação, e a rota `GET /api/v1/bots` continua no `tenancy/route-registry.yml` com o `negativeTest` `BotRoutesIT#anotherPersonsBotIsNotFoundOnEveryRoute`. Nenhum log, métrica ou auditoria nova recebe o campo. O corpo idempotente passa a guardar o enum; uma resposta repetida, guardada antes da implantação, volta sem o campo e cai no "desconhecido" do NFR15.4. | `BotRoutesIT` e `RouteRegistryTest` sem mudança; `BotSummaryModeTest` com os três tipos e o rascunho novo (`DISCOVERY`); revisão do diff (nenhum `log.`/`metrics` novo com a seleção) |
| NFR15.4 — lista | Função pura nova `parseSelectionKind(value: unknown): SelectionKind | null` em `src/features/bots/selection-kind.ts`. O tipo é o `SelectionKind` que `lib/api/guest-api.ts` já exporta (linha 990, `NonNullable<BotTokenSelection['kind']>`); a lista fechada `SELECTION_KINDS` é `readonly SelectionKind[]` com verificação de exaustividade, e uma igualdade de tipos confere que `NonNullable<BotSummary['selectionKind']>` é o mesmo `SelectionKind`, então um valor novo em qualquer dos dois no `schema.d.ts` gerado reprova o `tsc`. A mesma função serve aos três usos: a célula "Seleção" da lista (`null` vira "desconhecido" no selo neutro; os demais, o rótulo do catálogo), o `kind` do endereço do assistente e o primeiro ramo do `kindOf` de `SelectionStep.tsx`, que passa a chamá-la e mantém a inferência de hoje por tokens e regras só para a seleção gravada (o `BotSummary` não traz tokens, então a lista nunca infere). Ausente, nulo ou fora da lista nunca vira vazio nem um tipo inventado. | `selection-kind.test.ts` (três valores, ausente, `null`, `"OTHER"`, número); `SelectionStep.test.tsx` (o `kindOf` com os mesmos resultados de hoje); `BotListTable.test.tsx` (item sem o campo e com valor inválido mostram "desconhecido"); `tsc` na CI |
| NFR15.4 — painel | `botSummary` de `envelopes.ts` continua montando o objeto campo a campo (como já faz com `deletionKind` e `draftStep`), então o `selectionKind` do canal ao vivo é descartado sem erro e sem `InvalidEnvelope`. | caso novo em `envelopes.test.ts`: envelope com `selectionKind: 'TOKENS'` e com `selectionKind: 'XYZ'` passa e o resultado não tem a chave |
| NFR15.4 — endereço do assistente | `kind` do endereço passa pela mesma `parseSelectionKind`; só vale com a seleção gravada vazia; lido uma vez (`useRef`) e tirado do endereço por `router.replace` depois do passo 1. `chain` e `mint` seguem o `scannerToken` de hoje e a API valida o mint ao gravar o passo 1 (C6, sem mudança). O `kind` montado pelo `BotCreate` vem do estado da tela, nunca de texto da pessoa. | `BotWizard.test.tsx` (`kind=XYZ` ignorado; `kind` ignorado com a seleção gravada com tokens; `router.replace` sem os três); `bot-create-origin.test.tsx` (`kind` repassado só com os três valores) |
| NFR15.1 | Os guardas `real-lint.test.ts`, `lint-rules.test.ts`, `guest-bundle-test.mjs` e `prohibited-terms.test.ts` não são editados. O tipo escolhido na etapa 1 fica só em `useState` do `BotCreate`; nada vai para `localStorage` nem `sessionStorage`. Nenhuma chamada nova ao REAL. | caso novo em `BotCreate.test.tsx`: depois de escolher o tipo, `window.localStorage.length` e `window.sessionStorage.length` iguais a 0, e recarregar (nova montagem) volta ao padrão; os quatro guardas verdes na CI |
| NFR15.5 | Nenhuma variável nova, nenhum `NEXT_PUBLIC_*`, nenhum segredo. | Gitleaks no pré-commit e no `security`; `security` sem achado Crítico ou Alto novo no SHA |

## PAPER e REAL separados e `unknown` nunca zero

| Requisito | Desenho | Controle |
|---|---|---|
| NFR15.6 | O `BotSummaryCards` recebe o `market` do bot e decide os cartões: PAPER com quatro cartões em US$; REAL só "P&L" em SOL. O `PnlModeBlock` continua um componente por modo: o cartão "Taxas" existe só no ramo `PAPER` (lê `block.fees`), e a linha de taxas do REAL (`block.feesLamports`) continua só no ramo `REAL`, no lugar de hoje. Nenhum componente recebe os dois blocos ao mesmo tempo, e nada no servidor muda nas listas fechadas do `NeverSumModesArchitectureTest` e do `ModeBoundaryArchitectureTest`. | `PnlModeBlock.test.tsx` (bloco PAPER sem "SOL", bloco REAL sem "US$", "Taxas" só no PAPER); `BotDetail.test.tsx` (REAL com um cartão, sem "Posições abertas"); `BotList.test.tsx`; `zz-paper-real-unico`; os dois testes de arquitetura sem mudança na lista |
| NFR15.7 | O cartão REAL usa os componentes `Sol`/`formatSol` de `features/pnl/money-format.ts`, que delegam a `features/real/money.ts` (o único lugar com `bigint`). O `BotSummaryCards` e os cartões do P&L recebem o texto decimal ou os lamports como string e não fazem conta; `src/components/ui` não formata valor. | `real-lint.test.ts` (bigint fora de `money.ts` reprova) e `lint-rules.test.ts`, sem mudança |
| NFR15.8 | Cada cartão novo tem quatro estados distintos: carregando, erro (com "Tentar de novo"), `unknown` ("desconhecido (motivo)" no selo neutro) e valor. A falha de `getPnl` vira `error` (fim do `setPositions([])` do `catch`); "Ordens PAPER" lê `page.total`, nunca `items.length`; o "Taxas" mostra "desconhecido" quando `block.fees` falta ou não passa no `usdSign` (decimal inválido). `LastCycleTokens` mantém as seis colunas de hoje. | `BotDetail.test.tsx` (`getPnl` rejeitada sem "0"; `total: 120` com um item mostra "120"); `PnlModeBlock.test.tsx` e `PnlModeBlockVariants.test.tsx` ("Taxas" ausente e inválido); `LastCycleTokens.test.tsx`; `zz-discovery-paper` |

## Textos legais, dados pessoais e catálogo

| Requisito | Desenho | Controle |
|---|---|---|
| NFR14.1 | Todo texto novo vai para catálogos já presentes na `CATALOGS` do `prohibited-terms.test.ts`: `features/bots/messages.ts` (etapas, "Etapas", rótulos e descrições dos tipos, "Seleção", "ciclo a cada 5 min", "Estado do bot", cartões e "Tentar de novo: …"), `features/bots/mode-messages.ts` ("Bots PAPER"), `features/pnl/mode-messages.ts` ("P&L PAPER", "Tudo", "Taxas", cartões), `lib/i18n/messages.ts` (`messages.account`, `messages.invite`), `features/reacceptance/messages.ts` ("(abre em outra aba)", abertura), `features/legal/messages.ts` ("Nesta página") e `features/data-requests/messages.ts` (rótulos LGPD). Nenhum `*messages.ts` novo: a `selection-kind.ts` só lê o catálogo e não guarda texto. | `prohibited-terms.test.ts` (varredura e o guarda que reprova um `*messages.ts` fora da lista) |
| NFR14.2 | Termos, política e aviso de risco continuam vindo da API e renderizados como texto de React; `ThemeScript.tsx` continua o único arquivo com `dangerouslySetInnerHTML`. No convite, `invite-terms` e `invite-risk` continuam por extenso antes das duas caixas; `TermsConsentBoxes` não muda; versão, data e texto aceito continuam na conta e no novo aceite. As frases novas são as decididas na Q11 e na Q12. | `theme-script-guard.test.ts`; `InviteScreen.test.tsx` (ordem: textos antes das caixas; botão desabilitado até as duas); `ReacceptanceScreen.test.tsx`, `reacceptance/components.test.tsx`, `AccountScreen.test.tsx`, `LegalDocument.test.tsx`; specs `u3-identity-access`, `reacceptance`, `legal-documents` |
| NFR14.3 | O `select` nativo `data-request-type` troca só os rótulos; os `value` continuam `ACCESS`, `CORRECTION`, `DELETION`, `OTHER`; `maxLength` 1 000, `intro` e `detailsHelp` sem mudança; a conta perde `account-real-mode` e "Conta criada em", sem ação nova. | `DataRequests.test.tsx` (valores enviados iguais); `AccountScreen.test.tsx` (`account-real-mode` ausente); specs `data-requests` e `u3-identity-access` |

## Navegador: CSP, estilo, links e dependências

| Requisito | Desenho | Controle |
|---|---|---|
| NFR12.1 | `apps/web/src/middleware.ts` e `apps/admin/src/middleware.ts` não mudam. | teste da CSP inteira de cada `middleware.test.ts` (o da U1), sem mudança |
| NFR12.2 | Realce da etapa, segmento, grade legal e h2 `sr-only` em classes e atributos (`aria-current`, `data-*`, `sr-only`, `xl:grid-cols-[16rem_minmax(0,70ch)]`); nenhum `style`. | ESLint (`react/forbid-dom-props`, `react/forbid-component-props`); em cada teste dos componentes novos e mudados, `container.querySelectorAll('[style]')` com tamanho 0 |
| NFR12.3 | Os diálogos de hoje (exclusão, encerrar, apagar rascunho, editar seleção, editar limites, confirmação do REAL) continuam com o nonce de `x-nonce`; nenhum `<style>` novo. | spec `csp-radix` e os specs das telas nos jobs `smoke` e `e2e` |
| NFR12.4 | Links internos por `next/link` (`/bots/…`, `/pnl`, `/conta`, `/termos`, `/privacidade`); os de `LegalSummary` e os do convite que abrem outra aba mantêm `target="_blank"` e `rel="noopener noreferrer"`, com "(abre em outra aba)" em `span.sr-only`. | `ReacceptanceScreen.test.tsx`, `reacceptance/components.test.tsx`, `InviteScreen.test.tsx` (`href`, `target`, `rel`) |
| NFR13.4 | Nenhum pacote novo nos dois `package.json` nem no `pom.xml`; `openapi-typescript` 7.9.1 já está em `devDependencies`. | `real-lint.test.ts` dos dois apps; diff de `package.json`, `pnpm-lock.yaml` e `pom.xml` |

## Ameaças e controles

| Ameaça | Controle desenhado | Teste que reprova |
|---|---|---|
| Vazamento entre contas pelo campo novo | campo só no bot já filtrado pelo tenant; nenhuma consulta nova | `BotRoutesIT`, `RouteRegistryTest` |
| Contrato que mente sobre os valores | `allowableValues` igual ao enum | `BotSummaryModeTest` (reflexão) e `GuestOpenApiContractTest` |
| Cliente quebrado por campo novo | opcional; o painel descarta | `envelopes.test.ts`, `check:api` |
| Detalhe da seleção exposto | só o nome do enum | `GuestOpenApiContractTest` (tipo `string` com enum) e revisão |
| Endereço do assistente adulterado | lista fechada, só com seleção vazia, mint validado pela API | `BotWizard.test.tsx`, `bot-create-origin.test.tsx` |
| Soma de modos num cartão | componentes por modo | `PnlModeBlock.test.tsx`, `BotDetail.test.tsx`, `zz-paper-real-unico` |
| Falha ou preço ausente como zero | quatro estados por cartão | `BotDetail.test.tsx`, `PnlModeBlockVariants.test.tsx` |
| Texto legal alterado ou promessa de lucro | textos da API como texto; catálogos varridos | `InviteScreen.test.tsx`, `prohibited-terms.test.ts` |
| Estilo ou script injetado | CSP sem mudança, ESLint, nonce | `middleware.test.ts`, ESLint, `csp-radix` |

## Controles só de revisão

- **NFR15.1:** que os quatro guardas não foram editados é conferido no diff; a CI verde só mostra que passam.
- **NFR15.3:** que nenhum log, métrica ou auditoria grava a seleção é conferido no diff de `bots/`.
- **NFR15.7:** que os componentes novos não fazem conta com valores é conferido no diff; o `real-lint.test.ts` só pega `bigint` fora de `money.ts`.
- Os demais controles desta página têm um teste que reprova.

## Assumptions & Open Questions

None.
