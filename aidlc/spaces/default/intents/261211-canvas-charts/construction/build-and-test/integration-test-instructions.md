# Instruções dos testes de integração — Gráficos do canvas

Base: os `code-summary.md` e `unit-test-instructions.md` das três Units, `inception/contract-design/contract-summary.md` (C1 a C8) e `team.md` (Testing Posture: determinismo, testes obrigatórios por risco das séries).

A estratégia do intent é `Standard`: testes de unidade mais testes de integração nas fronteiras principais, e ponta a ponta onde os requisitos pedem.

## Ferramentas e ambiente

- **Backend:** JUnit 5 e Testcontainers (PostgreSQL real em contêiner, com as mesmas migrações Liquibase da aplicação, inclusive `0035` e `0036`). Os ITs rodam no Failsafe dentro do `mvnw verify`. Relógio injetável, sem `now()` no domínio, e nenhum acesso de rede real.
- **Tela:** Jest com Testing Library, com o `fakeApi` de `features/auth/test-support.tsx` (ganhou `getPaperPnlHistory`, `getScannerTrends` e `getTokenPriceHistory`).
- **Ponta a ponta:** Playwright, no ambiente do `verify.sh`, com o adaptador de mercado simulado, o validador Solana local e o KMS simulado.
- **Dados de teste:** fixtures sem carteira, mint ou pessoa real; mints sintéticos em Base58 determinísticos; o `PnlSnapshotTestSeeder` (só no perfil `test`) grava 24 horas de retratos com uma hora `UNKNOWN` na 12ª posição.

## Fronteiras e como cada uma é testada

| Fronteira | Contrato | Testes |
|---|---|---|
| `pnl` ↔ ledger (cálculo do total na passada) | `PaperTotalAt` (C5), mesmo cálculo do `PaperModeBlockReader`, só pelo `LedgerReadModel` | `PaperPnlHistoryPassIT` (igualdade com o bloco PAPER, transações sem aninhar, duas passadas na mesma hora), `PnlViewsArchitectureTest` |
| `pnl` ↔ `bots` (contas com bot PAPER, fora do tenant) | `BotDirectory.accountsWithPaperBots` (C8), só chamada pela passada | `BotDirectoryAccountsWithPaperBotsIT` (paginação de 200, anonimizadas fora, bots excluídos dentro), regra ArchUnit nova no `PnlViewsArchitectureTest` |
| `pnl` ↔ banco (retratos) | tabela `pnl_snapshot`, `CHECK (mode = 'PAPER')`, chave (tenant, conta, hora), sem `UPDATE` nem `TRUNCATE` para o login da aplicação | `JdbcPnlSnapshotStoreIT`, `Migration0034IT` e demais contagens de changesets |
| Navegador ↔ rota da série do P&L | C1, `GET /api/v1/pnl/paper/history` | `PnlHistoryControllerIT` (isolamento entre duas contas, `400` sem eco, `429` com `Retry-After`, termos), `RouteRegistryTest`, `U7ContractsTest`, `GuestOpenApiContractTest`, `pnl-routes.test.ts` |
| `scanner` ↔ `marketdata` (variação e tendência) | `PriceHistoryQuery` (C6), só pela interface pública | `U4ArchitectureTest`, `JdbcPriceHistoryQueryIT` (`EXPLAIN` sem `Seq Scan`, volume do ambiente local), `ScannerListChange24hIT` |
| Navegador ↔ lista do scanner e tendência | C2 (`change24h` em `ScannerRow`) e C3 (`GET /api/v1/scanner/trends`) | `ScannerTrendsControllerIT` (duas contas, validação, `503` no tempo máximo), `ScannerRateLimitIT` (lista e tendência dividem as 60 leituras; `401` não conta), `scanner-trends-routes.test.ts` |
| `marketdata` ↔ banco (preço horário) | tabela horária (changeset `0036`), chave (token, hora), uma instrução `INSERT … SELECT` por hora | `HourlyPriceTableIT`, `Migration0036IT`, `HourlyPricePassIT` (hora inteira ou nada, `lock_timeout`, repetição sem duplicata, falha no meio, `EXPLAIN`) |
| Navegador ↔ série de preço do token | C4, `GET /api/v1/tokens/{chain}/{mint}/price-history` | `TokenPriceHistoryControllerIT` (três respostas, duas contas, `404 TOKEN_NOT_FOUND`, `400` sem eco, `503`), `JdbcPriceHistoryQuerySeriesIT`, `ProblemResponseTest`, `token-price-history-routes.test.ts` |
| Agendador ↔ passadas | `SeriesPass` e `PassOutcome` (C5), cron UTC a cada 5 min, P&L antes do preço | `ChartSeriesSchedulerTest` (ordem, falha isolada, saúde com as duas passadas), `RuntimeSettingsGuardWorkerCountTest` |
| Métricas ↔ operação | rótulos só de enum | `MetricsLabelsIT`, `ScannerMetricsTest` |
| Navegador ↔ web ↔ API ↔ banco | a fatia de ponta a ponta | `bash scripts/verify.sh`: `e2e/zz-pnl-chart` (gráfico do P&L, lacuna, 7D e 30D, 360 px, CSP), `e2e/u1-walking-skeleton/smoke.spec.ts` (colunas "24h" e "Tendência") e `e2e/u4-discovery/smoke.spec.ts` (gráfico de preço no detalhe, "Intervalo", CSP) |

## Como rodar

Os ITs de uma Unit, sem o JaCoCo (comandos finais dos `code-summary.md`):

```bash
./apps/api/mvnw -f apps/api/pom.xml -Djacoco.skip=true -Dtest=none -Dsurefire.failIfNoSpecifiedTests=false \
  -Dit.test='JdbcPnlSnapshotStoreIT,PaperPnlHistoryPassIT,BotDirectoryAccountsWithPaperBotsIT,PnlHistoryControllerIT,PnlSnapshotTestSeederIT,AnonymizationIT' verify
./apps/api/mvnw -f apps/api/pom.xml -Djacoco.skip=true -Dtest=none -Dsurefire.failIfNoSpecifiedTests=false \
  -Dit.test='JdbcPriceHistoryQueryIT,ScannerTrendsControllerIT,ScannerListChange24hIT,ScannerRateLimitIT' verify
./apps/api/mvnw -f apps/api/pom.xml -Djacoco.skip=true -Dtest=none -Dsurefire.failIfNoSpecifiedTests=false \
  -Dit.test='HourlyPriceTableIT,Migration0036IT,HourlyPricePassIT,JdbcPriceHistoryQuerySeriesIT,TokenPriceHistoryControllerIT,MetricsLabelsIT' verify
```

A integração completa:

```bash
./apps/api/mvnw -B -ntp -f apps/api/pom.xml verify
bash scripts/verify.sh
```

Na máquina local, rode os ITs em grupos pequenos; a suíte completa e o `verify.sh` valem pelo run do `ci` do commit.

## Cobertura esperada

- Backend: 80% de linhas no JaCoCo mesclado (unidade e integração), conferido pelo `jacoco:check`.
- `apps/web` e `apps/admin`: 80% de linhas no Jest (`coverageThreshold.global.lines`).
- Ponta a ponta: sem piso de cobertura; todos os casos do `verify.sh` verdes. A referência medida no commit de partida `c4b3d80` é de 106 casos no grupo único do Playwright; com os 4 casos de `e2e/zz-pnl-chart`, a referência deste intent passa a 110.

## Assumptions & Open Questions

None.
