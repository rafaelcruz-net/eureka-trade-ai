# Resumo do Build and Test — Gráficos do canvas

Base: os `code-generation-plan.md` (Testing Contract `custom`, estratégia `Standard`, escopo `feature` com piso de 80% e CI antes do merge), `unit-test-instructions.md`, `code-summary.md` e `traceability.json` das três Units; todos os arquivos de `nfr-requirements/`, `nfr-design/` e `infrastructure-design/` das três Units; `team.md` e `project.md` (Testing Posture, Deployment); `aidlc-state.md`; e `test-results.md` desta pasta.

Commit testado: `b08d6de` (U1, U2 e U3). Data: 2026-12-13.

## Situação geral

- **Build:** verde. `ci` run `49163904407`, sete jobs `success` (`backend`, `frontend`, `admin`, `contract`, `txsigner`, `smoke`, `e2e`), na primeira tentativa. `security` run `49163904496`, quatro jobs `success`.
- **Testes:** todos verdes. Backend: 2 976 de unidade e 2 068 de integração, 0 falhas; JaCoCo mesclado com 92,70% de linhas. `apps/web`: 1 665 testes Jest, 94,92% de linhas. `apps/admin`: 609 testes, 91,28%. Playwright: 110 de 110 no `smoke` e de novo no `e2e`. Teste do cenário de carga: 12 de 12.
- **Metas: a etapa não fecha com sucesso pelo predicado do Step 9.** 0 `Not Met`, mas 33 `Unverified`. Nenhuma causa está no código gerado: as metas dependem do run do cenário `charts` do `load-test` (que ainda não pode ser escolhido no workflow), dos estágios de operação deste plano ou do run manual do `captures`.

## Pré-requisitos e execução

Os pré-requisitos estão em `build-instructions.md`. Pela regra do projeto, a prova é o run verde do `ci` do commit; a máquina local não roda o `verify.sh` nem o `mvnw verify` completo (`project.md`, Walking Skeleton). Localmente rodou só `node --test scripts/load/load-test-charts.test.mjs`.

## Tipos de teste gerados

- **Unidade:** por Unit, nos `unit-test-instructions.md`; na CI, uma suíte completa por parte (backend, `apps/web`, `apps/admin`, TxSigner).
- **Integração:** `integration-test-instructions.md`, com as fronteiras `pnl` ↔ ledger e `bots`, `scanner` ↔ `marketdata`, as tabelas novas, as três rotas e o agendador.
- **Ponta a ponta:** a fatia `e2e/zz-pnl-chart` e as conferências novas em `e2e/u1-walking-skeleton/smoke.spec.ts` e `e2e/u4-discovery/smoke.spec.ts`, no `verify.sh`.
- **Desempenho:** `performance-test-instructions.md`. Testes de plano e de tempo na CI; o cenário `charts` do `load-test` é da performance-validation.
- **Segurança:** `security-test-instructions.md`. Autenticação, registro de rotas, isolamento, limites, validação sem eco, separação de modos, dados pessoais, CSP e o workflow `security`.

## Cobertura esperada e medida por Unit

| Unit | Parte | Piso | Medido no `ci` 49163904407 | Arquivos novos (medido pela Unit) |
|---|---|---|---|---|
| U1, U2, U3 | backend (JaCoCo mesclado) | 80% de linhas | 92,70% (34 615 de 37 341) | `pnl.domain` 98,90%, `pnl.web` 95,36%, `shared.scheduling` 96,10%, `marketdata.domain` 98,74%, `scanner.web` 98,82% |
| U1, U2, U3 | `apps/web` (Jest) | 80% de linhas | 94,92% (7 339 de 7 731) | `LineChart`, `PeriodToggle`, `Sparkline`, `TokenDetailPriceChart`, `TokenPriceSummary`: 100% |
| U1 (cópia do `contrast.ts`) | `apps/admin` (Jest) | 80% de linhas | 91,28% (2 117 de 2 319) | — |
| — | TxSigner (JaCoCo) | 80% de linhas | `All coverage checks have been met.` (sem mudança) | — |

## Inventário de alvos (Step 1)

Fontes lidas: os seis arquivos de `nfr-requirements/` e os seis de `nfr-design/` de cada Unit, os `infrastructure-design/` (`cicd-pipeline.md`, `monitoring-design.md`, `infrastructure-specification.md`), o Testing Contract de cada `code-generation-plan.md`, os `code-summary.md` (Ações do fundador, desvios e achados) e as práticas de `team.md` e `project.md` que se aplicam às séries. Os IDs de `nfr-design/` e `infrastructure-design/` detalham os mesmos IDs de `nfr-requirements/`, por isso entram na mesma linha; o que eles acrescentam de mensurável (alarmes, painel, medida da hora mais lenta, runbook) virou alvo derivado.

### Itens do inventário sem alvo verificável

- **U2-NFR1.7:** ordem de correção que só entra se a medida da carga reprovar. É um procedimento condicional, não uma meta; fica registrado em `performance-test-instructions.md` e no `traceability.json` da U2 como `N/A`.
- **Gatilhos para rever** (`scalability-requirements.md` e `scalability-design.md` das três Units): limites de ação, não metas desta entrega.
- **Rejeitadas e premissas** dos `tech-stack-decisions.md` e dos `nfr-*`: sem valor a medir.
- **Recuperação, backup e rollback por imagem:** comportamento coberto pelo alvo derivado `TGT-ROLLBACK`.

## Target Verification Matrix

Total: **206 alvos**. **Met 172 · Not Met 0 · Unverified 33 · N/A 1.**

