# Instruções de testes de integração — intent `261216-web-canvas-fidelity`

Estratégia de testes: `Standard` (unitários mais integração nas fronteiras principais). Piso de 80% de linhas em cada parte (`apps/web`, `apps/admin`, `apps/api`, `apps/txsigner`), sem exclusão nova.

## Fronteiras que este intent toca

| Fronteira | Unidades | Testes |
|---|---|---|
| `bots` → `ledger.api` / `realexecution.api` (última ordem em lote) | U2 | `BotListLastOrderIT`, `LastPaperExecutionByBotIT`, `LastConfirmedRealOrderByBotIT`, `BotsArchitectureTest`, `U5AdminFilterArchitectureTest` |
| `pnl` → `ledger.api` (patrimônio PAPER, contagem de ordens) | U2, U3 | `PaperEquityQueryIT`, `PaperEquityControllerIT`, `PaperExecutionCountIT`, `PnlRoutesU3IT`, `LedgerArchitectureTest`, `PnlViewsArchitectureTest` |
| `ledger` → `marketdata.api` (símbolo do token por página) | U3 | `PnlRoutesU3IT` (uma leitura por página com 1 e 100 lançamentos; falha vira `UNKNOWN`) |
| `pnl` (retratos das pontas da janela, janela anterior) | U3 | `PeriodTotalsTest`, `PaperPeriodComparisonIT`, `PnlWindowsTest`, `PnlWindowsPreviousWindowTest`, `PnlRoutesU3IT` |
| `identity` (conta com `createdAt`) | U3 | `AccountRouteIT`, `PnlRoutesU3IT` |
| Banco (migração aditiva `0037`, índice parcial) | U2 | `Migration0037IT` e as contagens de changesets dos `Migration00xxIT` |
| Contrato API ↔ app | U2, U3 | `GuestOpenApiContractTest`, `RouteRegistryTest`, `U7ContractsTest`, `check:api` (web e admin) |
| Modos nunca somados | U2, U3 | `NeverSumModesArchitectureTest` |
| `apps/web` ↔ `apps/admin` (kit e tema) | U1 a U4 | `parity.test.ts`, `theme.test.ts`, `font-guard.test.ts` dos dois apps |
| Navegador → web → API → banco (pilha inteira) | U1 a U4 | os 112 casos Playwright do `verify.sh` |

Contagem de consultas: o `CountingDataSourceConfig` (proxy de `DataSource` só no código de teste) mede no máximo uma consulta a mais por modo na lista de bots, no máximo duas no patrimônio e na comparação, e uma na contagem e nos símbolos por página.

## Como rodar

Backend (Testcontainers com PostgreSQL real e as migrações da aplicação; relógio injetável):

```bash
sh apps/api/mvnw -f apps/api/pom.xml -B -ntp verify
```

Execução focada (pesada nesta máquina; preferir a CI):

```bash
sh apps/api/mvnw -f apps/api/pom.xml -B -ntp test -Dtest='PeriodTotalsTest,PaperEquityCalculatorTest,PnlWindows*,*ArchitectureTest,GuestOpenApiContractTest,RouteRegistryTest,U7ContractsTest' -Djacoco.skip=true
sh apps/api/mvnw -f apps/api/pom.xml -B -ntp test-compile failsafe:integration-test failsafe:verify -Dit.test='BotListLastOrderIT,LastPaperExecutionByBotIT,LastConfirmedRealOrderByBotIT,PaperEquityQueryIT,PaperEquityControllerIT,PaperPeriodComparisonIT,PaperExecutionCountIT,PnlRoutesU3IT,AccountRouteIT,Migration0037IT' -Djacoco.skip=true
```

Paridade web ↔ admin (de dentro de `apps/admin`):

```bash
npx --no-install jest src/lib/theme src/app/font-guard.test.ts src/app/theme.test.ts
```

Ponta a ponta: `bash scripts/verify.sh`, só na CI (`smoke` em todo push e PR; `e2e` no push para `main`). Localmente, só a listagem:

```bash
# em apps/web, com as 31 pastas do verify.sh
npx --no-install playwright test --list --project=chromium e2e/u1-walking-skeleton … e2e/zz-admin-default-filter
```

Cenários de carga (só a estrutura; o run com carga é o workflow manual `load-test`):

```bash
node --test 'scripts/load/*.test.mjs'
```

## Dados de teste

- Fixtures sem carteira, mint ou dado pessoal real; nenhuma rede real; adaptador de mercado simulado.
- Cada teste de integração cria os próprios dados; o `LockOrderIT` roda num banco próprio desde o commit `1f4c274`, para não depender do estado de outros testes.
- Specs que mudam a conta do smoke ficam em pastas `zz-` e rodam por último.

## Resultado nesta etapa

Ver `test-results.md`: backend 3037 unitários e 2127 de integração verdes no `ci` 50193142200; os ITs das fronteiras acima aparecem no log, todos com 0 falhas.
