# Resumo de build e testes — intent `261216-web-canvas-fidelity`

Escopo `mvp`, Test Strategy `Standard`, Units `u1-base`, `u2-painel-scanner`, `u3-resto-paper` e `u4-real`. SHA final do código: `7729996` (antes da validação manual do fundador: `af02447`).

## Situação geral

- **Build:** verde. Run `ci` 50694335267 com os 7 jobs verdes (o `backend` repetido uma vez pelo teste instável `KillSwitchRaceIT`) e run `security` 50694335223 verde no SHA final; antes da validação manual, run `ci` 50193142200 e `security` 50193142239 no `af02447`; `tsc --noEmit` local limpo nos dois apps.
- **Testes:** nenhuma falha. CI (run 50694335267): Jest web 2110, Jest admin 844, API 3037 + 2127, TxSigner 244 + 17, contrato 37, `node:test` 164, Playwright 112 no `smoke` e 112 no `e2e`. Local: os comandos deduplicados das quatro Units, todos verdes (ver `test-results.md`).
- **Resultado da etapa:** falha pelo predicado da etapa, porque 22 metas aplicáveis estão `Unverified`, todas à espera do run completo do `captures` (com a tabela por tela). O run do cenário `u5` aconteceu (run 50212501866) e foi aceito pelo fundador em 2026-12-18. A validação manual do fundador (2026-12-20) conferiu as telas no ambiente local, mas não substitui o run do `captures` nos dois temas e três motores.

## Tipos de teste gerados

| Arquivo | Conteúdo |
|---|---|
| `build-instructions.md` | instalação, build, verificação e problemas conhecidos |
| `integration-test-instructions.md` | fronteiras entre módulos, contrato, paridade web ↔ admin e a pilha de ponta a ponta |
| `performance-test-instructions.md` | cenário `u5` (metas da U2 e da U3) e o portão de publicação |
| `security-test-instructions.md` | varreduras da CI e testes de segurança por risco |
| `test-results.md` | resultados, contagem de casos e diagnóstico da falha |
| `cross-unit-traceability.md` | cobertura final por ID |

## Cobertura esperada por Unit

| Unit | Esperado | Medido |
|---|---|---|
| U1 | kit do canvas e filtro do `captures` ≥ 90% de linhas; app ≥ 80% | kit 98,76%; `screens.ts` 100% (resumo da U1); app 94,88% |
| U2 | código novo ≥ 90% (web e API); cada parte ≥ 80% | painel 91,85%, scanner 97,92%, kit 98,76%; classes novas da API (U2 e U3) 98,73% (390/395) |
| U3 | código novo ≥ 90% (web e API); cada parte ≥ 80% | bots 94,36%, P&L 95,57%, conta 100%, pedidos 99,28%, convite 98,36%, novo aceite 99,18%, legais 99,32%, `canvas-dialog` 92,3%, `not-found` 100%; API como acima |
| U4 | telas e componentes do REAL que mudaram ≥ 90% | de 90% (`ModalDialog`, `RealPnlCard`) a 100% por arquivo (resumo da U4, mesmo código do SHA final); `jest src/features/real` 346 verdes nesta etapa |

## Target Verification Matrix