### Alvos derivados (Testing Contract, `team.md`, `project.md`, pendências das Units)

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| TC-COV-API | Testing Contract (scope floor); `team.md` Piso de cobertura | ≥ 80% de linhas no JaCoCo mesclado do backend | 92,70% (34 615/37 341) | `ci` 49163904407, job `backend`: `All coverage checks have been met.`; artefato `backend-coverage` (`jacoco.csv`) | build-and-test | Met |
| TC-COV-WEB | Testing Contract (scope floor); `team.md` | ≥ 80% de linhas no Jest do `apps/web` | 94,92% (7 339/7 731) | job `frontend`, `jest --coverage` | build-and-test | Met |
| TC-COV-ADMIN | `team.md` Piso de cobertura (cópia do `contrast.ts`) | ≥ 80% de linhas no Jest do `apps/admin` | 91,28% (2 117/2 319) | job `admin` | build-and-test | Met |
| TC-COV-TXSIGNER | `team.md` Piso de cobertura | JaCoCo ≥ 80% no TxSigner | piso atendido; 244 + 17 testes, 0 falhas | job `txsigner` | build-and-test | Met |
| TC-CI | Testing Contract ("Run the selected tests in CI before merge.") | os testes rodam na CI antes do merge | o workflow `ci` já roda e está verde no `b08d6de` | `aidlc-state.md`: `ci-pipeline` em `[ ]` EXECUTE | ci-pipeline | N/A: CI Pipeline, later in this plan, sets up CI to run these tests before merge |
| TC-STRATEGY | Testing Contract (`standard`: unidade + integração nas fronteiras; E2E, desempenho e segurança quando pedidos) | unidade, integração, ponta a ponta e segurança presentes e verdes | presentes e verdes; o desempenho de carga está nos alvos de performance-validation | `test-results.md` §2 | build-and-test | Met |
| TC-ORDER | Testing Contract (`custom` ordering); `team.md` Ordering [Q1, 261211-canvas-charts] | teste antes do código no retrato, no 30D em 4 h, no `unknown`, no preço horário, na variação de 24 h, na tendência e nas limpezas | vermelho por compilação antes da implementação, registrado por Unit | U1 `code-summary.md` (Steps 3, 5, 7 e 15: `JdbcPnlSnapshotStoreIT`, `PnlSeriesAssemblerTest`, `PaperPnlHistoryPassTest`, `PaperPnlHistoryPassIT`, `PrivacyRetentionConformanceTest`); U2 (`PriceChangeCalculatorTest`, `TrendAssemblerTest`); U3 (`HourlyPriceRulesTest`, `PriceSeriesAssemblerTest`) | build-and-test | Met |
| TGT-CI-GREEN | `team.md` Cobertura da CI; `project.md` Mandated (ponto de controle só com CI verde) | `ci` verde no SHA, nos sete jobs | sete jobs `success`, tentativa 1 | `ci` 49163904407 | build-and-test | Met |
| TGT-SEC | `team.md` Segurança na CI | `security` verde no SHA | `dependencies`, `secrets`, `sast (java-kotlin)`, `sast (javascript-typescript)`: `success` | `security` 49163904496 | build-and-test | Met |
| TGT-E2E-SLICE | `team.md` Walking Skeleton (fatia do intent); U1 `code-summary.md` (Ação 1) | `e2e/zz-pnl-chart` no `verify.sh`, depois de `zz-paper-real-unico`, e verde | na linha 162 do `verify.sh`; 4 de 4 verdes no `smoke` e no `e2e` | `scripts/verify.sh`; job `smoke`, casos 89 a 92 | build-and-test | Met |
| TGT-E2E-REF | `team.md` Testes do scanner com as colunas novas (referência no commit de partida `c4b3d80`) | demais specs sem mudança; só os ajustes listados nos resumos | 110 casos = 106 do `c4b3d80` + 4 do `zz-pnl-chart`; só `smoke.spec.ts` (U2) e `u4-discovery/smoke.spec.ts` (U3) ganharam conferências | jobs `smoke` e `e2e`: `110 passed`; U2 e U3 `code-summary.md` | build-and-test | Met |
| TGT-LOAD-NODE | `team.md` Ferramentas (`node:test` nos cenários) | `load-test-charts.test.mjs` verde | 12 de 12 | `node --test scripts/load/load-test-charts.test.mjs` no `b08d6de` (local) | build-and-test | Met |
| TGT-LOAD-YML | U1, U2 e U3 `code-summary.md` (Ações do fundador); `team.md` Pendências da CI deste intent | `load-test.yml` com a opção `charts` e `timeout-minutes: 150`, a partir do trecho da U3 (substitui os da U1 e U2) | ainda sem `charts`; a linha 60 só conhece `real` e `pnl-by-mode` | `.github/workflows/load-test.yml` | performance-validation (ação do fundador antes do run) | Unverified |
| TGT-LOAD-GATE | `team.md` Portão de carga das rotas novas; Deployment | run verde do cenário `charts` no mesmo SHA, só 200, sem "medida inválida" | nenhum run; o último `load-test` é o `46555212466`, de 2026-12-01 | `gh run list --workflow load-test` | performance-validation (relatório `docs/perf/u1-pnl-chart-<data>.md`) | Unverified |
| TGT-U3-HOUR-20S | U3-NFR7.4 (parte medida); U3 `scalability-requirements.md` (gatilho) | hora com 5 000 tokens e lote de limpeza de 10 000 linhas até 20 s cada, no relatório | não medido | — | performance-validation | Unverified |
| TGT-CAPTURES | `team.md` Walking Skeleton (fatia do intent: "mais o run do `captures` da parte") | run do `captures` com as telas novas, para a revisão visual do fundador | nenhum run depois do intent; o último verde é o `48359093598`, no `04b582f`; o job ainda tem `timeout-minutes: 90` | `gh run list --workflow captures`; `.github/workflows/captures.yml` | build-and-test (ação manual do fundador; nenhuma etapa posterior é dona) | Unverified |
| TGT-IAC | `team.md` Testes da IaC; U1 `code-summary.md` (Ação 3) | `terraform test` (`close_requests_flag`, `services_secrets`), `validate` e Checkov verdes com os pools 32 e 40 | não executado; os testes da IaC rodam à mão e não estão na CI | U1 `code-summary.md`, "Testes escritos e não executados" | environment-provisioning (antes do próximo `apply`) | Unverified |
| TGT-DEPLOY-YML | `team.md` Pendências da CI; U3 `cicd-pipeline.md` (Publicação) | `deploy.yml` no Environment `mainnet`, com o portão `ci` + `security` + `load-test` do SHA | ainda não existe | `.github/workflows/` | deployment-pipeline | Unverified |
| TGT-OBS-RULES | `team.md` Deployment (Gráficos do canvas e publicação); U1 `observability-design.md`; U2 NFR8.7; U3 NFR8.10 e `monitoring-design.md` | regras das passadas e das leituras em `infra/observability/` (passada do P&L parada, horas `UNKNOWN` demais, passada lenta; razão `NO_REFERENCE`; passada do preço com falha repetida, sem execução e `1D` atrasado), conferidas pelo `promtool` | nenhuma regra nova; `infra/observability/` sem `charts_*` nem `scanner_*`; a lista do `promtool` no `ci.yml` é fechada | `grep` em `infra/observability/`; job `backend` (7 arquivos, `SUCCESS`) | observability-setup | Unverified |
| TGT-OBS-CLOUD | `team.md` Deployment; U1, U2 e U3 `monitoring-design.md` | métricas `charts_pass_*`, `charts_series_reads_total`, `charts_price_*`, `scanner_*` no CloudWatch, alarmes publicados e widget das passadas | só conferidas em teste local (registro de métricas) | `MetricsLabelsIT`, `ScannerMetricsTest`, `ChartSeriesSchedulerTest` | observability-setup | Unverified |
| TGT-ROLLBACK | `team.md` Deployment (runbook de rollback com as tabelas novas; expand-contract) | runbook com `pnl_snapshot` e a tabela horária; volta só das imagens ensaiada | migrações aditivas conferidas (`Migration0036IT`, contagens dos `Migration00xxIT`); runbook e ensaio não feitos | `Migration0036IT` 2/2 | deployment-execution | Unverified |
| RISK-PAPER-ONLY | `team.md` Séries: testes obrigatórios por risco | série do P&L só PAPER; tabela recusa outro modo; listas fechadas sem entrada nova não decidida | verdes | `NeverSumModesArchitectureTest` 6/6, `ModeBoundaryArchitectureTest` 5/5, `JdbcPnlSnapshotStoreIT` 7/7 | build-and-test | Met |
| RISK-UNKNOWN-GAP | idem | ponto sem preço vira lacuna `unknown` na série, na rota e no gráfico, nunca zero nem linha ligando vizinhos | verdes | `PaperPnlHistoryPassTest` 11/11, `PnlSeriesAssemblerTest` 12/12, `PnlHistoryControllerIT` 7/7, `chart-geometry.test.ts`, `LineChart.test.tsx`, `zz-pnl-chart` | build-and-test | Met |
| RISK-30D-4H | idem | agrupamento do 30D em 4 h com cenários de resultado conhecido em decimal exato, inclusive grupo com hora `unknown` | verde | `PnlSeriesAssemblerTest` 12/12 | build-and-test | Met |
| RISK-HOURLY-PRICE | idem | preço horário, variação de 24 h e tendência com resultado conhecido e `unknown` quando faltam amostras; nenhuma chamada nova à CoinGecko | verdes | `HourlyPriceRulesTest` 15/15, `PriceChangeCalculatorTest` 13/13, `TrendAssemblerTest` 10/10, `U4ArchitectureTest` 9/9 | build-and-test | Met |
| RISK-PURGES | idem | limpezas (31 dias, 7 dias; 24 h das amostras sem mudança) apagam só o que passou do limite, em lotes, com relógio injetável | verdes | `PaperPnlHistoryPassIT` 7/7, `PaperPnlHistoryPassTest`, `HourlyPricePassTest` 10/10, `HourlyPricePassIT` 8/8, `RetentionEnforcerDeclarationTest` 7/7 | build-and-test | Met |
| RISK-TENANT | idem | série de outra conta nunca aparece; passada valida o tenant por conta | verdes | `PnlHistoryControllerIT`, `PaperPnlHistoryPassIT`, `BotDirectoryAccountsWithPaperBotsIT` 6/6 | build-and-test | Met |
| RISK-ANON | idem (C-19) | anonimização e exclusão alcançam a tabela de retratos | verdes | `AnonymizationIT` 1/1, `AnonymizationKeepsHistoryIT` 3/3, `PrivacyRetentionConformanceTest` 4/4 | build-and-test | Met |
| RISK-EMPTY-HISTORY | idem (C-07, D-17) | "histórico desde" e "Ainda não há histórico" sem ponto | verdes | `PnlChartCard.test.tsx`, `pnl-chart-view.test.ts`, `token-price-detail.test.tsx`, `price-chart-view.test.ts` | build-and-test | Met |
| TGT-SVG-TESTS | `team.md` Gráficos em SVG nos testes | geometria em função pura testada; nome acessível com período e direção; troca 1D/7D/30D e 1h/4h/1D; sem `style`; spec da fatia sem violação de CSP | verdes | `chart-geometry.test.ts`, `LineChart.test.tsx`, `PeriodToggle.test.tsx`, `Sparkline.test.tsx`, `price-chart-view.test.ts`, `zz-pnl-chart` | build-and-test | Met |
| TGT-SCANNER-ADJUST | `team.md` Testes do scanner com as colunas novas | ajustes listados no resumo da Unit, mesmo comportamento, linhas do `verify.sh` sem mudança | listados; teste do Tab sem mudança | U2 `code-summary.md`, "Testes existentes ajustados"; `ScannerScreen.test.tsx` | build-and-test | Met |
| TGT-DEPS-CLOSED | `team.md` Lista fechada de dependências; Gráficos sem pacote | nenhum pacote novo de produção | nenhum | `real-lint.test.ts` PASS nos dois apps; `pom.xml` sem mudança | build-and-test | Met |
| TGT-DETERMINISM | `team.md` Determinismo | relógio injetável, sem rede real, Testcontainers com as migrações | conferido | `ArchitectureTest` 16/16 (sem `now()` no domínio); ITs com Testcontainers | build-and-test | Met |
| TGT-FLAKY | `team.md` Testes instáveis; Defeitos | teste instável tratado como defeito, com correção | o teste de tempo de 180 pontos do `chart-geometry.test.ts` passou a usar o melhor de 20 medidas no `b08d6de`; verde no `ci` | U3 `code-summary.md` (desvio 6, achado 3); job `frontend` | build-and-test | Met |

