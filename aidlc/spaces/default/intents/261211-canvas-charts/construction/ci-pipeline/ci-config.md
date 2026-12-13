# Configuração da CI — intent `261211-canvas-charts`

Base: `construction/build-and-test/build-and-test-summary.md`, `test-results.md`, `build-instructions.md` e `cross-unit-traceability.md` (evidência dos runs `ci` `49163904407` e `security` `49163904496` no `b08d6de`, que tem o código das três Units; o commit dos registros é o `3153605`), os `code-summary.md` das Units `u1-pnl-chart`, `u2-scanner-trend` e `u3-token-price-chart`, `ci-pipeline-questions.md` (Q1 A, Q2 A) e os arquivos de `.github/workflows/` (`ci.yml`, `security.yml`, `load-test.yml`, `captures.yml`), além de `scripts/verify.sh` e `scripts/verify-checkpoint.sh`.

## Ferramenta e gatilhos

| Item | Valor |
|---|---|
| Ferramenta | GitHub Actions, no repositório privado `rafaelcruz-net/eureka-trade-ai` |
| Tronco | `main`, com commits direto; quando a CI fica vermelha, a correção vem no commit seguinte (`team.md`) |
| `ci` | todo PR, todo push para `main` e `workflow_dispatch`; `concurrency` por ref com cancelamento do run anterior |
| `security` | todo PR e todo push para `main` |
| `load-test` | só manual (`workflow_dispatch`, com a escolha do cenário) |
| `captures` | só manual (`workflow_dispatch`) |
| Permissões | `contents: read` em todos; o job `sast` acrescenta só `actions: read`; nenhum segredo, exceto `NVD_API_KEY` no Dependency-Check |
| Ações de terceiros | fixadas pelo SHA do commit (o `WorkflowsTest` confere) |
| Dono dos arquivos | só o responsável altera `.github/workflows/` e as linhas de spec do `scripts/verify.sh` |

## Workflow `ci` (7 jobs, `ubuntu-24.04`)

| Job | Comandos | O que este intent acrescentou e já roda |
|---|---|---|
| `backend` | `docker compose -f docker-compose.yml config --quiet` e o mesmo com `infra/docker-compose.test.yml`; `sh apps/api/mvnw -B -ntp -f apps/api/pom.xml verify` (enforcer, Spotless, Surefire, Failsafe com Testcontainers e PostgreSQL 17, ArchUnit, JaCoCo `check-line-coverage` ≥ 80%); `promtool check rules` em 7 arquivos de `infra/observability/` (`real-alerts`, `marketdata-alerts`, `real-risk-alerts`, `real-execution-alerts`, `real-ops-alerts`, `real-exits-alerts`, `discovery-alerts`); artefato `backend-coverage` (7 dias) | U1: retratos do P&L PAPER, passada, rota da série, limitador, anonimização e retenção (`JdbcPnlSnapshotStoreIT`, `PnlSeriesAssemblerTest`, `PaperPnlHistoryPassTest`/`IT`, `PnlHistoryControllerIT` e as demais). U2: variação de 24 h e tendência (`PriceChangeCalculatorTest`, `TrendAssemblerTest`, `JdbcPriceHistoryQueryIT`, `ScannerTrendsControllerIT`, `ScannerListChange24hIT`). U3: preço horário e a rota da série de preço (`HourlyPriceRulesTest`, `PriceSeriesAssemblerTest`, `HourlyPricePassTest`/`IT`, `HourlyPriceTableIT`, `Migration0036IT`, `TokenPriceHistoryControllerIT`). Comuns: `ChartSeriesSchedulerTest`, `ScannerRateLimitIT`, `MetricsLabelsIT`, `RouteRegistryTest`, `U7ContractsTest`, `RetentionEnforcerDeclarationTest`, `NeverSumModesArchitectureTest`, `ModeBoundaryArchitectureTest` e as contagens dos `Migration00xxIT`. Nenhuma regra de alerta nova ainda (fica para a Observability Setup) |
| `frontend` | `pnpm --dir apps/web install --frozen-lockfile`, `lint`, `format:check`, `typecheck`, `exec jest --coverage` (piso 80%) | `components/charts/` (`chart-geometry`, `LineChart`, `PeriodToggle`, `Sparkline`), `features/dashboard/PnlChartCard` e `pnl-chart-view`, `features/scanner/` (`change24h-format`, `trend-cells`, `useScannerTrends`, `ScannerScreen`, `price-chart-view`, `token-price-detail`, `useTokenPriceHistory`, `AssessmentPanel`), `lib/api/pnl-routes`, `app/theme.test.ts` e os testes de segurança que leem o código |
| `admin` | `pnpm --dir apps/admin install --frozen-lockfile`, `lint`, `format:check`, `typecheck`, `exec jest --coverage` (piso 80%), `check:api` | sem mudança de tela neste intent; continua verde (609 testes) |
| `contract` | `mvnw ... -Dtest=GuestOpenApiContractTest,AdminOpenApiContractTest test`; `pnpm --dir apps/web check:api` | as três rotas novas no `openapi-guest.yaml` (série do P&L, tendências do scanner, série de preço) e o `change24h` da lista; `schema.d.ts` gerado igual |
| `txsigner` | `sh apps/txsigner/mvnw -B -ntp -f apps/txsigner/pom.xml verify` (testes, JaCoCo 80%, Spotless) | sem mudança neste intent; continua verde |
| `smoke` | `pnpm --dir apps/web exec playwright install --with-deps chromium`; `bash scripts/verify.sh` com `IMAGE_TAG` e `BUILD_SHA` iguais ao SHA; artefato `smoke-report` (7 dias) | `e2e/zz-pnl-chart` (4 casos), logo depois de `e2e/zz-paper-real-unico` na linha de specs do `verify.sh`; conferências novas no `e2e/u1-walking-skeleton` (colunas "24h" e "Tendência") e no `e2e/u4-discovery` (grupo "Intervalo", gráfico no 1h e no 1D sem erro, nenhuma violação de CSP com o painel aberto). Total: 110 casos (106 no commit de partida `c4b3d80` mais 4) |
| `e2e` | só no push para `main`, depois dos seis jobs acima: `bash scripts/verify.sh` de novo | os mesmos 110 casos |