Legenda da coluna Source: `TC` = `## Testing Contract` do `code-generation-plan.md` de cada Unit (igual nas quatro); `UTI` = `unit-test-instructions.md` da Unit; `NFR-P`/`NFR-S` = `nfr-requirements/performance-requirements.md` ou `security-requirements.md` da Unit; `US` = `inception/user-stories/stories.md`; `REQ` = `inception/requirements-analysis/requirements.md`; `FD` = `functional-design/rules.md` da Unit. "CI" = run `ci` 50193142200 no SHA `af02447`.

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| TC-COV-WEB | TC, `obligations.scope_floor`; `team.md` Piso de cobertura | `apps/web` ≥ 80% de linhas (Jest) | 94,88% (7223/7612) | CI job `frontend`, `jest --coverage` | build-and-test | Met |
| TC-COV-ADMIN | TC; `team.md` Piso de cobertura | `apps/admin` ≥ 80% de linhas | 92,99% (2256/2426) | CI job `admin` | build-and-test | Met |
| TC-COV-API | TC; `team.md` Piso de cobertura | API ≥ 80% de linhas (JaCoCo mesclado) | 92,78% (35064/37792); check aprovado | CI job `backend`, artefato `backend-coverage` (`jacoco.csv`) | build-and-test | Met |
| TC-COV-TXSIGNER | `team.md` Piso de cobertura | TxSigner ≥ 80% de linhas | check aprovado ("All coverage checks have been met"); percentual não impresso no log | CI job `txsigner` | build-and-test | Met |
| TC-CI-MERGE | TC, `obligations.scope_floor` ("Run the selected tests in CI before merge.") | testes selecionados rodam na CI antes do merge | CI Pipeline, later in this plan, sets up CI to run these tests before merge | `aidlc-state.md`: `ci-pipeline` `[ ]` EXECUTE | ci-pipeline | N/A |
| TC-VOLUME | TC, `obligations.strategy_volume` | 5 a 8 testes por componente; unitários mais integração nas fronteiras | 15 componentes do kit com 5 a 8 casos (contando `it.each`); ITs em todas as fronteiras novas da API | arquivos `components/ui/canvas/*.test.tsx`, `canvas-dialog.test.tsx`; lista de ITs em `test-results.md` | build-and-test | Met |
| TC-CI-GREEN | `team.md` Walking Skeleton (ponto de controle) e `project.md` Mandated | ponto de controle só com `ci` verde (jobs `smoke` e `e2e`) e commit no remoto | 7 de 7 jobs verdes; `smoke` e `e2e` com 112 passed | CI | build-and-test | Met |
| TC-SECURITY | `team.md` Segurança na CI | nenhum achado Crítico ou Alto | run verde | run `security` 50193142239 | build-and-test | Met |
| U1-COV90 | U1 UTI, Cobertura esperada | kit do canvas e filtro ≥ 90% de linhas | kit 98,76%; `screens.ts` 100% | cobertura local desta etapa; resumo da U1 | build-and-test | Met |
| U2-COV90 | U2 UTI, Cobertura esperada | código novo ≥ 90% (API e app) | API nova 98,73%; painel 91,85%; scanner 97,92% | `jacoco.csv` do CI; cobertura local desta etapa | build-and-test | Met |
| U3-COV90 | U3 UTI, Cobertura esperada | código novo ≥ 90% (API e app) | API nova 98,73%; telas da U3 de 92,3% a 100% | `jacoco.csv` do CI; cobertura local desta etapa | build-and-test | Met |
| U4-COV90 | U4 UTI, Cobertura esperada | telas e componentes do REAL que mudaram ≥ 90% | de 90% a 100% por arquivo | resumo da U4 (Step 13); `jest src/features/real` 346 verdes nesta etapa | build-and-test | Met |
| U1-NFR1.1 | U1 NFR-S | CSP sem mudança; nada de `style`; `<style>` só com nonce | ESLint limpo; `canvas-fidelity-slice` 5 casos verdes nos dois temas | CI `frontend` (lint), `smoke`, `e2e` | build-and-test | Met |
| U1-NFR1.2 | U1 NFR-S | sombras, raios e cores só do tema; nenhuma cor solta | `theme.test.ts` verde (guarda de cor e de sombra) | Jest local U1 (462 verdes); CI `frontend` | build-and-test | Met |
| U1-NFR1.3 | U1 NFR-S | script do tema é o único `dangerouslySetInnerHTML` | teste de guarda verde | CI `frontend` (2101 verdes) | build-and-test | Met |
| U1-NFR2.1 | U1 NFR-S | visual do admin sem mudança: paridade do kit e run completo do `captures` com o admin | `parity.test.ts` verde; run do `captures` não aconteceu | run do captures pendente, disparado pelo fundador | build-and-test | Unverified |
| U1-NFR2.2 | U1 NFR-S | variáveis novas com a mesma linha no admin; nenhum valor do admin muda | `theme.test.ts` verde | Jest local U1 e admin (236 verdes) | build-and-test | Met |
| U1-NFR3.1 | U1 NFR-S | texto e link 4,5:1, foco 3:1, nas duas paletas | teste de contraste verde | CI `frontend` | build-and-test | Met |
| U1-NFR3.2 | U1 NFR-S | `--btn-border` fora do 3:1 por decisão; `--input` mantém 3:1 | teste de contraste ajustado verde | CI `frontend` | build-and-test | Met |
| U1-NFR4.1 | U1 NFR-P | nenhuma tela rola para o lado em 360 px | specs de 320/360 px verdes (`csp-radix`, `zz-u2-screen-width`, `u3-real-csp`, `legal-documents`, `real-ui`) | CI `smoke`, `e2e` | build-and-test | Met |
| U1-NFR4.2 | U1 NFR-P | moldura e entrada seguem as pranchetas em 1280 e 360 px | run do `captures` não aconteceu | run do captures pendente, disparado pelo fundador | build-and-test | Unverified |
| U1-NFR7.1 | U1 NFR-P | run completo do `captures` cabe em 180 min; tempo no resumo | sem run | run do captures pendente, disparado pelo fundador | build-and-test | Unverified |
| U1-NFR9.1 | U1 NFR-S | Plus Jakarta Sans 500 local, OFL, lista fechada de 7 arquivos | `font-guard.test.ts` verde nos dois apps | Jest local U1 e admin | build-and-test | Met |
| U1-NFR9.2 | U1 NFR-P | fontes ≤ 122.880 bytes; peso 500 com `swap` | 113.420 bytes; teste verde | `font-guard.test.ts`, `layout.test.tsx`; resumo da U1 | build-and-test | Met |
| U1-NFR10.1 | U1 NFR-S | textos novos do catálogo, sem termos proibidos | `prohibited-terms.test.ts` verde | Jest local U1; CI `frontend`, `admin` | build-and-test | Met |
| U1-NFR10.2 | U1 NFR-S | o login não grava aceite | `LoginScreen.test.tsx` (não chama `acceptTerms`) verde | Jest local U1 | build-and-test | Met |
| U2-NFR1.1 | U2 NFR-S | CSP sem mudança; sem `style` | ESLint limpo; `canvas-fidelity-slice` verde | CI `frontend`, `smoke`, `e2e` | build-and-test | Met |
| U2-NFR3.1 | U2 NFR-S | contraste 4,5:1 e 3:1; estado com ponto e texto | contraste e Jest do painel verdes | CI `frontend`; Jest local U2 (520 verdes) | build-and-test | Met |
| U2-NFR4.1 | U2 NFR-P | painel e scanner sem rolagem lateral em 360 px | `csp-radix` (W1 a W3), `zz-pnl-chart` verdes | CI `smoke`, `e2e` | build-and-test | Met |
| U2-NFR4.2 | U2 NFR-P | painel e scanner seguem as pranchetas em 1280 px | sem run | run do captures pendente, disparado pelo fundador | build-and-test | Unverified |
| U2-NFR4.3 | U2 NFR-P | painel sem leitura por bot (`listBotTrades`) | teste do carregador verde | Jest local U2 | build-and-test | Met |
| U2-NFR5.1 | U2 NFR-S | casos apagados listados; descoberta ainda coberta | lista no resumo da U2; `DiscoverySelectionTest` e `TokenSelectionResolverTest` verdes | resumo da U2; CI `backend` | build-and-test | Met |
| U2-NFR8.1 | U2 NFR-P | `u5` com 20 pessoas, p95 ≤ 1 s por rota, contêiner < 900 MB | 20 pessoas; p95 `/api/v1/bots` 17 ms, `/api/v1/pnl/paper/equity` 8 ms, `/api/v1/pnl/by-mode` 28 ms; API no máximo 415 MB | relatório `docs/perf/u5-bots-decision-2026-12-18.md` do run `load-test` 50212501866 (`af02447`) | build-and-test | Met |
| U2-NFR8.2 | U2 NFR-P | relatório com pausas do GC e heap | 475 pausas, 1,338 s no total, maior 0,011 s; heap máximo 121 MB | relatório `docs/perf/u5-bots-decision-2026-12-18.md` do run `load-test` 50212501866 (`af02447`) | build-and-test | Met |
| U2-NFR8.3 | U2 NFR-P | run verde do `u5` no mesmo SHA antes de publicar | run 50212501866 reprovado só pelo portão NFR4.1 do intent `261201-bot-delete-discovery` (500 ciclos por grupo; saíram 120 e 144 em 1800 s); todas as medidas deste intent passaram | relatório `docs/perf/u5-bots-decision-2026-12-18.md` do run `load-test` 50212501866 (`af02447`); decisão do fundador em 2026-12-18 ("Aceitar e registrar") | publicação (fora do escopo `mvp`) | N/A |
| U2-NFR8.4 | U2 NFR-P | lista de bots com no máximo +2 consultas por página (1 e 100 bots) | `BotListLastOrderIT` 5 verdes | CI `backend` | build-and-test | Met |
| U2-NFR8.5 | U2 NFR-P | patrimônio em no máximo 2 consultas | `PaperEquityControllerIT` 7 verdes | CI `backend` | build-and-test | Met |
| U2-NFR8.6 | U2 NFR-P | índice parcial aditivo; `updated_at` de ordem confirmada não muda | `Migration0037IT` 3 e `LastConfirmedRealOrderByBotIT` 4 verdes (inclui `noWriteAfterTheConfirmationChangesTheUpdatedAtOfTheOrder`) | CI `backend` | build-and-test | Met |
| U2-NFR8.7 | U2 NFR-S | tenant e pessoa do contexto; outra conta nunca aparece | `LastPaperExecutionByBotIT`, `LastConfirmedRealOrderByBotIT`, `PaperEquityQueryIT` verdes | CI `backend` | build-and-test | Met |
| U2-NFR8.8 | U2 NFR-S | rota nova no registro com teste negativo | `RouteRegistryTest` 9 verdes | CI `backend` | build-and-test | Met |
| U2-NFR8.9 | U2 NFR-S | contrato aditivo; tipos gerados | `GuestOpenApiContractTest` 29 verdes; `check:api` sem diferença | CI `contract` | build-and-test | Met |
| U2-NFR8.10 | U2 NFR-S | `bots` lê só interfaces públicas | `BotsArchitectureTest` 18, `U5AdminFilterArchitectureTest` 6 verdes | CI `backend` | build-and-test | Met |
| U2-NFR8.11 | U2 NFR-S | tipos `Paper*` nas listas PAPER; nada soma os modos | `NeverSumModesArchitectureTest` 6 verdes | CI `backend` | build-and-test | Met |
| U2-NFR8.12 | U2 NFR-S | falha ou falta de preço vira `UNKNOWN`, nunca zero | testes da lista e do patrimônio verdes; caso "marcado sem instante" ainda vira 500 (minor R-01 da revisão da U2, aberto) | CI `backend`; `reviews/review-01.md` da U2 | build-and-test | Met |
| U2-NFR8.13 | U2 NFR-S | migração aditiva; ledger só de inserção | `Migration0037IT` e testes de ledger sem edição verdes | CI `backend` | build-and-test | Met |
| U2-NFR8.14 | U2 NFR-P | patrimônio `UNKNOWN` com marcação > 5 min (4 min 59 s conta) | `PaperEquityCalculatorTest` 9, `PaperEquityQueryIT` 8 verdes | CI `backend` | build-and-test | Met |
| U2-NFR10.1 | U2 NFR-S | textos novos do catálogo | `prohibited-terms.test.ts` verde | CI `frontend` | build-and-test | Met |
| U2-AC2.4.1 | US (AC2.4.1) | `captures` da parte com tabela por tela, dois temas | adiado para o run completo do fim do intent; sem run | run do captures pendente, disparado pelo fundador | build-and-test | Unverified |
| U3-NFR1.2 | U3 NFR-S | CSP sem mudança; diálogo sem `style` | ESLint limpo; `canvas-dialog.test.tsx` verde | CI `frontend`; Jest local U3 (1149 verdes) | build-and-test | Met |
| U3-NFR2.1 | U3 NFR-S | admin sem mudança: diálogo só do web; tema igual | `parity.test.ts` e `theme.test.ts` do admin verdes | Jest local admin (236 verdes); CI `admin` | build-and-test | Met |
| U3-NFR3.2 | U3 NFR-S | contraste, um h1 por tela, controles nativos focáveis | contraste, `h1-guard.test.ts` e testes das telas verdes | CI `frontend` | build-and-test | Met |
| U3-NFR4.4 | U3 NFR-P | telas da U3 sem rolagem lateral em 360 px | `zz-u2-screen-width` 9 casos verdes; `zz-paper-real-unico` "U3 8" | CI `smoke`, `e2e` | build-and-test | Met |
| U3-NFR4.5 | U3 NFR-P | telas seguem as pranchetas em 1280 px | sem run | run do captures pendente, disparado pelo fundador | build-and-test | Unverified |
| U3-NFR5.2 | U3 NFR-S | casos apagados listados com a contagem; testes por risco verdes | 116 → 112, 4 casos listados; `reacceptance`, `zz-bot-deletion` e ITs de isolamento verdes | resumo da U3; `test-results.md`; CI | build-and-test | Met |
| U3-NFR6.1 | U3 NFR-S | lista fechada de arquivos só do web ganha os da U3 | `parity.test.ts` verde | Jest local admin | build-and-test | Met |
| U3-NFR8.15 | U3 NFR-P | `GET /api/v1/pnl`, `by-mode` e `ledger` no `u5`: p95 ≤ 1 s, < 900 MB; duração e `EXPLAIN` no relatório | p95 `/api/v1/pnl` 17 ms, `/api/v1/pnl/by-mode` 28 ms, `/api/v1/ledger` 22 ms; API 415 MB; duração 1800 s e plano da contagem PAPER (`fill_owner_filled_idx`) no relatório | relatório `docs/perf/u5-bots-decision-2026-12-18.md` do run `load-test` 50212501866 (`af02447`) | build-and-test | Met |
| U3-NFR8.16 | U3 NFR-P | relatório com pausas do GC e heap | 475 pausas, 1,338 s no total, maior 0,011 s; heap máximo 121 MB | relatório `docs/perf/u5-bots-decision-2026-12-18.md` do run `load-test` 50212501866 (`af02447`) | build-and-test | Met |
| U3-NFR8.17 | U3 NFR-P | run verde do `u5` (e do `charts`) no mesmo SHA antes de publicar | como U2-NFR8.3; o `charts` continua com o fundador antes da publicação | relatório `docs/perf/u5-bots-decision-2026-12-18.md` do run `load-test` 50212501866 (`af02447`); decisão do fundador em 2026-12-18 ("Aceitar e registrar") | publicação (fora do escopo `mvp`) | N/A |
| U3-NFR8.18 | U3 NFR-P | comparação em no máximo 2 consultas | `PnlRoutesU3IT.theComparisonReadsTheSnapshotsInAtMostTwoStatementsWhateverTheWindow` verde | CI `backend` | build-and-test | Met |
| U3-NFR8.19 | U3 NFR-P | contagem de ordens PAPER numa só consulta agregada | `PnlRoutesU3IT` (uma consulta) e `PaperExecutionCountIT` 4 verdes; o `EXPLAIN` fica no relatório do `u5` (U3-NFR8.15) | CI `backend` | build-and-test | Met |
| U3-NFR8.20 | U3 NFR-P | símbolos uma vez por página (1 e 100 lançamentos) | `theSymbolsAreOneReadPerPageWithOneAndWithAHundredEntries` verde | CI `backend` | build-and-test | Met |
| U3-NFR8.21 | U3 NFR-S | conta do contexto; `userId`/`tenantId` recusados com 400 | `PnlRoutesU3IT` (isolamento e parâmetros) e `AccountRouteIT` 10 verdes | CI `backend` | build-and-test | Met |
| U3-NFR8.22 | U3 NFR-S | janela anterior validada antes de ler; 5 motivos de 400 | `PnlWindowsPreviousWindowTest` 8, `PnlRoutesU3IT`, `U7ContractsTest`, `RouteRegistryTest` verdes | CI `backend` | build-and-test | Met |
| U3-NFR8.23 | U3 NFR-S | contrato aditivo; tipos gerados | `GuestOpenApiContractTest` 29 verdes; `check:api` sem diferença | CI `contract` | build-and-test | Met |
| U3-NFR8.24 | U3 NFR-S | tipos novos nas listas PAPER; P&L só PAPER | `NeverSumModesArchitectureTest` verde; Jest de `PnlScreen` | CI `backend`, `frontend` | build-and-test | Met |
| U3-NFR8.25 | U3 NFR-S | retrato ausente, símbolo desconhecido ou falha viram `UNKNOWN` | `PeriodTotalsTest` 10, `PaperPeriodComparisonIT` 6, `PnlRoutesU3IT` (tempo-limite) verdes | CI `backend` | build-and-test | Met |
| U3-NFR8.26 | U3 NFR-S | módulos leem só interfaces públicas | `LedgerArchitectureTest` 8, `PnlViewsArchitectureTest` 8 verdes | CI `backend` | build-and-test | Met |
| U3-NFR8.27 | U3 NFR-S | `createdAt` só da própria pessoa; anonimização sem mudança | `AccountRouteIT` e `PnlRoutesU3IT.theAccountCarriesTheCreationOfThePersonOfTheTokenOnly` verdes; spec `anonymization` verde | CI `backend`, `smoke`, `e2e` | build-and-test | Met |
| U3-NFR10.2 | U3 NFR-S | textos do catálogo; texto jurídico e aceite sem mudança | `prohibited-terms.test.ts`; specs `reacceptance`, `legal-documents`, `u3-identity-access` verdes | CI `frontend`, `smoke`, `e2e` | build-and-test | Met |
| U3-AC3.10.1 | US (AC3.10.1) | `captures` da parte com tabela por tela, dois temas | adiado para o run completo do fim do intent; sem run | run do captures pendente, disparado pelo fundador | build-and-test | Unverified |
| U4-NFR1.4 | U4 NFR-S | CSP sem mudança; diálogos `alertdialog` com `<style>` com nonce | ESLint limpo; `u3-real-csp` 6 e `canvas-fidelity-slice` 5 verdes | CI `frontend`, `smoke`, `e2e` | build-and-test | Met |
| U4-NFR2.3 | U4 NFR-S | kit compartilhado e tema do admin sem mudança | `parity.test.ts` e `theme.test.ts` verdes | Jest local admin; CI `admin` | build-and-test | Met |
| U4-NFR3.3 | U4 NFR-S | contraste, um h1 por tela, cor nunca único sinal | testes de contraste e das telas verdes | Jest local U4 (346 verdes) | build-and-test | Met |
| U4-NFR3.4 | U4 NFR-S | cartão de opção: rótulo só com o nome, descrição por `aria-describedby`, rádio nativo | `ModeScreen.test.tsx`; specs `real-ui`, `real-v2-exits`, `u3-real-csp` verdes | Jest local U4; CI `smoke`, `e2e` | build-and-test | Met |
| U4-NFR3.5 | U4 NFR-S | avisos com `role="status"` e os testids | `real-look.test.tsx` e testes das telas verdes | Jest local U4 | build-and-test | Met |
| U4-NFR4.6 | U4 NFR-P | 5 telas do REAL sem rolagem lateral em 360 px nos dois temas | `u3-real-csp` verde (tema claro); tema escuro só pelo `captures`, sem run | run do captures pendente, disparado pelo fundador | build-and-test | Unverified |
| U4-NFR4.7 | U4 NFR-P | cada tela segue a prancheta a partir de 1280 px | sem run | run do captures pendente, disparado pelo fundador | build-and-test | Unverified |
| U4-NFR5.3 | U4 NFR-S | saque nas seis condições de hoje, só para a carteira principal | `DepositWithdrawScreen.test.tsx` (4 guardas) verde; `real-bot-wallet` 4, `real-ui` 6, `u3-real-csp` 6 verdes | Jest local U4; CI `smoke`, `e2e` | build-and-test | Met |
| U4-NFR5.4 | U4 NFR-S | valores do REAL só por `money.ts`, 9 casas | `money.test.ts`, ESLint do REAL e specs com "0,030000000 SOL" verdes | Jest local U4; CI | build-and-test | Met |
| U4-NFR5.5 | U4 NFR-S | classes por `className` conferidas depois do `cn()` | `real-look.test.tsx` e `real-canvas.test.tsx` verdes | Jest local U4 | build-and-test | Met |
| U4-NFR5.6 | U4 NFR-S | sem perda contra a partida da U4; no fim do intent, contagem contra a B1 com os apagados listados | partida da U4 112 = fim 112; B1 112 → final 112 (+4 U1, −4 U3 por decisão, listados) | `playwright test --list` local; CI 112 passed; `test-results.md` | build-and-test | Met |
| U4-NFR6.2 | U4 NFR-S | nenhum arquivo novo no kit | `parity.test.ts` sem mudança, verde | Jest local admin | build-and-test | Met |
| U4-NFR7.2 | U4 NFR-S | `canvas-fidelity-slice` e `verify.sh` sem mudança; run completo do `captures` fecha o intent | spec e `verify.sh` sem mudança; run do `captures` não aconteceu | run do captures pendente, disparado pelo fundador | build-and-test | Unverified |
| U4-NFR8.28 | U4 NFR-P | as mesmas leituras de hoje por tela; nenhuma rota nova | testes Jest que contam as chamadas verdes; `check:api` sem diferença | Jest local U4; CI `contract` | build-and-test | Met |
| U4-NFR10.3 | U4 NFR-S | textos do catálogo do REAL; textos lidos pelos specs mantidos | `prohibited-terms.test.ts`; specs do REAL verdes | CI `frontend`, `smoke`, `e2e` | build-and-test | Met |
| U4-AC4.6.1 | US (AC4.6.1) | `captures` das telas do REAL com tabela por tela, dois temas | sem run | run do captures pendente, disparado pelo fundador | build-and-test | Unverified |
| U4-AC4.6.2 | US (AC4.6.2) | run completo do `captures`: app e admin comparados e aprovados; contagem sem perda | contagem conferida (112 = 112); comparação e aprovação sem run | run do captures pendente, disparado pelo fundador | build-and-test | Unverified |
| U4-BR4.16 | U4 FD (BR4.16) | fechamento do intent com o run completo e a comparação final | Step 15 do plano da U4 `[ ]` | run do captures pendente, disparado pelo fundador | build-and-test | Unverified |
| FR10.2 | REQ (FR10.2) | run da B1 completo (app e admin); da B2 em diante, só as telas da parte | nenhum run do `captures` neste intent (o último é de 2026-12-09); runs por parte adiados por decisão do fundador | run do captures pendente, disparado pelo fundador | build-and-test | Unverified |
| FR10.3 | REQ (FR10.3) | cada parte entrega a tabela por tela no resumo da Unit | nenhuma tabela por tela nos resumos | run do captures pendente, disparado pelo fundador | build-and-test | Unverified |
| FR10.4 | REQ (FR10.4) | lista de conferência por tela, nos dois temas (layout, cartões, tipografia, cores, links e botões, selos, textos) | sem comparação | run do captures pendente, disparado pelo fundador | build-and-test | Unverified |

