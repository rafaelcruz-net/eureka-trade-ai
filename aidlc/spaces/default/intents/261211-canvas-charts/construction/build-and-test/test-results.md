# Resultados dos testes — Gráficos do canvas

Base: os `unit-test-instructions.md` e `code-summary.md` das três Units; `build-instructions.md`, `integration-test-instructions.md`, `performance-test-instructions.md` e `security-test-instructions.md` desta pasta. Commit testado: `b08d6de` (`b08d6deab596b6f9b803e53f9eeb077c74b48b0f`), que contém U1, U2 e U3. Data: 2026-12-13.

Pela regra do projeto, a prova é o run verde do `ci` do commit (`project.md`, Walking Skeleton, desde 2026-12-12). Este estágio não rodou o `verify.sh`, o `mvnw verify` completo nem o Jest completo na máquina local. Os números abaixo saem dos logs do `ci` run `49163904407`, do artefato `backend-coverage` desse run e do `security` run `49163904496`. Localmente rodou só `node --test scripts/load/load-test-charts.test.mjs`.

## 1. Build

| Job do `ci` 49163904407 | Resultado | O que roda |
|---|---|---|
| `backend` | `success` (21:06 a 21:39 UTC) | `docker compose config`, `mvnw verify` (enforcer com as 4 regras, Spotless, Surefire, Failsafe, ArchUnit, JaCoCo `check-line-coverage`: `All coverage checks have been met.`, `BUILD SUCCESS`), `promtool check rules` (7 arquivos, todos `SUCCESS`) |
| `frontend` | `success` | `lint`, `format:check`, `typecheck`, `jest --coverage` do `apps/web` |
| `admin` | `success` | `lint`, `format:check`, `typecheck`, `jest --coverage` e `check:api` do `apps/admin` |
| `contract` | `success` | testes de contrato do OpenAPI (33 testes, 0 falhas) e `check:api` do `apps/web` |
| `txsigner` | `success` | `mvnw verify` do TxSigner (244 + 17 testes, 0 falhas; JaCoCo atendido) |
| `smoke` | `success` | `bash scripts/verify.sh`: `[verify] walking skeleton verified` |
| `e2e` | `success` (21:39 a 22:06 UTC) | `bash scripts/verify.sh` de novo, depois dos seis jobs: `[verify] walking skeleton verified` |

Todos na primeira tentativa. O `security` run `49163904496`, no mesmo SHA, deu `success` em `dependencies`, `secrets`, `sast (java-kotlin)` e `sast (javascript-typescript)`.

## 2. Testes

| Suíte | Total | Passaram | Falharam | Pulados | Fonte |
|---|---|---|---|---|---|
| Backend, unidade (Surefire) | 2 976 | 2 976 | 0 | 0 | job `backend` |
| Backend, integração (Failsafe, Testcontainers) | 2 068 | 2 068 | 0 | 0 | job `backend` |
| `apps/web`, Jest | 1 665 em 140 suítes | 1 665 | 0 | 0 | job `frontend` |
| `apps/admin`, Jest | 609 em 42 suítes | 609 | 0 | 0 | job `admin` |
| Contrato | 33 | 33 | 0 | 0 | job `contract` |
| TxSigner | 261 (244 + 17) | 261 | 0 | 0 | job `txsigner` |
| Playwright, `verify.sh` (`smoke`) | 110 | 110 | 0 | 0 | job `smoke` (24,8 min) |
| Playwright, `verify.sh` (`e2e`) | 110 | 110 | 0 | 0 | job `e2e` (21,2 min) |
| Teste do cenário de carga (`node:test`) | 12 | 12 | 0 | 0 | local, no `b08d6de` (fora da CI) |

### Classes novas e ajustadas do intent, no log do job `backend`

Todas com 0 falhas, 0 erros e 0 pulados:

- **U1:** `JdbcPnlSnapshotStoreIT` 7, `PnlSeriesAssemblerTest` 12, `PaperPnlHistoryPassTest` 11, `PaperPnlHistoryPassIT` 7, `PrivacyRetentionConformanceTest` 4, `AnonymizationIT` 1, `BotDirectoryAccountsWithPaperBotsIT` 6, `PnlHistoryControllerIT` 7, `PnlHistoryRateLimiterTest` 5, `PnlSnapshotTestSeederIT` 3, `DefaultProfileHasNoSeedIT` 2, `RuntimeSettingsGuardWorkerCountTest` 4, `RetentionConformanceTest` 16, `AnonymizationKeepsHistoryIT` 3.
- **U2:** `PriceChangeCalculatorTest` 13, `TrendAssemblerTest` 10, `JdbcPriceHistoryQueryIT` 8, `RuntimeSettingsGuardTrendReadTimeoutTest` 6, `ScannerServiceTest` 14, `ScannerControllerTest` 13, `ScannerMetricsTest` 3, `ScannerTrendsControllerIT` 7, `ScannerListChange24hIT` 2.
- **U3:** `HourlyPriceRulesTest` 15, `PriceSeriesAssemblerTest` 13, `HourlyPricePassTest` 10, `HourlyPricePassIT` 8, `HourlyPriceTableIT` 4, `Migration0036IT` 2, `JdbcPriceHistoryQuerySeriesIT` 7, `TokenPriceHistoryControllerIT` 7, `ProblemResponseTest` 6.
- **Compartilhadas:** `ChartSeriesSchedulerTest` 7, `ScannerRateLimitFilterTest` 4, `ScannerRateLimitIT` 7, `GuestOpenApiContractTest` 25, `U4ArchitectureTest` 9, `MetricsLabelsIT` 2, `RouteRegistryTest` 9, `U7ContractsTest` 6, `RetentionEnforcerDeclarationTest` 7, `NeverSumModesArchitectureTest` 6, `ModeBoundaryArchitectureTest` 5, `PnlViewsArchitectureTest` 8, `ArchitectureTest` 16, `Migration0026IT` 3, `Migration0034IT` 7, `AnonymizationMigrationIT` 6.

### Arquivos Jest do intent no log do job `frontend`

Todos `PASS`: `components/charts/chart-geometry.test.ts`, `LineChart.test.tsx`, `PeriodToggle.test.tsx`, `Sparkline.test.tsx`; `features/dashboard/PnlChartCard.test.tsx`, `pnl-chart-view.test.ts`; `features/scanner/change24h-format.test.ts`, `trend-cells.test.tsx`, `useScannerTrends.test.tsx`, `ScannerScreen.test.tsx`, `price-chart-view.test.ts`, `token-price-detail.test.tsx`, `useTokenPriceHistory.test.tsx`, `AssessmentPanel.test.tsx`; `lib/api/pnl-routes.test.ts`; `app/theme.test.ts`; e os testes de segurança que leem o código (`real-lint.test.ts`, `lint-rules.test.ts`, `prohibited-terms.test.ts`, `middleware.test.ts`, `theme-script-guard.test.ts`). Nenhum `FAIL` no log.

### Ponta a ponta

- `e2e/zz-pnl-chart/pnl-chart.spec.ts`, 4 casos, verdes nos dois jobs: abre no 1D com a linha, a lacuna da hora `unknown` e a legenda; troca para 7D e 30D com `aria-pressed` por clique e por teclado; em 360 px o gráfico ocupa o cartão e a página não rola; nenhuma violação de CSP no painel.
- `e2e/u1-walking-skeleton/smoke.spec.ts` (caso 42), com as colunas "24h" (logo depois de "Price") e "Tendência".
- `e2e/u4-discovery/smoke.spec.ts` (caso 56), com o grupo "Intervalo", o gráfico no 1h e no 1D sem erro e nenhuma violação de CSP com o painel aberto.
- A referência do `verify.sh` medida no commit de partida `c4b3d80` era de 106 casos (`ci` 48801887765). Agora são 110: os 106 mais os 4 do `zz-pnl-chart`. A linha 162 do `verify.sh` já tem `e2e/zz-pnl-chart` logo depois de `e2e/zz-paper-real-unico`, e o `e2e/u4-discovery` continua na lista.

## 3. Falhas e correções durante o intent

| Run `ci` | Commit | O que falhou | Causa | Correção |
|---|---|---|---|---|
| `49034841040` | `fbfae0e` (U1) | `backend` | listas fechadas: `U7ContractsTest`, `RetentionEnforcerDeclarationTest`, `RuntimeSettingsGuardUndoWindowTest` | `5f1c596` |
| `49038358691` | `5f1c596` (U1) | `backend` | contagens de changesets dos `Migration0026IT`, `0032IT` e `0033IT`; `PnlHistoryControllerIT` achava "1d" no `correlationId` aleatório | `08bda54` |
| `49045543607`, tentativa 1 | `08bda54` (U1) | `smoke` | 429 do Maven Central no build da imagem (`wget: ... 429 Too Many Requests`) | repetição só do job (tentativa 2 verde) |
| `49124080992` | `bb5a4eb` (U2) | `backend` | `MetricsLabelsIT` sem o rótulo `direction` | `9e166fc` |
| `49128941939`, tentativa 1 | `9e166fc` (U2) | `e2e` | 429 do Maven Central | repetição só do job (tentativa 2 verde) |
| `49163904407` | `b08d6de` (U3) | nada | — | verde na tentativa 1 |

