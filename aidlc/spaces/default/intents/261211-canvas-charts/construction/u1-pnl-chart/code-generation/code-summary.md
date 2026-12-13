# Resumo do código — U1 `u1-pnl-chart`

Base: `code-generation-plan.md` aprovado (Steps 1 a 23), `unit-test-instructions.md` e o Testing Contract `custom` (`sha256:16e18d9e...`). A lista completa de arquivos está em `source-manifest.json`, e o rastreio de cada AC, BR e NFR está em `traceability.json`.

## Situação dos passos

- **Steps 1 a 22:** feitos e marcados no plano.
- **Step 23:** não está marcado.
  - O Jest do `apps/web` com o piso de cobertura rodou e passou.
  - O comando da Unit no backend, com o JaCoCo, foi interrompido por falta de memória na máquina e não foi repetido.
  - O piso de 80% do backend fica para o run do `ci` do commit, no job `backend` (`mvnw verify`). Pela prática do time, esse run vale como prova quando a máquina local não aguenta.

## Arquivos

**Backend, criados:**
- `shared.scheduling`: `SeriesPass`, `PassOutcome`, `ChartSeriesScheduler` e `ChartSeriesHealthIndicator`.
- Changeset `0035-pnl-snapshot.sql`.
- `pnl.domain`: `SeriesValue`, `PnlSnapshot`, `SeriesPoint`, `PnlSeries` e `PnlSeriesAssembler`.
- `pnl.api.AccountRef`.
- `pnl.application`: `PaperTotalAt`, `PaperTotalAtService` e `PaperPnlHistoryQuery`.
- `pnl.infra`: `JdbcPnlSnapshotStore`, `PaperPnlHistoryPass`, `PnlRetentionDeclarationConfig` e `PnlSnapshotTestSeeder`.
- `pnl.web`: `PnlHistoryController`, `PnlHistoryDtos` e `PnlHistoryRateLimiter`.

**Backend, modificados:**
- `openapi-guest.yaml`: só acréscimos, com a rota C1 e os esquemas.
- `BotDirectory` e `BotDirectoryImpl`, com `accountsWithPaperBots`, mais o `JdbcBotRepository`.
- `PnlDtos` e `ReconciliationRunLimiterEvictionJob`.
- `Enforcer`, `RetentionCatalog` e `RetentionConformance`.
- `RuntimeSettingsGuard`: pools 32 e 40.
- `application-worker.yml`, `db.changelog-master.yaml` e `route-registry.yml`.

**Infraestrutura:**
- `docker-compose.yml`: `worker` com 32 e 40.
- `infra/docker-compose.real.yml`: `worker` com 33 e 41.
- `infra/terraform/main.tf`, `close_requests_flag.tftest.hcl` e `services_secrets.tftest.hcl`: 32 e 40.

**Carga:**
- Criados: `scripts/load/charts.mjs` e `scripts/load/load-test-charts.test.mjs`.
- Ajustados: `scripts/load/load-test.mjs` (registro do cenário) e `scripts/load-test.sh` (caso `charts`).

**Tela:**
- `components/charts`: `chart-geometry.ts`, `LineChart.tsx` e `PeriodToggle.tsx`, com os testes.
- `features/dashboard`: `PnlChartCard.tsx` e `pnl-chart-view.ts`, com os testes.
- Ajustados: `messages.ts`, `DashboardScreen.tsx` e `CardError.tsx`.
- Gerados ou ajustados: `schema.d.ts`, `guest-api.ts` e `pnl-routes.test.ts`.
- `lib/theme/contrast.ts` e `app/theme.test.ts`: pares de contraste do gráfico.
- Spec da fatia: `apps/web/e2e/zz-pnl-chart/pnl-chart.spec.ts`.

Nenhum arquivo apagado. `.github/workflows/` e as linhas de spec do `verify.sh` não foram tocados.

## Decisões de implementação

