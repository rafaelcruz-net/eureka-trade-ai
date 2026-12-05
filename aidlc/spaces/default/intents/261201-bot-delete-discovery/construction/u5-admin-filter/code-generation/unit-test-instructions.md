# Instruções de testes — U5 `u5-admin-filter`

Base: `code-generation-plan.md` desta Unit (passos 2 a 17) e o Testing Contract colado nele (estratégia `standard`, piso de 80%).

## Ferramentas

- Backend (`apps/api`): JUnit 5, Spring Boot Test, Testcontainers (PostgreSQL 17 com as migrações da aplicação), ArchUnit e JaCoCo. Os unitários (`*Test`) rodam pelo Surefire, e a integração (`*IT`) pelo Failsafe.
- App admin (`apps/admin`): Jest com Testing Library (`coverageThreshold.global.lines = 80`).
- Ponta a ponta: Playwright a partir do `apps/web`.
- O `pnpm` não está no PATH desta máquina; use `corepack pnpm@10.18.3`.

## Comandos desta Unit

Formatação, antes dos testes:

```bash
cd apps/api && ./mvnw -q spotless:apply
```

Unitários e ArchUnit do backend:

```bash
cd apps/api && ./mvnw -q -Dsurefire.failIfNoSpecifiedTests=false -Dtest='DefaultFilterPolicyTest,BetaGoalsCalculatorTest,U8ArchitectureTest,U5AdminFilterArchitectureTest,AdminOpenApiContractTest' test
```

Integração do backend:

```bash
cd apps/api && ./mvnw -q -DskipTests=false -Dtest=none -Dsurefire.failIfNoSpecifiedTests=false -Dit.test='RiskBandLimitsIT,DiscoveryUsageIT,FirstLoginIT,PaperFirstOrderIT,DefaultFilterCreationIT,AdminDiscoveryControllerIT,AdminBetaGoalsControllerIT,AdminDiscoveryPerformanceIT,AdminDiscoveryLogsIT' verify
```

App admin:

```bash
corepack pnpm@10.18.3 --dir apps/admin exec jest src/features/default-filter/DefaultFilterPage.test.tsx src/features/beta-goals/BetaGoalsPage.test.tsx
corepack pnpm@10.18.3 --dir apps/admin run check:api
```

Ponta a ponta (com o ambiente do `verify.sh` no ar):

```bash
corepack pnpm@10.18.3 --dir apps/web exec playwright test e2e/zz-admin-default-filter
```

O teste da amostra da CoinGecko (`CoinGeckoSampleFilterTest`) só roda depois que o fundador grava a amostra com `bash scripts/record-coingecko-sample.sh`. A partir daí, ele entra no comando de unitários acima.

## Cobertura

- 80% de linhas no backend (JaCoCo, unitários e integração mesclados) e no `apps/admin` (Jest). O piso não muda.
- O `mvnw verify` completo, com o JaCoCo, costuma morrer por falta de memória nesta máquina. Nesse caso, a cobertura e a suíte inteira são conferidas no run `ci` do commit da Unit (team.md, Verificação dos pontos de controle).

## Volume esperado (estratégia Standard)

| Componente | Testes |
|---|---|
| `DefaultFilterPolicy` | 8 unitários |
| `BetaGoalsCalculator` | 8 unitários |
| `RiskBandLimits`, `DiscoveryUsage`, `FirstLogin`, `PaperFirstOrder` | 3 + 6 + 3 + 5 de integração |
| Criação e auditoria | 8 de integração |
| Rotas do filtro e das metas | 8 + 4 de integração |
| Desempenho | 1 de integração (4 rotas) |
| ArchUnit | 4 regras com amostras que as violam |
| Telas do admin | 8 + 5 Jest |
| Ponta a ponta | 1 spec |

## Dublês e dados de teste

- Relógio fixo (`Clock` injetável) em `BetaGoalsCalculator` e na integração; nada de `now()` direto.
- Testes de integração semeiam as contas, os bots, os fatos de criação, as ordens PAPER e as versões pelo SQL das migrações, cada teste com o seu próprio tenant e sem depender da ordem de execução.
- Carteiras de teste geradas no código de teste; nunca carteira, mint ou dado pessoal real.
- A auditoria que falha é simulada com um `AuditEventPublisher` de teste que lança, só nos casos de falha.
- Nenhuma chamada de rede real: a amostra da CoinGecko é um arquivo gravado; o comando de gravação não roda na CI.