### U1 `u1-pnl-chart` (58 alvos)

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| U1-NFR1.1 | U1 performance-requirements.md | p95 ≤ 1 s da série com 20 pessoas, nos três períodos | não medido | — | performance-validation (cenário `charts`) | Unverified |
| U1-NFR1.2 | U1 performance-requirements.md | API e worker abaixo de 900 MB | não medido | — | performance-validation | Unverified |
| U1-NFR1.3 | U1 performance-requirements.md; `project.md` | GC e heap no relatório | não medido | — | performance-validation | Unverified |
| U1-NFR1.4 | U1 performance-requirements.md | leitura por índice, até 744 retratos, sem varrer o ledger | conferido | `JdbcPnlSnapshotStoreIT` 7/7, `PnlHistoryControllerIT` 7/7 | build-and-test | Met |
| U1-NFR1.5 | U1 performance-requirements.md | atraso aleatório de 0 a 60 s depois de `hh:20` | conferido | `pnl-chart-view.test.ts` PASS | build-and-test | Met |
| U1-NFR1.6 | U1 performance-requirements.md | 180 pontos em menos de 16 ms | conferido (melhor de 20) | `chart-geometry.test.ts` PASS | build-and-test | Met |
| U1-NFR2.1 | U1 performance-requirements.md | decimal exato do banco à resposta | conferido | ArchUnit sem `double`/`float`; `chart-geometry.test.ts` | build-and-test | Met |
| U1-NFR3.1 | U1 security-requirements.md | tipos novos só PAPER nas listas fechadas | conferido | `NeverSumModesArchitectureTest` 6/6 | build-and-test | Met |
| U1-NFR3.2 | U1 security-requirements.md | nada do REAL; ledger só pelo `LedgerReadModel` | conferido | `PnlViewsArchitectureTest` 8/8 | build-and-test | Met |
| U1-NFR4.1 | U1 security-requirements.md | token, termos e `route-registry.yml` com `negativeTest` | conferido | `PnlHistoryControllerIT`, `RouteRegistryTest` 9/9 | build-and-test | Met |
| U1-NFR4.2 | U1 security-requirements.md | tenant só do contexto; parâmetro de conta ignorado | conferido | `PnlHistoryControllerIT` (duas contas) | build-and-test | Met |
| U1-NFR4.3 | U1 security-requirements.md | `accountsWithPaperBots` só pela passada | conferido | `PnlViewsArchitectureTest` | build-and-test | Met |
| U1-NFR4.4 | U1 security-requirements.md [Q1] | 30 por minuto por pessoa, `429` com `Retry-After` | conferido | `PnlHistoryRateLimiterTest` 5/5, `PnlHistoryControllerIT` | build-and-test | Met |
| U1-NFR5.1 | U1 scalability-requirements.md | até 744 retratos por conta | conferido | `PaperPnlHistoryPassIT` | build-and-test | Met |
| U1-NFR5.2 | U1 scalability-requirements.md | limpeza em lotes de 10 000 | conferido | `PaperPnlHistoryPassTest` 11/11 | build-and-test | Met |
| U1-NFR5.3 | U1 scalability-requirements.md | 744 000 linhas abaixo de 100 MB, estimado no relatório | não medido | — | performance-validation | Unverified |
| U1-NFR5.4 | U1 scalability-requirements.md | contas em páginas de 200 | conferido | `PaperPnlHistoryPassTest`, `BotDirectoryAccountsWithPaperBotsIT` | build-and-test | Met |
| U1-NFR5.5 | U1 scalability-requirements.md | uma passada por vez; chave única sem duplicata | conferido | `PaperPnlHistoryPassIT` (chamadas simultâneas) | build-and-test | Met |
| U1-NFR6.1 | U1 scalability-requirements.md | nenhuma chamada à CoinGecko | conferido | `PnlViewsArchitectureTest` | build-and-test | Met |
| U1-NFR7.1 | U1 reliability-requirements.md | cron UTC a cada 5 min | conferido | `ChartSeriesSchedulerTest` 7/7 | build-and-test | Met |
| U1-NFR7.2 | U1 reliability-requirements.md | janela `hh:00` a `hh:20`, tentativa final em `hh:15` | conferido (relógio fixo) | `PaperPnlHistoryPassTest` | build-and-test | Met |
| U1-NFR7.3 | U1 reliability-requirements.md | leitura REPEATABLE READ só de leitura e gravação curta, sem aninhar | conferido | `PaperPnlHistoryPassIT`; `PnlViewsArchitectureTest` (`PaperTotalAt`) | build-and-test | Met |
| U1-NFR7.4 | U1 reliability-requirements.md | gravação idempotente | conferido | `PaperPnlHistoryPassIT` | build-and-test | Met |
| U1-NFR7.5 | U1 reliability-requirements.md | passada com 1 000 contas abaixo de 5 min; `lockAtMostFor` 4 min 30 s | configuração conferida; duração não medida | `PaperPnlHistoryPassTest` (configuração) | performance-validation (cenário `charts`) | Unverified |
| U1-NFR7.6 | U1 reliability-requirements.md | falha de conta não para as outras; nada sobe ao agendador | conferido | `ChartSeriesSchedulerTest`, `PaperPnlHistoryPassIT` | build-and-test | Met |
| U1-NFR7.7 | U1 reliability-requirements.md | hora legível só a partir de `hh:20` | conferido | `PnlSeriesAssemblerTest` | build-and-test | Met |
| U1-NFR7.8 | U1 reliability-requirements.md | pools do worker 32 e 40; guarda ajustada | conferido | `RuntimeSettingsGuardWorkerCountTest` 4/4 | build-and-test | Met |
| U1-NFR7.9 | U1 reliability-requirements.md | bloco corrente do 30D nunca vazio | conferido | `PnlSeriesAssemblerTest` | build-and-test | Met |
| U1-NFR7.10 | U1 reliability-requirements.md | erro só no cartão; passada parada vira `NOT_RECORDED` | conferido | `PnlChartCard.test.tsx` PASS | build-and-test | Met |
| U1-NFR7.11 | U1 reliability-requirements.md | seeder depois do `SmokeAccountSeeder`, sem duplicar; spec depois de `zz-paper-real-unico` | conferido | `PnlSnapshotTestSeederIT` 3/3; ordem no `verify.sh` | build-and-test | Met |
| U1-NFR8.1 | U1 observability-requirements.md | `charts_pass_runs_total{pass,result}` | conferido | `ChartSeriesSchedulerTest` | build-and-test | Met |
| U1-NFR8.2 | idem | `charts_pass_duration` | conferido | `ChartSeriesSchedulerTest` | build-and-test | Met |
| U1-NFR8.3 | idem | `charts_pass_points_written_total{status}` | conferido | `ChartSeriesSchedulerTest` | build-and-test | Met |
| U1-NFR8.4 | idem | `charts_pass_purged_rows_total` | conferido | `ChartSeriesSchedulerTest` | build-and-test | Met |
| U1-NFR8.5 | idem | `charts_pass_account_failures_total` | conferido | `ChartSeriesSchedulerTest` | build-and-test | Met |
| U1-NFR8.6 | idem | `charts_series_reads_total{period,outcome}` | conferido; o código usa `outcome`, como o desenho | `PnlHistoryControllerIT` | build-and-test | Met |
| U1-NFR8.7 | idem | `INFO` no fim, `WARN` por conta, `ERROR` na falha, sem dado pessoal | conferido | `ChartSeriesSchedulerTest` | build-and-test | Met |
| U1-NFR8.8 | idem | log estruturado com `correlationId` da passada | conferido | `ChartSeriesSchedulerTest` | build-and-test | Met |
| U1-NFR8.9 | idem | alarmes descritos para a etapa de observabilidade | descritos (passada parada, horas `UNKNOWN`, passada lenta) | U1 `nfr-design/observability-design.md`; a publicação é o alvo `TGT-OBS-RULES` | build-and-test | Met |
| U1-NFR8.10 | idem | SLI e SLO candidato (99% das horas em 30 dias) confirmados | não confirmados | — | observability-setup | Unverified |
| U1-NFR9.1 | U1 tech-stack-decisions.md | `role="img"` e nome com período e direção | conferido | `LineChart.test.tsx` | build-and-test | Met |
| U1-NFR9.2 | idem | grupo "Período", `aria-pressed`, teclado, 44×44 px | conferido | `PeriodToggle.test.tsx`; `zz-pnl-chart` (clique e teclado) | build-and-test | Met |
| U1-NFR9.3 | idem | contraste 4,5:1 e 3:1 nos dois temas | conferido | `app/theme.test.ts` PASS | build-and-test | Met |
| U1-NFR9.4 | idem | cor nunca é o único sinal | conferido | `PnlChartCard.test.tsx` | build-and-test | Met |
| U1-NFR10.1 | idem | em 360 px o gráfico ocupa o cartão e a página não rola | conferido no navegador | `zz-pnl-chart` (caso 91) | build-and-test | Met |
| U1-NFR11.1 | U1 security-requirements.md | nenhuma violação de CSP; sem `style` | conferido | `zz-pnl-chart` (caso 92); ESLint; `LineChart.test.tsx` | build-and-test | Met |
| U1-NFR11.2 | idem | nenhum pacote novo | conferido | `real-lint.test.ts` | build-and-test | Met |
| U1-NFR11.3 | idem | termos proibidos | conferido | `prohibited-terms.test.ts` | build-and-test | Met |
| U1-NFR12.1 | U1 tech-stack-decisions.md | teste antes do código nas regras do núcleo | conferido | ver `TC-ORDER` | build-and-test | Met |
| U1-NFR12.2 | idem | piso de 80% sem exclusão nova | 92,70% e 94,92% | jobs `backend` e `frontend` | build-and-test | Met |
| U1-NFR12.3 | idem | relógio injetável, sem rede real | conferido | `ArchitectureTest` 16/16 | build-and-test | Met |
| U1-NFR12.4 | idem | spec da fatia verde, com lacuna, legenda e CSP | 4 de 4 | jobs `smoke` e `e2e` | build-and-test | Met |
| U1-NFR12.5 | idem | specs atuais e testes de segurança que leem o código verdes | verdes | 110/110; `lint-rules`, `real-lint`, `prohibited-terms` PASS | build-and-test | Met |
| U1-NFR12.6 | U1 security-requirements.md | seeder só no perfil `test` | conferido | `DefaultProfileHasNoSeedIT` 2/2 | build-and-test | Met |
| U1-NFR13.1 | idem | tabela sem dado pessoal (lista fechada de colunas) | conferido | `JdbcPnlSnapshotStoreIT` | build-and-test | Met |
| U1-NFR13.2 | idem | nenhum retrato novo depois da anonimização | conferido | `AnonymizationIT` 1/1 | build-and-test | Met |
| U1-NFR13.3 | idem | limpeza sob `PAPER_HISTORY`, conformidade verde | conferido | `PrivacyRetentionConformanceTest` 4/4, `RetentionConformanceTest` 16/16 | build-and-test | Met |
| U1-NFR13.4 | idem | log da passada sem endereço, token, nonce nem assinatura | conferido | `ChartSeriesSchedulerTest` | build-and-test | Met |

