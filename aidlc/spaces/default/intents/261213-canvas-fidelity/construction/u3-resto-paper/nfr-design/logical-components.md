# Componentes lógicos — U3 `u3-resto-paper`

Base: `performance-design.md` e `security-design.md` desta pasta, `functional-design/frontend-components.md`, `functional-design/rules.md` (BR1.8, BR2.6, BR4.4, BR5.6, BR5.7), `inception/domain-design/components.md` (`WebPaperScreens`) e `inception/contract-design/contract-summary.md` (C3 a C6) [desc] [scope].

A U3 não cria serviço, fila, tabela nem recurso de infraestrutura. Os "componentes" são módulos do `apps/web` e um record do módulo `bots` da API. O raio de impacto de uma falha no navegador é a tela que usa o módulo; no servidor, são os cinco chamadores de `BotSummaryView.of`. O `apps/admin` não muda.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## Inventário

| Componente | Arquivos | Muda | Teste que guarda |
|---|---|---|---|
| BotSummaryContract (API) | `apps/api/.../bots/application/BotSummaryView.java`; `openapi-guest.yaml` gerado | campo opcional `selectionKind` com `allowableValues` | `GuestOpenApiContractTest` (caso novo), `BotSummaryModeTest` (três tipos, rascunho novo, `allowableValues` igual ao enum), `U5OpenApiContractTest`, `U9OpenApiContractTest`, `BotRoutesIT`, `RouteRegistryTest` |
| GuestApiTypes (web) | `apps/web/src/lib/api/schema.d.ts` (gerado) | `selectionKind?` no `BotSummary` | `check:api` dos dois apps; `tsc` |
| SelectionKindParser | `apps/web/src/features/bots/selection-kind.ts` (novo, puro); `SelectionStep.tsx` (`kindOf` passa a usá-lo) | `parseSelectionKind` sobre o `SelectionKind` de `guest-api.ts`, usado pela lista, pelo `kind` do endereço e pelo `kindOf` | `selection-kind.test.ts`; exaustividade no `tsc` |
| LiveEnvelope (sem mudança) | `apps/web/src/features/dashboard/envelopes.ts` | nada; descarta o campo | caso novo em `envelopes.test.ts` |
| BotListScreen | `features/bots/BotList.tsx`, `BotModeFilter.tsx` | linha de controles, coluna "Seleção", "Abrir"/"Retomar", sem `listIntro` | `BotList.test.tsx` (uma `listBots`, nenhum `getBot`), `BotListTable.test.tsx`, `BotModeFilter.test.tsx` |
| WizardChrome | `features/bots/WizardStepList.tsx`, `SelectionKindField.tsx` (novos) | lista "Etapas" e grupo do tipo | `WizardStepList.test.tsx`, `SelectionKindField.test.tsx` (sem `style`, `aria-current`, `wizard-kind-*`) |
| BotCreateForm | `features/bots/BotCreate.tsx`, `ModeStep.tsx` | tipo na etapa 1, `kind` no endereço, foco no "Simulado" | `BotCreate.test.tsx` (nada no armazenamento), `bot-create-origin.test.tsx`, `ModeStep.test.tsx` |
| BotWizardFlow | `features/bots/BotWizard.tsx`, `SelectionStep.tsx` | cinco etapas, leitura única por `useRef`, `router.replace` | `BotWizard.test.tsx` (uma `getBot` por carga; gravações por botão), `WizardSteps.test.tsx`, `SelectionStep.test.tsx` |
| BotDetailScreen | `features/bots/BotDetail.tsx`, `BotSummaryCards.tsx` (novo), `LastCycleTokens.tsx`; sai `DetailShortcuts.tsx` | seção "Estado do bot", cartões com quatro estados, `listBotTrades` sobe ao detalhe | `BotDetail.test.tsx`, `BotSummaryCards.test.tsx`, `LastCycleTokens.test.tsx` |
| PnlScreenBlocks | `features/pnl/PnlScreen.tsx`, `PeriodSelector.tsx`, `PnlModeBlock.tsx` | "P&L PAPER", segmento, cartão "Taxas" só no PAPER, linha de taxas do REAL | `PnlScreen.test.tsx`, `PnlModeBlock.test.tsx`, `PnlModeBlockVariants.test.tsx` |
| MoneyFormat (sem mudança) | `features/pnl/money-format.ts`, `features/real/money.ts` | nada; os cartões só chamam | `real-lint.test.ts`, `lint-rules.test.ts` |
| AccountScreen | `features/account/AccountScreen.tsx`, `features/data-requests/` | h2 "Seus dados", ordem da lista, rótulos LGPD | `AccountScreen.test.tsx`, `DataRequests.test.tsx` |
| PublicLegalScreens | `features/auth/InviteScreen.tsx`, `features/reacceptance/`, `features/legal/` | layout e frases da Q11 e Q12; grade "Nesta página" | `InviteScreen.test.tsx`, `ReacceptanceScreen.test.tsx`, `components.test.tsx`, `LegalDocument.test.tsx`, `LegalLayout.test.tsx` |
| TextCatalogs | os catálogos da lista `CATALOGS` (nenhum novo) | textos novos | `prohibited-terms.test.ts` |
| E2E e capturas | specs da tabela "Casos afetados"; `e2e-captures/captures.spec.ts` se a espera mudar | textos e ausências | os próprios specs no `verify.sh`; run do fim do intent |
| CSP e script do tema (sem mudança) | `src/middleware.ts`, `lib/theme/ThemeScript.tsx` | nada | `middleware.test.ts`, `theme-script-guard.test.ts` |

## Isolamento e raio de impacto

- **Servidor:** o `selectionKind` vive só no `BotSummaryView.of(Bot, Instant)`, função pura do bot já carregado. Os cinco chamadores são `BotController` (lista), `DashboardMarkPoller` (canal ao vivo), `BotCommandService` (corpo idempotente dos comandos), `BotDeletionService` (resposta da exclusão e do desfazer) e `BotDtos.BotDetailDto.of` (detalhe). O `BotDetailDto` não ganha `selectionKind`: ele copia os campos do resumo um a um, e o detalhe já traz o tipo em `tokenSelection.kind`, que o app lê pelo `kindOf`; o `GuestOpenApiContractTest` confere a ausência no `BotDetail`. Uma falha em `of` derruba os cinco, e por isso o `BotSummaryModeTest` monta o resumo dos três tipos e do rascunho novo sem banco. Não há consulta nova, então não há falha nova de banco nem de tempo.
- **Contrato:** o campo é opcional; um cliente antigo, uma resposta idempotente guardada antes da implantação ou o painel continuam funcionando, e o app mostra "desconhecido".
- **Navegador:** cada tela é independente; o maior raio é o `BotDetail`, que agora guarda as cargas dos cartões e entrega a página de ordens ao `TradesPanel`. Cada cartão tem o próprio erro e o próprio "Tentar de novo", então a falha de uma leitura não esconde as demais nem vira zero.
- **Modos:** PAPER e REAL continuam em ramos separados do `PnlModeBlock` e do `BotSummaryCards`; nenhum componente recebe os dois.
- **Fica de fora:** `apps/admin`, worker, TxSigner, banco, migrações, `scripts/load/` e `.github/workflows/`.

## Assumptions & Open Questions

None.