Contagem: 91 metas; 68 `Met`, 0 `Not Met`, 22 `Unverified`, 1 `N/A`.

## Prontidão

- **Pronto para build:** sim.
- **Pronto para testes:** sim; todas as suítes verdes na CI e localmente.
- **Pronto para publicação:** não. Faltam o run completo do `captures` com a comparação aprovada pelo fundador, os runs verdes do `u5` e do `charts` no SHA a publicar e a aprovação do fundador (`team.md`, `## Deployment`). O intent não implanta nada (fase de operação fora do `mvp`).

## Limitações e pendências

1. **Run completo do `captures`** (app e `apps/admin`, dois temas, 1280 e 360 px, três motores) e a tabela por tela da FR10.4: o fundador dispara. Fecha U1-NFR2.1, U1-NFR4.2, U1-NFR7.1, U2-NFR4.2, U2-AC2.4.1, U3-NFR4.5, U3-AC3.10.1, U4-NFR4.6, U4-NFR4.7, U4-NFR7.2, U4-AC4.6.1, U4-AC4.6.2, U4-BR4.16, FR10.2 a FR10.4. Antes do run, o fundador aplica no `captures.yml` o texto pronto da U1 (entrada `screens`, `CAPTURES_RECORD_DIR` e o passo de coleta), senão as capturas não chegam ao registro deste intent.
2. **Run verde do cenário `u5` antes da publicação** (U2-NFR8.3 e U3-NFR8.17, N/A aqui por decisão do fundador em 2026-12-18): o run 50212501866 no `af02447` mediu e aprovou todas as rotas deste intent, mas reprovou no portão NFR4.1 da descoberta automática (intent `261201-bot-delete-discovery`), que só passa com cerca de 7.800 s de run ou com mais pessoas. Essa falha conhecida vai para a lista de pendências do fundador.
3. **Run do cenário `charts`** no SHA final: pendência do `team.md` para a publicação (busca de token do intent `261213-canvas-fidelity`); não é meta desta etapa.
4. **Minors abertos das revisões de código:**
   - U1 R-01: selo "REAL" e "Carteira do bot" aparecem mesmo com o REAL desligado (decisão Q2 do fundador; conferir na revisão lado a lado).
   - U1 R-03: regra `h1` ficou na base do `globals.css` sem o motivo registrado.
   - U1 R-04: 99 `p` sem classe perderam a margem; conferir na revisão das capturas.
   - U2 R-01: `PaperEquityCalculator` lança `IllegalArgumentException` quando há `last_equity` sem `last_equity_at`; a rota devolve 500 em vez de `UNKNOWN`.
   - U2 R-02: `relative-time.tsx` sem proteção para data inválida (`RangeError` derrubaria a tabela "Seus bots").
   - U3 R-03: `botId` com a janela anterior devolve a comparação da conta inteira, sem recusa nem nota no contrato.
   - U3 R-04: a janela anterior não é validada contra a janela atual (só rótulo enganoso).
   - U4 R-01: `unit-test-instructions.md` da U4 ainda mostra os comandos `--prefix`, que falham.
   - U4 R-02: o texto diz "uma coluna abaixo de 768 px", mas o código usa container query no cartão (384 px).
   - U4 R-03: um valor de 100 SOL ou mais fica cerca de 1 px mais largo que o bloco exatamente em 384 px.
   - Resolvidos: U1 R-02 (a captura `W03-scanner-unknown` espera "desconhecido" desde a U2); U2 R-03 (`LastConfirmedRealOrderByBotIT` confere que `updated_at` não muda); U2 R-04 (o `BotCreate.test.tsx` passou a colar o nome; CI verde).