- **A tabela recusa outro modo e dado incoerente:**
  - `pnl_snapshot` tem `CHECK (mode = 'PAPER')`.
  - O `CHECK` de status usa `IS NOT DISTINCT FROM`. O teste escrito antes achou o defeito: no PostgreSQL, um `CHECK` que dá NULL passa, e um `UNKNOWN` sem motivo era aceito.
  - O login da aplicação perde `UPDATE` e `TRUNCATE` na tabela, o que deixa o retrato imutável no próprio banco.
- **Passada:**
  - `PaperTotalAt` faz a leitura numa transação só de leitura, com o mesmo cálculo do `PaperModeBlockReader`.
  - A gravação é `REQUIRES_NEW` com `ON CONFLICT DO NOTHING` e `lock_timeout` de 1 s.
  - A limpeza é feita em lotes de 10 000 e para quando a passada chega a 4 min.
  - A trava ShedLock `charts_pnl_pass` tem `lockAtMostFor` de 4 min 30 s.
- **Contas anonimizadas:** saem da consulta pela porta pública `AccountAnonymizationPort.anonymizedAmong`, sem ler a tabela de outro módulo. A consulta passa à página seguinte quando uma página vem só com contas anonimizadas.
- **Rota:** a ordem é limitador, depois validação, depois banco. Um `period` fora da caixa exata dá `400` sem eco do valor. O limite é de 30 por minuto por pessoa, com `Retry-After`.
- **Gráfico:** é um SVG sem atributo `style`. Os pontos vêm de uma função pura (`chart-geometry.ts`), e a lacuna `unknown` nunca é ligada aos pontos vizinhos.

## Desvios do plano

1. **Saúde da passada:** no lugar de ajustar a `LedgerJobsHealth`, que só existe na API, entrou o `ChartSeriesHealthIndicator` no `worker`. Ele fica DOWN depois de 15 min sem passada e não entra na liveness nem na readiness.
2. **Testes de privacidade:** o plano citava `PrivacyRetentionConformanceTest` e `AnonymizationIT`, que não existiam. Eles foram criados como classes novas. Os testes de hoje (`RetentionConformanceTest`, `AnonymizationKeepsHistoryIT` e outros) continuam verdes.
3. **`PassOutcome`:** ganhou `accountFailures` e `skippedLocked`, que as métricas NFR8.1 e NFR8.5 pedem.
4. **`SeriesValue`:** criado no Step 4, porque a tabela já precisava dele, e não no Step 6.
5. **`application-worker.yml`:** o pool de conexões padrão também passa de 39 para 40, para bater com o `MIN_WORKER_POOL`.
6. **`scripts/load-test.sh`:** ganhou o caso `charts`, que não estava no plano. Sem ele o script recusa o cenário.
7. **Resumo da rota no OpenAPI:** diz "nunca somada a outro modo", porque a guarda de hoje proíbe a palavra REAL fora das rotas do REAL.

## Testes

**Ordem antes do código (Steps 3, 5, 7 e 15).** Cada caso falhou primeiro na compilação, por tipo ausente, e passou depois da implementação:

| Classe | Resultado |
|---|---|
| `JdbcPnlSnapshotStoreIT` | 7/7 |
| `PnlSeriesAssemblerTest` | 12/12 |
| `PaperPnlHistoryPassTest` | 11/11 |
| `PaperPnlHistoryPassIT` | 7/7 |
| `PrivacyRetentionConformanceTest` | 4/4 |

O `AnonymizationIT` passou assim que compilou, porque o comportamento que ele confere já vinha do Step 9.

**Demais testes novos do backend:**

| Classe | Resultado |
|---|---|
| `BotDirectoryAccountsWithPaperBotsIT` | 6/6 |
| `PnlHistoryControllerIT` | 7/7 |
| `PnlHistoryRateLimiterTest` | 5/5 |
| `ChartSeriesSchedulerTest` | 6/6 |
| `PnlSnapshotTestSeederIT` | 3/3 |
| `AnonymizationIT` | 1/1 |