Cada vermelho foi corrigido no commit seguinte, antes de qualquer outra mudança (`project.md`, Mandated). A regra de rodar as listas fechadas antes do push entrou em `project.md` em 2026-12-13, e o `b08d6de` passou de primeira.

## 4. Cobertura

| Parte | Piso | Linhas | Instruções | Ramos | Funções |
|---|---|---|---|---|---|
| Backend (JaCoCo mesclado, artefato `backend-coverage`) | 80% | **92,70%** (34 615/37 341) | — | — | — |
| `apps/web` (Jest) | 80% | **94,92%** (7 339/7 731) | 94,41% | 87,72% | 91,4% |
| `apps/admin` (Jest) | 80% | **91,28%** (2 117/2 319) | 90,61% | 84,82% | 82,08% |
| TxSigner (JaCoCo) | 80% | atendido (`All coverage checks have been met.`) | — | — | — |

Pacotes do intent no backend: `pnl.domain` 98,90%, `pnl.application` 93,72%, `pnl.infra` 90,98%, `pnl.web` 95,36%, `shared.scheduling` 96,10%, `marketdata.domain` 98,74%, `marketdata.infra` 92,71%, `marketdata.api` 93,44%, `scanner.web` 98,82%, `scanner.domain` 97,98%. Nenhuma exclusão nova no JaCoCo nem no `collectCoverageFrom`.

## 5. Matriz final

A matriz, com o veredito de cada alvo, está em `build-and-test-summary.md` (`## Target Verification Matrix`): **206 alvos, Met 172, Not Met 0, Unverified 33, N/A 1** (a obrigação de CI do Testing Contract, que é da `ci-pipeline`, ainda adiante no plano; o `ci` já roda e está verde).

## 6. Falha pelo predicado do Step 9: diagnóstico (degrau 2)

**Resultado:** nenhum comando falhou e nenhum alvo está `Not Met`. A etapa falha porque 33 alvos aplicáveis estão `Unverified`.

**Degrau 1 (correção no próprio estágio):** não se aplica. Nenhuma configuração de teste, script de build ou ambiente deste estágio falhou. Os alvos sem prova pedem execuções que este estágio não pode fazer: o workflow manual `load-test`, que ainda não tem a opção `charts` (só o fundador altera `.github/workflows/`); um ambiente implantado com o CloudWatch; os testes da IaC, que rodam à mão; e o workflow manual `captures`.

**Degrau 2 (classificar e estimar o impacto):** a causa não está no código gerado nem numa escolha da geração de código (biblioteca, imagem, instância, algoritmo ou flag). Não há correção a fazer em nenhuma dimensão trocável. O código do cenário existe e o teste dele passa (12 de 12); o que falta é executar. Por isso não há loop-back: voltar à geração de código não produziria nenhuma das provas que faltam.