5. **Documentação dos planos:** o Step 9 do plano da U2 está `[ ]`, embora os testes dele existam e passem na CI (`BotListLastOrderIT` e afins); o Step 15 do plano da U4 está `[ ]` porque depende do item 1.
7. **Validação manual do fundador (2026-12-20):** correções nos commits `971e6d3` e `7729996`; o run `ci` 50694335267 ficou verde, com 7 de 7 jobs, depois de repetir só o `backend`, e o `security` 50694335223 também ficou verde. Detalhes em `test-results.md`. O SHA final do código passa a ser `7729996`.
8. **Teste instável `KillSwitchRaceIT`** (defeito, regra "Testes instáveis" do `team.md`): falhou uma vez no `7729996` sem mudança no backend e passou ao repetir. Fica como pendência de correção própria, fora deste intent.
9. **Regra R-04 e a decisão de 2026-12-20:** o fundador decidiu ligar as lacunas do gráfico do P&L com uma ponte tracejada e a linha da tendência do scanner com uma linha contínua. O `team.md` ainda diz "nunca uma linha ligando os pontos vizinhos". A atualização vai pelo registro de aprendizados desta etapa, não por edição direta.
6. **Comandos das instruções por Unit:** as formas `--prefix` (U4), `pnpm --dir … exec` (U1 a U3, sem `pnpm` nesta máquina) e `node --test scripts/load` (U2, U3) não rodam aqui; as formas que funcionam estão em `build-instructions.md`.