**Testes existentes do backend conferidos e verdes:** `GuestOpenApiContractTest` (23), `RouteRegistryTest` (9), `ArchitectureTest` (16), `NeverSumModesArchitectureTest` (6), `ModeBoundaryArchitectureTest` (5), `PnlViewsArchitectureTest` (8), `LedgerArchitectureTest` (8), `BotsArchitectureTest` (18), `U3ArchitectureTest` (4), `RuntimeSettingsGuardWorkerCountTest` (4), `U5SettingsTest` (6), `RuntimeSettingsGuardMismatchPoolTest` (3), `ComposeFilesTest` (28), `WorkerProcessRoleContextIT` (5), `ProcessRoleContextIT` (6), `RetentionConformanceTest` (16), `RetentionCatalogTest` (11), `AnonymizationKeepsHistoryIT` (3), `AnonymizationNoWalletLeftIT` (2), `DefaultProfileHasNoSeedIT` (2), `SmokeAccountSeederIT` (3) e `Migration0034IT` (7).

**Tela:**
- O Jest completo com `--coverage` passou: 131 suítes, 1 589 testes e **94,84% de linhas**.
- Cobertura dos arquivos novos:
  - `LineChart.tsx`, `PeriodToggle.tsx` e `chart-geometry.ts`: 100%;
  - `PnlChartCard.tsx`: 94,28%;
  - `pnl-chart-view.ts`: 98,59%.
- `tsc --noEmit` e `eslint` estão limpos.
- `check:api`: o `schema.d.ts` bate com o `openapi-guest.yaml`.

**Carga:** `node --test scripts/load/load-test-charts.test.mjs` passou 4/4.

### Testes escritos e não executados nesta etapa

- **`apps/web/e2e/zz-pnl-chart/pnl-chart.spec.ts` (4 casos):** precisa do ambiente do `verify.sh` e da linha do spec, que é sua. Por enquanto só aparece no `playwright test --list` e passa no lint e nos tipos.
- **Comando completo da Unit no backend, com o JaCoCo:** interrompido por falta de memória na máquina. O piso de 80% do backend fica para o job `backend` do `ci`.
- **Testes do Terraform (`close_requests_flag`, `services_secrets`):** rodam à mão, por você, antes do próximo `apply`.
- **Cenário de carga `charts` de verdade:** roda no workflow `load-test`, que é manual.

### Testes existentes ajustados

