# Instruções dos testes de unidade — U3 `u3-resto-paper`

Base: `code-generation-plan.md` desta pasta (Testing Contract, estratégia `standard`), `nfr-design/` (`performance-design.md`, `security-design.md`, `logical-components.md`), `infrastructure-design/cicd-pipeline.md` (comandos antes do push), `functional-design/rules.md` (tabela "Casos afetados (BR9.1)") e `team.md` (Testing Posture) [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## Ferramentas

- API: JUnit 5 e AssertJ pelo Maven wrapper de `apps/api`, com a configuração de hoje (Surefire para os testes de unidade, Failsafe para os `*IT`, JaCoCo com piso de 80% de linhas nos dois juntos). O `BotRoutesIT` usa Testcontainers e precisa de Docker local; sem ele, fica para o job `backend` da CI, e o resumo da Unit registra isso. Nenhuma configuração muda.
- `apps/web`: Jest com Testing Library, com a configuração de hoje; sem exclusão nova em `collectCoverageFrom` e com `coverageThreshold.global.lines = 80`.
- Tipos gerados: `openapi-typescript` 7.9.1 (já em `devDependencies`) pelo `gen:api`, e `check:api` (`scripts/check-api-types.mjs`) nos dois apps.
- Playwright só na CI, no `verify.sh` (jobs `smoke` e `e2e`). O `verify.sh` e os specs de ponta a ponta nunca rodam na máquina local (`project.md`, 2026-12-12); a suíte de capturas roda só no workflow `captures`, no fim do intent.
- Se o `pnpm` não estiver no PATH, usar os mesmos binários de `node_modules/.bin` dentro de `apps/web` e `apps/admin` (desvio já registrado na U1).

## Comandos desta Unit

Comando que precisa rodar antes do primeiro teste novo (passo 1 do plano), com os testes de hoje que a U3 alcança:

```bash
sh apps/api/mvnw -B -ntp -f apps/api/pom.xml -Dtest='BotSummaryModeTest,GuestOpenApiContractTest' -Dsurefire.failIfNoSpecifiedTests=false test
pnpm --dir apps/web exec jest src/features/bots/BotList.test.tsx src/features/bots/BotWizard.test.tsx src/features/bots/BotDetail.test.tsx src/features/pnl/PnlModeBlock.test.tsx src/features/dashboard/envelopes.test.ts
```

Gerar o contrato e os tipos (passos 3 e 4), nunca à mão:

```bash
sh apps/api/mvnw -B -ntp -f apps/api/pom.xml -Dtest=GuestOpenApiContractTest -Dopenapi.write=true -Dsurefire.failIfNoSpecifiedTests=false test
pnpm --dir apps/web gen:api
pnpm --dir apps/web check:api
pnpm --dir apps/admin check:api
```

Os testes da Unit, depois de criados, na API:

```bash
sh apps/api/mvnw -B -ntp -f apps/api/pom.xml -Dtest='GuestOpenApiContractTest,U5OpenApiContractTest,U9OpenApiContractTest,BotSummaryModeTest,RouteRegistryTest' -Dsurefire.failIfNoSpecifiedTests=false test
sh apps/api/mvnw -B -ntp -f apps/api/pom.xml -Dit.test=BotRoutesIT -Dtest=none -Dsurefire.failIfNoSpecifiedTests=false verify
```

No `apps/web`:

```bash
pnpm --dir apps/web exec jest src/features/bots/selection-kind.test.ts src/features/bots/SelectionStep.test.tsx src/features/dashboard/envelopes.test.ts src/features/bots/BotList.test.tsx src/features/bots/BotListTable.test.tsx src/features/bots/BotScreens.test.tsx src/features/bots/BotModeFilter.test.tsx src/features/bots/WizardStepList.test.tsx src/features/bots/SelectionKindField.test.tsx src/features/bots/BotCreate.test.tsx src/features/bots/bot-create-origin.test.tsx src/features/bots/ModeStep.test.tsx src/features/bots/BotWizard.test.tsx src/features/bots/WizardSteps.test.tsx src/features/bots/BotDetail.test.tsx src/features/bots/BotSummaryCards.test.tsx src/features/bots/LastCycleTokens.test.tsx
pnpm --dir apps/web exec jest src/features/pnl/PnlScreen.test.tsx src/features/pnl/PnlScreenViews.test.tsx src/features/pnl/PeriodSelector.test.tsx src/features/pnl/PnlModeBlock.test.tsx src/features/pnl/PnlModeBlockVariants.test.tsx
pnpm --dir apps/web exec jest src/features/account/AccountScreen.test.tsx src/features/data-requests/DataRequests.test.tsx src/features/auth/InviteScreen.test.tsx src/features/reacceptance/ReacceptanceScreen.test.tsx src/features/reacceptance/components.test.tsx src/features/legal/LegalDocument.test.tsx src/features/legal/LegalLayout.test.tsx src/features/legal/LegalPage.test.tsx
pnpm --dir apps/web exec jest src/content/prohibited-terms.test.ts src/middleware.test.ts
```

Os guardas que a U3 alcança rodam sem mudança nos próprios arquivos (passo 19): `prohibited-terms.test.ts`, `real-lint.test.ts`, `lint-rules.test.ts`, `theme-script-guard.test.ts` e `middleware.test.ts` do `apps/web`. Os de paridade (`apps/web/src/app/theme.test.ts`, os de `src/components/ui` e `apps/admin/src/lib/theme/parity.test.ts`) só rodam se algum arquivo de `src/components/ui` mudar.

O piso de 80% é conferido com a suíte inteira de cada parte, que é o comando da CI; ela também roda localmente antes do push (passo 19):

```bash
sh apps/api/mvnw -B -ntp -f apps/api/pom.xml verify
pnpm --dir apps/web exec jest --coverage
pnpm --dir apps/web lint
pnpm --dir apps/web format:check
pnpm --dir apps/web typecheck
```

## Volume e cobertura

- Estratégia `Standard`: de 5 a 8 testes por componente. Componentes da U3: `BotSummaryView` (`BotSummaryModeTest`), o contrato guest (`GuestOpenApiContractTest`), `parseSelectionKind`, o canal ao vivo (`envelopes.ts`, só o caso novo), `BotList`, `WizardStepList`, `SelectionKindField`, `BotCreate`, `BotWizard`, `BotDetail`, `BotSummaryCards`, `LastCycleTokens`, `PeriodSelector`, `PnlModeBlock`, `PnlScreen`, `AccountScreen`, a seção de pedidos LGPD, `InviteScreen`, `ReacceptanceScreen` com `LegalSummary` e `LegalDocument`.
- Testes obrigatórios por risco que a U3 alcança: separação entre REAL e PAPER (nenhum bloco, cartão ou linha soma os modos; o REAL só com o cartão "P&L"; "Taxas" só no PAPER); dado ausente como "desconhecido" e nunca zero (inclusive falha de `getPnl` como erro e "Ordens PAPER" pelo `total`); isolamento entre contas na rota da lista (`BotRoutesIT`, `RouteRegistryTest`, sem mudança); a lista fechada do contrato (`allowableValues` igual ao enum, `selectionKind` fora de `required` e ausente do `BotDetail`).
- Contagem de chamadas: `listBots` uma vez e `getBot` nunca na lista; `getBot` uma vez no assistente mesmo com o endereço mudando; nenhuma `saveBotDraft` no `wizard-next-2` nem no "Voltar", duas no `wizard-next-3`; `listBotTrades` com `{ limit: 1 }` uma vez por abertura e uma por comando, nunca no REAL; uma leitura por modo no P&L, nenhuma do período anterior.
- Nenhum caso existente é apagado; os ajustes seguem a tabela "Casos afetados (BR9.1)" e entram na lista do resumo da Unit. Os casos de `DetailShortcuts.test.tsx` passam ao `BotDetail.test.tsx` antes de o arquivo sair. Os specs do `verify.sh` ficam em 111 casos ou mais.
- Piso de 80% de linhas no backend (JaCoCo) e no `apps/web` (Jest), sem reduzir o piso nem acrescentar exclusão.

## Simulações e dados de teste

- API: o `BotSummaryModeTest` monta o `Bot` em memória, sem Spring nem banco, com seleções fictícias dos três tipos e o rascunho novo (`TokenSelection.empty()`); relógio fixo passado em `of(bot, now)`; o caso de reflexão lê a anotação `@Schema` do componente do record. Nenhum mint nem carteira real.
- `apps/web`: o cliente da API é simulado como nos testes de hoje (`listBots`, `getBot`, `saveBotDraft`, `getPnl`, `getPnlByMode`, `listBotTrades`, os de conta, convite, novo aceite e documentos legais), com as fixtures de `features/bots/fixtures.ts`, `features/pnl/fixtures.ts` e `features/legal/fixtures.ts` acrescidas de `selectionKind` quando o caso pede; o `next/navigation` é simulado para conferir `router.replace` sem `kind`, `chain` e `mint` e para mudar `useSearchParams` e `useParams` sem remontar; respostas rejeitadas simulam a falha de `getPnl` e de `listBotTrades`; `localStorage` e `sessionStorage` do jsdom são conferidos vazios.
- Valores do REAL nas fixtures em lamports como string, formatados só por `money.ts`; valores do PAPER em decimal como string; nenhum ponto flutuante.
- Nenhum teste usa rede real, devnet, mainnet nem chave real.

## Assumptions & Open Questions

None.