### U2 `u2-scanner-trend` (49 alvos)

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| U2-NFR1.1 | U2 performance-requirements.md | p95 ≤ 1 s da lista com `change24h`, 20 pessoas | não medido | — | performance-validation (cenário `charts`) | Unverified |
| U2-NFR1.2 | idem | p95 ≤ 1 s da tendência com 100 tokens | não medido | — | performance-validation | Unverified |
| U2-NFR1.3 | idem | API e worker abaixo de 900 MB | não medido | — | performance-validation | Unverified |
| U2-NFR1.4 | idem; `project.md` | GC e heap no relatório | não medido | — | performance-validation | Unverified |
| U2-NFR1.5 | idem | tendência com 100 tokens na URL, 200 com 100 itens | só o teste da rota no Jest; sem medida no servidor sob carga; balanceador fica para a janela da mainnet | `scanner-trends-routes.test.ts` PASS | performance-validation (cenário `charts`); a parte do balanceador em deployment-execution | Unverified |
| U2-NFR1.6 | idem [Q1] | uma consulta, índice `lookup`, sem `Seq Scan`, até 2 400 linhas | conferido | `JdbcPriceHistoryQueryIT` 8/8 | build-and-test | Met |
| U2-NFR1.8 | idem | variação em uma consulta por página, com índice | conferido; aceita os dois índices de hoje (desvio 3) | `JdbcPriceHistoryQueryIT`, `ScannerServiceTest` 14/14 | build-and-test | Met |
| U2-NFR1.9 | idem | tendência depois da lista, a cada 5 min, sem reler a cada 15 s | conferido | `useScannerTrends.test.tsx` PASS | build-and-test | Met |
| U2-NFR1.10 | idem | 100 sparklines em menos de 16 ms | conferido (melhor de 20) | `chart-geometry.test.ts` PASS | build-and-test | Met |
| U2-NFR1.11 | U2 reliability-requirements.md | a lista nunca espera a tendência | conferido | `ScannerScreen.test.tsx` PASS; `smoke.spec.ts` | build-and-test | Met |
| U2-NFR1.12 | idem [Q2] | `statement_timeout` 2 s (1 a 5 s na guarda); `503` no estouro | conferido | `ScannerTrendsControllerIT` 7/7, `JdbcPriceHistoryQueryIT`, `RuntimeSettingsGuardTrendReadTimeoutTest` 6/6 | build-and-test | Met |
| U2-NFR1.13 | idem | repetição só pela pessoa | conferido | `useScannerTrends.test.tsx` | build-and-test | Met |
| U2-NFR2.1 | U2 performance-requirements.md | decimal exato, 8 casas, meio para o par | conferido | `U4ArchitectureTest`, `PriceChangeCalculatorTest` 13/13, `change24h-format.test.ts` | build-and-test | Met |
| U2-NFR2.2 | idem | direção sem divisão, numa só função | conferido (0,99% e 1,00%) | `TrendAssemblerTest` 10/10 | build-and-test | Met |
| U2-NFR2.3 | U2 reliability-requirements.md | falha técnica nunca vira `unknown` | conferido | `ScannerControllerTest` 13/13, `ScannerServiceTest`, `trend-cells.test.tsx` | build-and-test | Met |
| U2-NFR2.4 | idem | um único `agora` por pedido; `asOf` na resposta | conferido | `ScannerServiceTest`, `ScannerTrendsControllerIT` | build-and-test | Met |
| U2-NFR4.1 | U2 security-requirements.md | `401`, `403`, `200` | conferido | `ScannerTrendsControllerIT` | build-and-test | Met |
| U2-NFR4.2 | idem | rota `GLOBAL`; duas contas, mesma resposta | conferido | `RouteRegistryTest`, `U7ContractsTest` 6/6, `ScannerTrendsControllerIT` | build-and-test | Met |
| U2-NFR4.3 | idem | grupo `scanner` de 60 por minuto; `401` não conta | conferido | `ScannerRateLimitIT` 7/7, `ScannerRateLimitFilterTest` 4/4 | build-and-test | Met |
| U2-NFR4.4 | idem | validação sem eco | conferido | `ScannerTrendsControllerIT` | build-and-test | Met |
| U2-NFR4.5 | idem | `scanner` só pela `PriceHistoryQuery` | conferido | `U4ArchitectureTest` 9/9 | build-and-test | Met |
| U2-NFR5.1 | U2 scalability-requirements.md | nenhuma tabela, passada nem limpeza nova | conferido | U2 sem changeset (`code-summary.md`) | build-and-test | Met |
| U2-NFR5.2 | idem | volume do ambiente local; até 2 400 linhas | conferido | `JdbcPriceHistoryQueryIT` | build-and-test | Met |
| U2-NFR5.3 | idem | até 400 linhas por página na variação | conferido | `JdbcPriceHistoryQueryIT` | build-and-test | Met |
| U2-NFR5.4 | idem | perfil de 20 pessoas (lista a cada 15 s, tendência a cada 5 min) | perfil no código do cenário; sem run | `load-test-charts.test.mjs` 12/12 | performance-validation | Unverified |
| U2-NFR5.5 | idem [Q2] | pool de 20 sem espera de conexão registrada | configuração sem mudança; sem medida | — | performance-validation | Unverified |
| U2-NFR6.1 | idem | nenhuma chamada nova à CoinGecko | conferido | `U4ArchitectureTest` | build-and-test | Met |
| U2-NFR8.1 | U2 observability-requirements.md | `scanner_trend_reads_total` com o resultado por enum | conferido; rótulo `result` no código, `outcome` no desenho (desvio 1, registrado) | `ScannerMetricsTest` 3/3, `ScannerTrendsControllerIT`, `ScannerRateLimitIT` | build-and-test | Met |
| U2-NFR8.2 | idem | `scanner_change24h_total{status,reason}` | conferido | `ScannerMetricsTest`, `ScannerControllerTest` | build-and-test | Met |
| U2-NFR8.3 | idem | `scanner_trend_directions_total{direction}` | conferido | `ScannerMetricsTest`, `MetricsLabelsIT` 2/2 | build-and-test | Met |
| U2-NFR8.4 | idem | `http_server_requests` sem a query | conferido | `MetricsLabelsIT` | build-and-test | Met |
| U2-NFR8.5 | idem | `WARN` no estouro ou falha, sem a lista de tokens | conferido | `ScannerTrendsControllerIT` | build-and-test | Met |
| U2-NFR8.6 | idem | log estruturado com `correlationId` | conferido | `ScannerTrendsControllerIT` | build-and-test | Met |
| U2-NFR8.7 | idem [Q3] | alarme candidato da razão `NO_REFERENCE` descrito | descrito | U2 `nfr-design/observability-design.md`, `monitoring-design.md`; a publicação é o alvo `TGT-OBS-RULES` | build-and-test | Met |
| U2-NFR8.8 | idem | SLI e SLO candidato (99% em 30 dias) confirmados | não confirmados | — | observability-setup | Unverified |
| U2-NFR9.1 | U2 tech-stack-decisions.md | SVG `aria-hidden` e direção só para leitor de tela | conferido | `Sparkline.test.tsx` PASS | build-and-test | Met |
| U2-NFR9.2 | idem | sinal escrito além da cor; `unknown` no selo neutro | conferido | `trend-cells.test.tsx` PASS | build-and-test | Met |
| U2-NFR9.3 | idem | contraste 4,5:1 do texto e 3:1 da linha | coberto pelos pares de texto que já exigem 4,5:1 (desvio 5) | `app/theme.test.ts` PASS | build-and-test | Met |
| U2-NFR9.4 | idem | colunas sem foco; ordem do Tab igual | conferido | `ScannerScreen.test.tsx`; spec do Tab sem mudança | build-and-test | Met |
| U2-NFR10.1 | idem | colunas rolam no `TableScroll`; página sem rolagem em 360 px | conferido no navegador | `csp-radix` e `u3-real-csp` medem `/scanner` em 360 px, verdes | build-and-test | Met |
| U2-NFR11.1 | U2 security-requirements.md | sem `style`; CSP do scanner sem violação | conferido | `Sparkline.test.tsx`, ESLint, `csp-radix` | build-and-test | Met |
| U2-NFR11.2 | idem | nenhum pacote novo | conferido | `real-lint.test.ts` | build-and-test | Met |
| U2-NFR11.3 | idem | termos proibidos | conferido | `prohibited-terms.test.ts` | build-and-test | Met |
| U2-NFR12.1 | U2 reliability-requirements.md | teste antes do código nas regras | conferido | ver `TC-ORDER` | build-and-test | Met |
| U2-NFR12.2 | idem | determinismo | conferido | `ArchitectureTest`; ITs com Testcontainers | build-and-test | Met |
| U2-NFR12.3 | idem | piso de 80% | 92,70% e 94,92% | jobs `backend` e `frontend` | build-and-test | Met |
| U2-NFR12.4 | U2 tech-stack-decisions.md | `smoke.spec.ts` com "24h" e "Tendência"; linhas do `verify.sh` sem mudança | verde | job `smoke`, caso 42 | build-and-test | Met |
| U2-NFR12.5 | idem | listas fechadas e specs verdes | verdes no `9e166fc` e no `b08d6de` (o `bb5a4eb` ficou vermelho no `MetricsLabelsIT` e foi corrigido no commit seguinte) | `ci` 49128941939 e 49163904407 | build-and-test | Met |
| U2-NFR13.1 | U2 security-requirements.md | nenhuma resposta, log ou rótulo com dado de conta | conferido | `ScannerTrendsControllerIT`, `ScannerMetricsTest` | build-and-test | Met |