Os jobs `backend`, `contract`, `smoke`, `txsigner` e `e2e` guardam a distribuição do Maven wrapper em cache (`~/.m2/wrapper`), por causa do 429 do Maven Central.

## Workflow `security` (4 jobs)

| Job | Comandos | Bloqueia |
|---|---|---|
| `secrets` | Gitleaks na versão de `.gitleaks-version`, com checksum conferido: `gitleaks git` (histórico) e `gitleaks dir` (árvore) | qualquer achado |
| `sast (java-kotlin)` e `sast (javascript-typescript)` | CodeQL v3 (`init`/`analyze`, `upload: never`); o Java compila com `mvnw ... -DskipTests package` | achado de nível `error` (Crítico/Alto); `warning` só avisa |
| `dependencies` | `SecurityExceptionsTest` (exceção vencida volta a bloquear); supressões geradas de `security/exceptions.yml`; OWASP Dependency-Check 12.1.0 com `-DfailBuildOnCVSS=7`; `pnpm audit --audit-level high` em `apps/web` e em `apps/admin` | CVSS ≥ 7 e achado Alto ou Crítico |

Este intent não acrescentou pacote de produção (lista fechada do `real-lint.test.ts` sem mudança), então o `security` roda sobre o mesmo conjunto de dependências.

## Workflows manuais

| Workflow | Comando | Situação neste intent |
|---|---|---|
| `load-test` | `bash scripts/load-test.sh` com `SPRING_PROFILES_ACTIVE=test,loadtest` e `LOAD_SCENARIO` do campo `scenario`; artefato `load-test-report` (30 dias) | o `scripts/load-test.sh` já aceita `charts` e o código do cenário está em `scripts/load/charts.mjs`, com o teste `scripts/load/load-test-charts.test.mjs` (12 de 12, só local). O `load-test.yml` ainda não oferece a opção `charts`: falta a ação 1 do responsável |
| `captures` | `bash apps/web/e2e-captures/run-captures.sh` (Chromium, Firefox e WebKit, 1280 px e 360 px, os dois temas); artefatos `screens` e `captures-report` (14 dias) | `timeout-minutes: 90` hoje; com os dois temas o run estimado é de 1,5 a 2 h: falta a ação 2 do responsável |

## Ponto de controle

`scripts/verify-checkpoint.sh` não roda o `verify.sh` na máquina local desde 2026-12-12 (`project.md`). Ele confere que a árvore não tem mudança fora dos registros do AI-DLC, que o commit está num branch remoto, espera o run do `ci` do commit com `gh run watch --exit-status` e exige o job `smoke` com `success`.

## Mudanças neste intent

Nenhuma mudança no `ci.yml` nem no `security.yml` (Q1 A): os dois já rodam tudo o que o intent criou, e o `ci` 49163904407 e o `security` 49163904496 ficaram verdes no `b08d6de` na primeira tentativa. O `scripts/verify.sh` também não muda; o `e2e/zz-pnl-chart` já está nele.

## Ações do responsável

**1. `.github/workflows/load-test.yml` — opção `charts`.** Trecho copiado do `construction/u3-token-price-chart/code-generation/code-summary.md` ("Ações do fundador"). Ele substitui os trechos da U1 e da U2 e vale sozinho; as linhas `# ...` marcam as partes do arquivo que ficam como estão:

```yaml
# 261211-canvas-charts U1, U2 and U3 (US4.3; U1 NFR1.1 to NFR1.3, NFR7.5; U2 BR5.2, NFR1.1 to NFR1.5; U3 BR6.3, NFR1.1
# to NFR1.4): charts reuses the pnl seed of 20 people and seeds by SQL 1 000 more synthetic accounts, 24 h of 5-minute
# samples of 100 synthetic tokens for the trend and 5 000 synthetic tokens in the list of the scanner (24 h of samples in
# the two simulated sources, about 2.9 million samples, and 20 000 hourly points older than 7 days). At the end of the
# 60 s warm-up it deletes the recent hourly points, so the price pass of the worker recovers 23 hours, and for 10 minutes
# the people read the series of the P&L PAPER (1D, 7D, 30D), the scanner list every 15 s, the trend of 100 tokens once a
# minute and the price series of one token (1h, 4h, 1D) every 10 s. Gates: p95 at most 1 s per route and per window,
# only 200 answers, every trend answer with its 100 items, api and worker below 900 MB, the P&L pass over the 1 000
# accounts below 5 minutes, and an INVALID MEASURE when no price pass that wrote more than one hour ended in the window.
# The GC, the heap, the duration of the price pass, the slowest hour and purge batch and the size of the hourly table are
# recorded without a gate (docs/perf/u1-pnl-chart-<date>.md).
      scenario:
        description: Load scenario (u1, u4, u3, growth, u7, u7-jobs, u6, u5, legal, reacceptance, data-requests, real, pnl-by-mode or charts)
        type: choice
        options:
          - u1
          - u4
          - u3
          - growth
          - u7
          - u7-jobs
          - u6
          - u5
          - legal
          - reacceptance
          - data-requests
          - real
          - pnl-by-mode
          - charts
        default: u1
# ...
    # charts: the seeds of the U1, the U2 and the U3 (the 2.9 million samples of the price take the longest), 11 minutes
    # of load and up to 65 minutes waiting for a writing pass of the P&L (100 to 140 minutes expected).
    timeout-minutes: ${{ inputs.scenario == 'real' && 75 || inputs.scenario == 'pnl-by-mode' && 90 || inputs.scenario == 'charts' && 150 || 360 }}
```

O cenário usa as mesmas variáveis de hoje (`POSTGRES_CONTAINER`, `WORKER_CONTAINER`, `WORKER_MANAGEMENT`); não há variável nova. Depois de colar, o run é `gh workflow run load-test -f scenario=charts --ref main` no SHA a implantar. Os minutos do Actions ficam por conta do responsável (D-20).

**2. `.github/workflows/captures.yml` — limite do job.** No job `captures`, trocar `timeout-minutes: 90` por `timeout-minutes: 180`, antes do primeiro run nos dois temas (`team.md`, pendência da CI). O run é `gh workflow run captures --ref main`.

**3. `.github/workflows/ci.yml` — laço do `promtool`.** Quando a Observability Setup criar o arquivo novo de regras dos gráficos em `infra/observability/`, o responsável acrescenta o nome dele à lista do passo "Alert rules (promtool)" do job `backend` (hoje: `real-alerts marketdata-alerts real-risk-alerts real-execution-alerts real-ops-alerts real-exits-alerts discovery-alerts`). O nome do arquivo é decidido pela Observability Setup; esta etapa não o fixa.

**4. Pendências de sempre da CI (`team.md`), sem mudança neste intent:**

- ações em Node 24 e CodeQL v4 (texto pronto no `ci-config.md` do intent `261113-trading-real-bot`);
- proteção do download do Maven (o 429 do Maven Central derrubou o `smoke` do `08bda54` e o `e2e` do `9e166fc` neste intent; os dois passaram ao repetir só o job);
- `terraform fmt`, `validate` e `test` e o Checkov na CI;
- o `deploy.yml`, antes da primeira implantação, só com o Environment `mainnet` e o portão de `## Deployment`; antes dele, o `WorkflowsTest` passa a aceitar `id-token: write` só nesse arquivo.

O teste `node:test` dos cenários de carga continua fora da CI, como nos cenários anteriores (Q1 A).

## Artefatos

Não há repositório de artefatos novo. As imagens da API, do worker, do web, do admin e do TxSigner continuam marcadas com o SHA do commit (`IMAGE_TAG`), e a publicação delas no ECR é do `deploy.yml` e do passo do fundador com MFA. Os relatórios ficam anexados ao run: `backend-coverage`, `smoke-report`, `codeql-*`, `dependency-check`, `load-test-report`, `screens` e `captures-report`.

## Falhas de infraestrutura

Um 429 do Maven Central é falha de infraestrutura: repete-se só o job que falhou (`gh run rerun <id> --failed`) e registra-se o caso como defeito, sem mudar o código (`project.md`, Corrections e Walking Skeleton).

## Assumptions & Open Questions

- A suíte `apps/web/e2e-captures/captures.spec.ts` fotografa o painel e o scanner (W02 e W03), mas não abre o painel do detalhe do token. Por isso o run do `captures` sozinho não prova o painel do detalhe em 360 px (U3-NFR10.1, `TGT-CAPTURES`), que o Build and Test deixou para as capturas. Fechar esse ponto exige acrescentar a captura do detalhe à suíte (código de teste, não workflow) ou aceitar outra prova. A decisão é do fundador e não muda a CI.
- A suíte de capturas continua gravando as imagens nas pastas do registro `261206-frontend-redesign`, que o passo "Collect the screenshots" do `captures.yml` recolhe. As imagens deste intent saem no artefato `screens`, sob esse caminho.