| Grupo | Alvos | Etapa dona | O que fecha | Impacto estimado |
|---|---|---|---|---|
| Carga do cenário `charts` | 22: `TGT-LOAD-YML`, `TGT-LOAD-GATE`, `TGT-U3-HOUR-20S`; U1-NFR1.1, 1.2, 1.3, 5.3, 7.5; U2-NFR1.1, 1.2, 1.3, 1.4, 1.5, 5.4, 5.5; U3-NFR1.1, 1.2, 1.3, 1.4, 5.2, 5.6, 5.7 | performance-validation | o fundador cola o trecho do `load-test.yml` da U3 (opção `charts`, `timeout-minutes: 150`) e roda `gh workflow run load-test -f scenario=charts` no SHA | esforço: cerca de 10 min do fundador para o trecho, mais um run de 100 a 140 min; custo: só minutos do Actions na cota do plano privado (D-20); risco: "medida inválida" se nenhuma passada do preço gravar mais de uma hora na janela (plano: reduzir a recuperação semeada de 23 para 12 h e repetir) ou p95 da tendência acima de 1 s (plano: a ordem de correção de U2-NFR1.7, que aí sim volta à geração de código) |
| Observabilidade | 6: `TGT-OBS-RULES`, `TGT-OBS-CLOUD`, U1-NFR8.10, U2-NFR8.8, U3-NFR8.10, U3-NFR8.11 | observability-setup | regras em `infra/observability/` (o fundador acrescenta o arquivo novo ao laço do `promtool` no `ci.yml`), alarmes e widget no CloudWatch, SLOs confirmados | esforço: uma etapa do plano; custo: sem recurso AWS novo (alarmes e métricas na conta `mainnet`, dentro do orçamento de US$ 400); risco: um alarme escrito com o rótulo `outcome` dos documentos não casa com `scanner_trend_reads_total` nem `charts_price_reads_total`, que usam `result` |
| IaC | 1: `TGT-IAC` | environment-provisioning | `terraform test`, `validate` e Checkov com os pools 32 e 40 | esforço: um run local do fundador; custo: nenhum; risco: baixo (só números de pool mudaram) |
| Pipeline de implantação | 1: `TGT-DEPLOY-YML` | deployment-pipeline | `deploy.yml` com o portão `ci` + `security` + `load-test` | esforço: texto pronto do intent `261201`, ajustado; custo: nenhum; risco: médio, primeira implantação pelo workflow |
| Rollback | 1: `TGT-ROLLBACK` | deployment-execution | runbook com `pnl_snapshot` e a tabela horária; ensaio da volta das imagens | esforço: uma etapa do plano; custo: nenhum além da janela na mainnet; risco: baixo (migrações só aditivas, conferidas por `Migration0036IT` e pelas contagens dos `Migration00xxIT`) |
| Capturas | 2: `TGT-CAPTURES`, U3-NFR10.1 | nenhuma etapa posterior; ação manual do fundador | o fundador sobe o `timeout-minutes` do `captures.yml` de 90 para 180 e roda `gh workflow run captures --ref main` | esforço: cerca de 5 min mais um run de 1,5 a 2 h; custo: minutos do Actions; risco: baixo; é a única prova do painel do detalhe em 360 px, que nenhum spec mede |

**Degrau 3 (loop-back autônomo):** não dispara. O modo é `autonomous`, mas não existe correção identificável no código.

**Degrau 4 (pergunta ao fundador):** variante sem correção do protocolo de loop-back. A decisão é do fundador. Nenhuma meta foi relaxada.

## 7. Defeitos e achados registrados neste estágio

- **Teste de tempo instável, corrigido:** o caso de 180 pontos do `components/charts/chart-geometry.test.ts` falhou uma vez no Jest completo com cobertura, na máquina local (desvio 6 da U3). No `b08d6de` ele passou a usar o melhor de 20 medidas, como o caso das sparklines (achado 3 da U3), com o mesmo limite de 16 ms. Verde no job `frontend` do `ci` 49163904407.
- **Rótulo das leituras (`result` × `outcome`):** `charts_series_reads_total` (U1) usa `outcome`, como o desenho; `scanner_trend_reads_total` (U2) e `charts_price_reads_total` (U3) usam `result`, como os planos, enquanto os `observability-design.md` da U2 e da U3 e o `monitoring-design.md` da U3 dizem `outcome`. A observabilidade usa o rótulo que cada métrica publica de fato.
- **429 do Maven Central:** no `smoke` do `08bda54` e no `e2e` do `9e166fc`, resolvido repetindo só o job. A proteção do download do Maven continua nas pendências da CI do fundador.
- **Teste do cenário fora da CI:** `scripts/load/load-test-charts.test.mjs` não roda em nenhum job; só à mão.

## 8. Decisão do fundador sobre a falha

Em 2026-12-13 o fundador escolheu **Accept failure** (aceitar a falha) na pergunta do degrau 4 (variante sem correção). A decisão vale para os 33 alvos `Unverified` e para o `NFR8` não coberto na rastreabilidade entre as Units.
- Os alvos continuam `Unverified` na matriz; nenhuma meta foi relaxada.
- Carga, observabilidade, IaC, `deploy.yml` e rollback ficam com as etapas donas adiante no plano.
- As capturas (`TGT-CAPTURES`, U3-NFR10.1) ficam na lista do fundador antes da publicação.
- Loop-backs usados: 0 de 3.

## Assumptions & Open Questions

None.