### U3 `u3-token-price-chart` (65 alvos)

| Target ID | Source | Expected | Actual | Evidence | Owning Stage | Verdict |
|---|---|---|---|---|---|---|
| U3-NFR1.1 | U3 performance-requirements.md | p95 ≤ 1 s da série de preço em cada janela, 20 pessoas | não medido | — | performance-validation (cenário `charts`) | Unverified |
| U3-NFR1.2 | idem | API e worker abaixo de 900 MB com a passada rodando | não medido | — | performance-validation | Unverified |
| U3-NFR1.3 | idem; `project.md` | GC e heap no relatório | não medido | — | performance-validation | Unverified |
| U3-NFR1.4 | idem [Q1] | duração de uma hora e da recuperação de 23 h com 5 000 tokens no relatório | não medido | — | performance-validation | Unverified |
| U3-NFR1.5 | idem | uma instrução por hora, sem `Seq Scan` | conferido | `HourlyPricePassIT` 8/8 (`EXPLAIN` com volume) | build-and-test | Met |
| U3-NFR1.6 | idem | `1h` e `4h` em uma consulta no índice `lookup` | conferido | `JdbcPriceHistoryQuerySeriesIT` 7/7 | build-and-test | Met |
| U3-NFR1.7 | idem | `1D` pela chave única, sem `Seq Scan` | conferido | `JdbcPriceHistoryQuerySeriesIT` | build-and-test | Met |
| U3-NFR1.8 | idem | existência do token por consulta pontual | conferido | `JdbcPriceHistoryQuerySeriesIT` | build-and-test | Met |
| U3-NFR1.9 | idem | leituras na abertura, na troca, no "Tentar de novo" e a cada 5 min | conferido | `useTokenPriceHistory.test.tsx` PASS | build-and-test | Met |
| U3-NFR1.10 | idem | 48 pontos em menos de 16 ms | conferido | `price-chart-view.test.ts` PASS | build-and-test | Met |
| U3-NFR1.11 | U3 reliability-requirements.md | `statement_timeout` da U2; `503` com a conexão devolvida | conferido | `JdbcPriceHistoryQuerySeriesIT`, `TokenPriceHistoryControllerIT` 7/7 | build-and-test | Met |
| U3-NFR1.12 | idem | erro só no gráfico; topo e avaliação ficam | conferido | `token-price-detail.test.tsx` PASS | build-and-test | Met |
| U3-NFR2.1 | U3 performance-requirements.md | decimal exato, sem arredondar | conferido | `HourlyPriceRulesTest` 15/15, `TokenPriceHistoryControllerIT` | build-and-test | Met |
| U3-NFR2.2 | idem | direção pela `TrendDirections`, sem cópia | conferido | `PriceSeriesAssemblerTest` 13/13, `U4ArchitectureTest` | build-and-test | Met |
| U3-NFR2.3 | U3 reliability-requirements.md | falha técnica nunca vira `unknown`; `TOKEN_NOT_FOUND` é vazio | conferido | `JdbcPriceHistoryQuerySeriesIT`, `token-price-detail.test.tsx` | build-and-test | Met |
| U3-NFR2.4 | idem | um único `agora` por leitura e por passada | conferido | `HourlyPricePassTest`, `PriceSeriesAssemblerTest` | build-and-test | Met |
| U3-NFR4.1 | U3 security-requirements.md | `401`, `403`, `200` | conferido | `TokenPriceHistoryControllerIT` | build-and-test | Met |
| U3-NFR4.2 | idem | rota `GLOBAL`; duas contas, mesma resposta | conferido | `RouteRegistryTest`, `U7ContractsTest`, `TokenPriceHistoryControllerIT` | build-and-test | Met |
| U3-NFR4.3 | idem | grupo `scanner` de 60 por minuto, somando as três rotas | conferido | `ScannerRateLimitIT` 7/7, `ScannerRateLimitFilterTest` 4/4 | build-and-test | Met |
| U3-NFR4.4 | idem | validação sem eco; `404 TOKEN_NOT_FOUND` | conferido | `TokenPriceHistoryControllerIT`, `ProblemResponseTest` 6/6 | build-and-test | Met |
| U3-NFR4.5 | idem | só por `PriceHistoryQuery.series`; passada sem adaptador de fonte | conferido | `U4ArchitectureTest` 9/9 | build-and-test | Met |
| U3-NFR5.1 | U3 scalability-requirements.md | até 168 pontos por token | conferido | `HourlyPriceRulesTest`, `HourlyPricePassIT` | build-and-test | Met |
| U3-NFR5.2 | idem | tabela e índices dentro dos 200 MB com os retratos, medido por `pg_total_relation_size` | não medido | — | performance-validation | Unverified |
| U3-NFR5.3 | idem | limpeza de 7 dias em lotes de 10 000, limites conferidos | conferido | `HourlyPricePassTest` 10/10, `HourlyPricePassIT` | build-and-test | Met |
| U3-NFR5.4 | idem | volume lido por hora com uma instrução e `EXPLAIN` | conferido | `HourlyPricePassIT` | build-and-test | Met |
| U3-NFR5.5 | idem | até 24, 96 ou 24 linhas lidas por pedido | conferido | `JdbcPriceHistoryQuerySeriesIT` | build-and-test | Met |
| U3-NFR5.6 | idem | perfil de 20 pessoas abrindo o detalhe, dentro das 60 por minuto | perfil no código do cenário; sem run | `load-test-charts.test.mjs` 12/12 | performance-validation | Unverified |
| U3-NFR5.7 | idem | pool de 20 sem espera de conexão; pools do worker sem mudança | pools sem mudança conferidos; espera não medida | `RuntimeSettingsGuardWorkerCountTest` 4/4 | performance-validation | Unverified |
| U3-NFR5.8 | idem | uma passada por vez; chave única sem duplicata | conferido | `HourlyPricePassTest`, `HourlyPriceTableIT` 4/4 | build-and-test | Met |
| U3-NFR6.1 | idem | nenhuma chamada nova a fornecedor | conferido | `U4ArchitectureTest` | build-and-test | Met |
| U3-NFR7.1 | U3 reliability-requirements.md | ShedLock próprio, `lockAtMostFor` 4 min 30 s, `skipped_locked` | conferido | `HourlyPricePassTest` | build-and-test | Met |
| U3-NFR7.2 | idem | segunda `SeriesPass`, depois da do P&L; pools e guarda iguais | conferido | `HourlyPricePassTest`, `ChartSeriesSchedulerTest` 7/7 | build-and-test | Met |
| U3-NFR7.3 | idem [Q1] | hora inteira ou nada; `lock_timeout` 1 s | conferido | `HourlyPricePassIT` | build-and-test | Met |
| U3-NFR7.4 | idem [Q1] | orçamento de 4 min antes de cada hora e de cada lote | conferido (relógio injetável); a medida de 20 s é o alvo `TGT-U3-HOUR-20S` | `HourlyPricePassTest`, `HourlyPriceRulesTest` | build-and-test | Met |
| U3-NFR7.5 | idem | idempotência | conferido | `HourlyPricePassIT` | build-and-test | Met |
| U3-NFR7.6 | idem | falha desfaz só a hora; limpeza roda; nada sobe ao agendador | conferido | `HourlyPricePassIT`, `HourlyPricePassTest` | build-and-test | Met |
| U3-NFR7.7 | idem | faixa de recuperação e ordem | conferido (exemplos do `functional-spec.md`) | `HourlyPriceRulesTest` | build-and-test | Met |
| U3-NFR7.8 | idem | hora lida não muda | conferido | `PriceSeriesAssemblerTest`, `JdbcPriceHistoryQuerySeriesIT` | build-and-test | Met |
| U3-NFR7.9 | idem | saúde `chartSeries` cobre a passada do preço, fora de liveness e readiness | conferido | `ChartSeriesSchedulerTest` | build-and-test | Met |
| U3-NFR8.1 | U3 observability-requirements.md | `charts_pass_runs_total{pass="price"}` | conferido | `HourlyPricePassTest` | build-and-test | Met |
| U3-NFR8.2 | idem | `charts_pass_duration{pass="price"}` | conferido | `ChartSeriesScheduler` a partir do `PassOutcome`; `ChartSeriesSchedulerTest` | build-and-test | Met |
| U3-NFR8.3 | idem | pontos por status | conferido | `HourlyPricePassTest` | build-and-test | Met |
| U3-NFR8.4 | idem | linhas apagadas | conferido | `HourlyPricePassTest` | build-and-test | Met |
| U3-NFR8.5 | idem [Q2] | `charts_price_latest_hour_age_seconds` | conferido | `HourlyPricePassTest`, `HourlyPricePassIT` | build-and-test | Met |
| U3-NFR8.6 | idem | `charts_price_reads_total` com janela e resultado por enum | conferido; rótulo `result` no código, `outcome` no desenho e no `monitoring-design.md` (desvio 2, achado 1) | `TokenPriceHistoryControllerIT`, `ScannerRateLimitIT`, `MetricsLabelsIT` | build-and-test | Met |
| U3-NFR8.7 | idem | `http_server_requests` com o modelo da rota | conferido | `MetricsLabelsIT` | build-and-test | Met |
| U3-NFR8.8 | idem | eventos da passada, adiamento por orçamento, `WARN` na leitura | conferido | `HourlyPricePass`, `HourlyPricePassTest` | build-and-test | Met |
| U3-NFR8.9 | idem | log estruturado com `correlationId` | conferido | `TokenPriceHistoryControllerIT` | build-and-test | Met |
| U3-NFR8.10 | idem [Q2] | três alarmes em `infra/observability/` e no CloudWatch | não feitos (`Deferred` no `traceability.json`) | — | observability-setup | Unverified |
| U3-NFR8.11 | idem | SLI e SLO candidatos confirmados | não confirmados (`Deferred`) | — | observability-setup | Unverified |
| U3-NFR9.1 | U3 tech-stack-decisions.md | `role="img"`, nome com token, janela e direção; nada focável no SVG | conferido | `price-chart-view.test.ts`, `token-price-detail.test.tsx` | build-and-test | Met |
| U3-NFR9.2 | idem | grupo "Intervalo", `aria-pressed`, Tab depois do "Fechar", Esc | conferido | `token-price-detail.test.tsx`; `u4-discovery` | build-and-test | Met |
| U3-NFR9.3 | idem | contraste 4,5:1 e 3:1 nos dois temas | coberto pelos pares do tema que já existem; nenhuma cor nova | `app/theme.test.ts` PASS | build-and-test | Met |
| U3-NFR9.4 | idem | cor nunca é o único sinal; erro com `role="alert"` fora do `aria-live` | conferido | `token-price-detail.test.tsx` | build-and-test | Met |
| U3-NFR10.1 | idem | em 360 px o gráfico ocupa o painel (`h-36`, 3 rótulos) e a página não rola | `h-36` e 3 rótulos no Jest; nenhum spec mede o painel do detalhe em 360 px; capturas sem run | `LineChart.test.tsx`; `captures` sem run | build-and-test (run do `captures`, ação manual do fundador) | Unverified |
| U3-NFR11.1 | U3 security-requirements.md | sem `style`; nenhuma violação de CSP com o painel aberto | conferido | `u4-discovery` (caso 56); `token-price-detail.test.tsx`; ESLint | build-and-test | Met |
| U3-NFR11.2 | idem | nenhum pacote novo | conferido | `real-lint.test.ts` | build-and-test | Met |
| U3-NFR11.3 | idem | termos proibidos | conferido | `prohibited-terms.test.ts` | build-and-test | Met |
| U3-NFR12.1 | U3 reliability-requirements.md | teste antes do código | conferido | ver `TC-ORDER` | build-and-test | Met |
| U3-NFR12.2 | idem | determinismo | conferido | `ArchitectureTest`; ITs com Testcontainers | build-and-test | Met |
| U3-NFR12.3 | idem | piso de 80% | 92,70% e 94,92% | jobs `backend` e `frontend` | build-and-test | Met |
| U3-NFR12.4 | U3 tech-stack-decisions.md | `u4-discovery` com "Intervalo", 1h e 1D sem erro, nome acessível e CSP; sem linha nova no `verify.sh` | verde | job `smoke` e `e2e`, caso 56 | build-and-test | Met |
| U3-NFR12.5 | idem | listas fechadas ajustadas antes do push | verdes na primeira tentativa do `ci` | `ci` 49163904407; U3 `code-summary.md` | build-and-test | Met |
| U3-NFR13.1 | U3 security-requirements.md | tabela horária sem dado pessoal; fora do catálogo de retenção | conferido | `HourlyPriceTableIT`, `RetentionEnforcerDeclarationTest` sem entrada nova | build-and-test | Met |
| U3-NFR13.2 | idem | respostas, logs e rótulos sem dado de conta | conferido | `MetricsLabelsIT`, `TokenPriceHistoryControllerIT` | build-and-test | Met |

