# Instruções de teste — U1 `u1-pnl-chart`

Base: `code-generation-plan.md` desta Unit, `team-practices.md` (Testing Posture) e o Testing Contract do plano (`custom`, estratégia `standard`, piso de 80%).

## Ferramentas

- **Backend (`apps/api`):** JUnit 5, Testcontainers com PostgreSQL real e as migrações da aplicação, ArchUnit e JaCoCo, pelo Maven Wrapper. Não há configuração nova: o `pom.xml` e o JaCoCo com 80% já existem.
- **Tela (`apps/web`):** Jest com Testing Library e `coverageThreshold.global.lines = 80`, que já existem, e o Playwright para o spec da fatia.
- **Carga:** `node:test` em `scripts/load/`, que já existe.

## Como rodar só os testes desta Unit

Todos os comandos rodam a partir da raiz do repositório.

**Backend, unidade e integração da Unit:**

```bash
./apps/api/mvnw -f apps/api/pom.xml -Dtest='JdbcPnlSnapshotStoreIT,PnlSeriesAssemblerTest,PaperPnlHistoryPassTest,PaperPnlHistoryPassIT,BotDirectoryAccountsWithPaperBotsIT,PnlHistoryControllerIT,PnlHistoryRateLimiterTest,ChartSeriesSchedulerTest,PnlSnapshotTestSeederIT,PrivacyRetentionConformanceTest,AnonymizationIT,RuntimeSettingsGuardWorkerCountTest,NeverSumModesArchitectureTest,ModeBoundaryArchitectureTest,PnlViewsArchitectureTest,ArchitectureTest' -Dsurefire.failIfNoSpecifiedTests=false -Dfailsafe.failIfNoSpecifiedTests=false verify
```

O comando roda o Spotless, os testes nomeados e o JaCoCo. O relatório fica em `apps/api/target/site/jacoco/`.

**Comando pronto antes do primeiro teste escrito antes do código (Step 1 do plano).** Ele roda com os testes de hoje, antes de criar os novos:

```bash
./apps/api/mvnw -f apps/api/pom.xml -Dtest='NeverSumModesArchitectureTest,RuntimeSettingsGuardWorkerCountTest' -Dsurefire.failIfNoSpecifiedTests=false test
```

**Tela, Jest da Unit:**

```bash
pnpm --dir apps/web exec jest src/components/charts src/features/dashboard/PnlChartCard.test.tsx src/features/dashboard/pnl-chart-view.test.ts src/features/dashboard/DashboardScreen.test.tsx src/lib/api/pnl-routes.test.ts src/lib/theme src/features/real/real-lint.test.ts --coverage=false
```

**Spec da fatia (Playwright), com o ambiente do `verify.sh` no ar:**

```bash
pnpm --dir apps/web exec playwright test e2e/zz-pnl-chart
```

**Cenário de carga, a lógica do relatório:**

```bash
node --test scripts/load/load-test-charts.test.mjs
```

O piso de 80% é conferido no build completo de cada parte (`mvnw verify` e Jest com `--coverage`), que a CI roda. Os comandos acima só limitam o que roda localmente durante a Unit.

## Cobertura esperada

- 80% de linhas no backend, com unidade e integração mescladas, e no `apps/web`, sem exclusão nova.
- Nas classes novas da passada, da montagem e da rota, a meta é passar de 90%, porque são núcleo financeiro.

## Volume (estratégia `standard`)

| Componente | Testes |
|---|---|
| `JdbcPnlSnapshotStore` (integração) | 7 |
| `PnlSeriesAssembler` (unidade) | 12 |
| `PaperPnlHistoryPass` (unidade e integração) | 14 |
| `accountsWithPaperBots` (integração) | 6 |
| `PnlHistoryController` e `PnlHistoryRateLimiter` | 12 |
| `ChartSeriesScheduler` | 6 |
| Privacidade (conformidade e anonimização) | 4 |
| Seeder de teste | 3 |
| ArchUnit novos | 5 |
| `chart-geometry`, `LineChart` e `PeriodToggle` | 22 |
| `pnl-chart-view` e `PnlChartCard` | 18 |
| `pnl-routes` | 2 |
| Spec da fatia | 1 arquivo com 4 casos |
| Cenário de carga | 4 |

## Dublês e dados de teste

- **Relógio:** sempre o `Clock` injetável, fixado em instantes UTC exatos (`hh:14:59`, `hh:15:00`, `hh:17:30`, `hh:20:00`, `06:10`, `06:20`, `00:10`). Nunca `now()` no domínio.
- **Total do P&L:** nos testes de unidade da passada, o `PaperTotalAt` é um dublê que devolve um total conhecido ou desconhecido. Nos de integração, o total vem do ledger PAPER real semeado no Testcontainers, com o mercado simulado, e é comparado ao `PaperModeBlockReader` no mesmo instante.
- **Contas e bots:** contas fictícias com `UUID` fixos e bots PAPER ativo, parado, excluído e excluído com posição. Nunca carteira, mint ou dado pessoal reais.
- **Navegador:** no Jest, o cliente da API é dublado com respostas montadas a partir dos tipos gerados. Os temporizadores e o aleatório são falsos (`jest.useFakeTimers`, `Math.random` injetado).
- **Isolamento:** cada teste de integração cria o próprio tenant e não depende da ordem de execução.
- **Spec da fatia:** usa a conta do smoke e os retratos do `PnlSnapshotTestSeeder`. Roda depois do `zz-paper-real-unico`, que cria o bot PAPER.

## Regras

- Um teste instável é um defeito e nunca é ignorado.
- Os testes escritos antes do código (Steps 3, 5, 7 e 15) falham antes da implementação. O commit da implementação mostra a passagem do vermelho para o verde.
