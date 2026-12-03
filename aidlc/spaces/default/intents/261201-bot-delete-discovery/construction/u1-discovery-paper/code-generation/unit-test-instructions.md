# Instruções de testes de unidade — U1 `u1-discovery-paper`

Conversa: português (Brasil). Data: 2026-12-02. Estratégia `Standard` (5 a 8 testes por componente, mais integração nos limites principais), escopo `feature` (piso de 80% de linhas).

## Ferramentas

| Parte | Ferramenta |
|---|---|
| `apps/api` | JUnit 5, AssertJ, Mockito, Testcontainers (PostgreSQL 17 com as migrações da aplicação), ArchUnit, JaCoCo; Surefire para `*Test`, Failsafe para `*IT` |
| `apps/web` | Jest 30 com Testing Library (`jest.config.ts`), `fetch` simulado, `api` falso |
| Regras de alerta | `promtool check rules` e `promtool test rules` |
| Carga | `node:test` |
| Ponta a ponta | Playwright, pelo `bash scripts/verify.sh` |

Nada de configuração muda: os executores e os limites de cobertura atuais servem.

## Comando que já roda antes do primeiro teste novo (Step 2)

```bash
./apps/api/mvnw -q -f apps/api/pom.xml test -Dtest='BotConfigValidatorTest' -Dsurefire.failIfNoSpecifiedTests=false
pnpm --dir apps/web exec jest src/features/bots/BotCreate.test.tsx
```

## Comandos desta Unit

Testes escritos antes do código (Steps 5, 7 e 9), primeiro falhando e depois verdes:

```bash
./apps/api/mvnw -q -f apps/api/pom.xml test -Dtest='DiscoverySelectionTest,SelectionValidatorTest' -Dsurefire.failIfNoSpecifiedTests=false
./apps/api/mvnw -q -f apps/api/pom.xml verify -Dit.test='DiscoveryErasureIT' -Dtest=none -Dsurefire.failIfNoSpecifiedTests=false
```

Unidade do backend:

```bash
./apps/api/mvnw -q -f apps/api/pom.xml test -Dtest='DiscoverySelectionTest,SelectionValidatorTest,DefaultFilterControllerTest,DiscoverySelectionReaderTest,SelectionLogTest,DiscoveryMetricsTest,ActiveSinceTest,BotsArchitectureTest,PnlViewsArchitectureTest' -Dsurefire.failIfNoSpecifiedTests=false
```

Integração do backend:

```bash
./apps/api/mvnw -q -f apps/api/pom.xml verify -Dit.test='DiscoveryMigrationIT,DiscoveryErasureIT,MarketTokenResolvedRefresherIT,MarketSelectionQueryIT,DefaultFilterQueryIT,DiscoveryCycleIT,DiscoveryRealRulesIT,DiscoveryTenantIT,SelectionControllerIT,SelectionBodyLimitIT,LastCycleControllerIT,DiscoveryStarvationIT,CycleSelectionPurgeIT' -Dtest=none -Dsurefire.failIfNoSpecifiedTests=false
```

Medidas sem portão (falham só por resultado errado):

```bash
./apps/api/mvnw -q -f apps/api/pom.xml verify -Dit.test='DiscoveryListingMeasurementIT,DiscoveryStarvationMeasurementIT' -Dtest=none -Dsurefire.failIfNoSpecifiedTests=false
```

Contrato:

```bash
./apps/api/mvnw -q -f apps/api/pom.xml test -Dtest='GuestOpenApiContractTest' -Dopenapi.write=true -Dsurefire.failIfNoSpecifiedTests=false
./apps/api/mvnw -q -f apps/api/pom.xml test -Dtest='GuestOpenApiContractTest' -Dsurefire.failIfNoSpecifiedTests=false
pnpm --dir apps/web check:api
```

App web:

```bash
pnpm --dir apps/web exec jest src/features/bots/SelectionStep.test.tsx src/features/bots/BotFilterPanel.test.tsx src/features/bots/LastCycleTokens.test.tsx src/features/bots/EditSelectionDialog.test.tsx src/features/bots/BotCreate.test.tsx src/features/bots/BotDetail.test.tsx
```

Regras de alerta:

```bash
promtool check rules infra/observability/discovery-alerts.yml
promtool test rules infra/observability/tests/discovery-alerts.test.yml
```

Carga:

```bash
node --test scripts/load/load-test-u5-discovery.test.mjs
```

## Cobertura esperada

- O piso é de 80% de linhas no backend (JaCoCo, unidade e integração somadas) e no `apps/web` (Jest, `coverageThreshold.global.lines = 80`). Os dois limites ficam como estão e nunca são baixados.
- As classes novas de domínio da seleção e do validador devem passar de 90%, porque têm os testes escritos antes do código.
- A conferência final da cobertura é o `mvnw verify` completo e o `pnpm --dir apps/web test --coverage`, no Step 26 e no Build and Test.

## Dublês e dados de teste

- **Relógio:** sempre o `Clock` injetado (`Clock.fixed` ou o relógio de teste atual), nunca `now()` no domínio.
- **Mercado:** fixtures gravadas em `apps/api/src/test/resources/discovery/`, com mints sintéticos (`Disc1111...`) e nenhum mint, carteira ou dado pessoal real. O adaptador de mercado simulado é o atual.
- **Unidade:** dublês de `DefaultFilterQuery`, `MarketListingQuery` e `CycleSelectionHistory` com contador de chamadas (PD-5); o motor de decisão falso devolve `BUY` para um mint `EXIT_ONLY` no teste de NFR5.8.
- **Integração:**
  - PostgreSQL real em contêiner, com as migrações da aplicação e sem estado compartilhado entre testes; cada teste cria a própria conta e os próprios bots.
  - Duas contas nos testes de isolamento.
  - `pg_sleep` forçado para o tempo esgotado da seleção.
  - Barreira de teste para a troca de seleção durante o ciclo.
- **REAL:** configuração padrão (REAL desligado), com contadores no cliente do TxSigner e no KMS simulado, que devem ficar em 0.
- **Front:** o `api` falso do `apps/web`, com respostas `kind: DISCOVERY` e campos `unknown`.

## Testes obrigatórios por risco que esta Unit toca

- a descoberta nunca escolhe token com campo `unknown` e nunca passa de 10 por ciclo (`DiscoverySelectionTest`, `MarketSelectionQueryIT`, `DiscoveryCycleIT`);
- isolamento entre contas (`SelectionControllerIT`, `DiscoveryTenantIT`);
- separação entre REAL e PAPER e REAL desligado por padrão (`SelectionValidatorTest`, `DiscoveryRealRulesIT`);
- deduplicação por chave de idempotência (`SelectionControllerIT`);
- dado de mercado ausente vira `unknown`, nunca zero (`LastCycleTokens.test.tsx`, `MarketSelectionQueryIT`);
- a anonimização apaga os dados do tenant (`DiscoveryErasureIT`).