| Teste | Por quê |
|---|---|
| `Migration0034IT`, `AnonymizationMigrationIT` | A contagem de changesets ganha +2 por causa da 0035. |
| `AttributionFailureGateIT` | O dublê de `BotDirectory` ganha o método novo, só para compilar. |
| `RouteRegistryTest` | A lista fechada de rotas CLIENT ganha `GET /api/v1/pnl/paper/history`. |
| `GuestOpenApiSlice`, `GuestOpenApiContractTest` | Entram o controlador novo, dois dublês e um caso da C1. |
| `RuntimeSettingsGuardWorkerCountTest`, `U5SettingsTest`, `WorkerProcessRoleContextIT`, `ComposeFilesTest`, `RuntimeSettingsGuardMismatchPoolTest` | Os pools do `worker` passam de 31 e 39 para 32 e 40 (no REAL, 33 e 41). A soma de conexões vai de 70 para 71 (no REAL, de 81 para 82), e a lista `WORKER_JOBS` ganha o `ChartSeriesScheduler`. |
| `DefaultProfileHasNoSeedIT` | Confere também que o seeder novo não existe no perfil padrão. |
| `RetentionDeclarations` | Entra a declaração nova da limpeza. |
| `ArchitectureTest`, `NeverSumModesArchitectureTest`, `PnlViewsArchitectureTest` | Os tipos novos entram como só PAPER, e há regras novas: `shared.scheduling`, `accountsWithPaperBots` e `PaperTotalAt`. |
| `app/theme.test.ts`, com o `contrast.ts` | Entram os pares de contraste da linha do gráfico, 3:1 nos dois temas. |
| `features/auth/test-support.tsx` | O `fakeApi` ganha `getPaperPnlHistory`. |
| `U7ContractsTest`, `RetentionEnforcerDeclarationTest`, `RuntimeSettingsGuardUndoWindowTest` | Corrigidos depois do primeiro `ci` vermelho do commit `fbfae0e`: a lista de rotas do P&L ganha `GET /api/v1/pnl/paper/history`, a lista de limpezas ganha `pnlSnapshotPurge` (31 dias, a partir da hora do retrato) e o `worker` do teste passa a usar os pools 32 e 40. |
| `AuditArchitectureTest` | O `PaperTotalAtService` montava o `Principal` direto, e a regra NFR6.1 recusou. Agora quem monta o dono da conta é o `AccountRef.owner()`, no mesmo padrão do `BotRef.owner()`, e a regra ganha o `AccountRef` ao lado do `Bot` e do `BotRef`. |
| `Migration0026IT`, `Migration0032IT`, `Migration0033IT` | Corrigidos depois do segundo `ci` (commit `5f1c596`): a contagem de changesets desfeitos ganha +2 por causa da 0035, como o `Migration0034IT`; o rollback da 0035 passa nesses testes. |
| `PnlHistoryControllerIT` | Também no segundo `ci`: o teste procurava "1d" no corpo inteiro do erro, e o `correlationId` aleatório do run tinha "1d". O teste agora tira o `correlationId` antes de conferir que o valor recebido não volta na resposta. |
| `apps/admin/src/lib/theme/contrast.ts` | O teste de paridade do admin exige a cópia exata do `contrast.ts` do web, que ganhou os pares do gráfico. |

O `DashboardScreen.test.tsx` não precisou de ajuste.

## Ações do fundador

**1. `scripts/verify.sh`.** Na lista de specs, acrescente `e2e/zz-pnl-chart` logo depois de `e2e/zz-paper-real-unico`:

```
... e2e/u3-real-csp e2e/theme-first-paint e2e/zz-paper-real-unico e2e/zz-pnl-chart e2e/zz-discovery-paper e2e/zz-bot-deletion e2e/zz-real-discovery e2e/zz-real-close-delete e2e/zz-u2-screen-width
```

O spec só lê dados. Ele depende do bot PAPER que o `zz-paper-real-unico` cria e dos retratos do `PnlSnapshotTestSeeder`.

**2. `.github/workflows/load-test.yml`.** Trecho do cenário novo:

```yaml
# 261211-canvas-charts U1 (US4.3; NFR1.1 to NFR1.3, NFR7.5): charts reuses the pnl seed of 20 people, reads the series
# of the P&L PAPER over 1D, 7D and 30D for 10 minutes after 60 s of warm-up (p95 at most 1 s, api and worker below
# 900 MB) and measures the hourly pass of the worker over 1 000 more synthetic accounts (below 5 minutes); the GC and
# the heap are recorded without a gate (docs/perf/u1-pnl-chart-<date>.md).
      scenario:
        description: Load scenario (u1, u4, u3, growth, u7, u7-jobs, u6, u5, legal, reacceptance, data-requests, real, pnl-by-mode or charts)
        type: choice
        options:
          # ... the options of today ...
          - pnl-by-mode
          - charts
# ...
    timeout-minutes: ${{ inputs.scenario == 'real' && 75 || inputs.scenario == 'pnl-by-mode' && 90 || inputs.scenario == 'charts' && 150 || 360 }}
```

Antes da publicação, se o relatório da carga medir mais de 200 ms por conta ou mais de 4 min de passada, o caminho é rever o tamanho do lote e paralelizar as contas dentro da passada. O `charts.mjs` já escreve essa orientação no relatório.

**3. Terraform.** Rode os testes à mão antes do próximo `apply`.