## Avaliação de prontidão

- **Build:** pronto. O `ci` e o `security` estão verdes no `b08d6de`.
- **Testes:** prontos para o que a CI executa. Todas as suítes, os specs de ponta a ponta e o teste do cenário de carga estão verdes; o piso de 80% passa nas três partes.
- **Implantação:** não pronta, como esperado neste ponto do plano. Faltam o run verde do cenário `charts` no mesmo SHA (portão de carga), as regras e os alarmes das passadas, o runbook de rollback com as tabelas novas, os testes da IaC e o `deploy.yml`. Todos têm etapa dona posterior neste plano, menos o run do `captures`.

**O estágio não passa pelo predicado do Step 9:** 33 alvos `Unverified`, nenhum `Not Met`, nenhum comando vermelho. O diagnóstico e o impacto estimado estão em `test-results.md`, §6.

## Limitações e pendências

- **Trecho do `load-test.yml` (fundador):** sem a opção `charts`, o cenário não pode ser escolhido e todo o portão de carga fica parado. O texto pronto está no `code-summary.md` da U3 (substitui os da U1 e da U2), com `timeout-minutes: 150` para `charts`.
- **Rótulo das leituras (`result` × `outcome`):** a operação deve usar o que o código publica. `charts_series_reads_total` (U1) usa `outcome`; `scanner_trend_reads_total` (U2) e `charts_price_reads_total` (U3) usam `result`. Os documentos de desenho da U2 e da U3 dizem `outcome`; um alarme ou SLI escrito com o rótulo do desenho não casaria com nenhuma série.
- **Lista fechada do `promtool` no `ci.yml`:** um arquivo novo de regras só é conferido pela CI depois de o fundador acrescentá-lo ao laço do job `backend`.
- **`captures`:** o job ainda tem `timeout-minutes: 90`; a pendência de subir para 180 é do fundador (`team.md`).
- **Teste do cenário fora da CI:** `load-test-charts.test.mjs` só roda à mão.
- **CI vermelha durante o intent:** `fbfae0e`, `5f1c596` e `bb5a4eb` ficaram vermelhos por listas fechadas; cada um foi corrigido no commit seguinte. O `smoke` do `08bda54` e o `e2e` do `9e166fc` falharam uma vez pelo 429 do Maven Central e passaram na repetição.

## Assumptions & Open Questions

None.
