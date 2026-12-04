# Instruções de teste — U3 `u3-real-discovery`

A estratégia é `Standard`: 5 a 8 testes por componente, mais integração nas fronteiras principais. O piso é de 80% de linhas no backend (JaCoCo, unitários e integração mesclados) e no `apps/web` (Jest). As regras do aceite e a seleção com a lista de bloqueio têm os testes escritos antes do código.

## Ferramentas e configuração

- **Backend:** JUnit 5, AssertJ, Testcontainers (PostgreSQL com as migrações da aplicação, pela `AbstractPostgresIT`) e ArchUnit. Os unitários rodam no Surefire e os de integração no Failsafe, com a configuração existente em `apps/api/pom.xml`. Nada novo para instalar.
- **App web:** Jest 30 com Testing Library (`apps/web/jest.config.*`, existente).
- **Ponta a ponta:** Playwright, em `apps/web/e2e/`, no validador Solana local e com o KMS simulado que o `verify.sh` sobe.
- **Carga:** `node:test`, em `scripts/load/`.

## Comandos desta Unit

Todos rodam só os testes da U3, a partir da raiz do repositório. O comando do primeiro ciclo de testes antes do código é o unitário da política (Step 1 do plano).

Unitários do backend:

```bash
cd apps/api && ./mvnw -q -Dsurefire.failIfNoSpecifiedTests=false -Dtest='RealDiscoveryAcceptancePolicyTest,RealDiscoverySelectionReaderTest,BotRefusalAuditExecutorTest,RealDiscoveryAcceptanceMetricsTest,BotDeletionMetricsTest,GuestOpenApiContractTest,*ArchitectureTest' test
```

Integração do backend:

```bash
cd apps/api && ./mvnw -q -DskipTests=false -Dtest=none -Dsurefire.failIfNoSpecifiedTests=false -Dit.test='RealDiscovery*IT,CandidatesExcludedMintsIT,CycleSelectionRecordCompatibilityIT,PaperDiscoveryIgnoresBlockListIT,Migration0033IT,AuditLanesIT,AnonymizationMigrationIT,Migration0026IT' verify
```

Formatação, antes dos testes: `cd apps/api && ./mvnw -q spotless:apply`.

App web (o `pnpm` não está no PATH desta máquina):

```bash
corepack pnpm@10.18.3 --dir apps/web exec jest src/features/bots/BotWizard.test.tsx src/features/bots/BotDetail.test.tsx
```

O arquivo de teste do editor da seleção (M10) entra nesse comando quando o Step 18 confirmar o nome.

Cenário de carga:

```bash
node --test scripts/load/load-test-real.test.mjs scripts/load/load-test-u5-discovery.test.mjs
```

**Ponta a ponta:** o spec `apps/web/e2e/zz-real-discovery/` roda pelo `bash scripts/verify.sh`, depois que o responsável o acrescenta à lista.

**Suíte completa:** o `mvnw verify` completo, com o JaCoCo, costuma morrer por falta de memória nesta máquina. Nesse caso, a cobertura e a suíte inteira são conferidas no run `ci` do commit da Unit.

## Cobertura esperada

- 80% de linhas no backend e no `apps/web`, conferido pela própria ferramenta. Nunca reduzir o piso nem acrescentar exclusão para passar.
- Toda classe nova da U3 tem teste.
- `RealDiscoveryAcceptancePolicy` cobre todos os ramos da BR1.
- A leitura em passos cobre cada estado de falha (BR2.4).

## Simulações e dublês

- **Relógio:** relógio injetável (`MutableClock`) para o `acceptedAt`. Nunca usar `now()` direto.
- **Lista de bloqueio:**
  - nos testes de unidade da leitura, um `RealRiskGate` falso que devolve mints, lança erro ou demora;
  - nos ITs, a lista é semeada pela interface pública do `riskcontrol` (`blockToken`) e nunca por `INSERT` direto.
- **Mercado:** fixtures gravadas do scanner, com campos `unknown` em parte dos tokens, e mints de `SyntheticIds`. Nenhuma rede real.
- **REAL:** validador local e KMS simulado. Nenhum teste usa devnet, mainnet, KMS real ou chave real.
- **Auditoria:**
  - nos testes de unidade do executor, um `RateLimitedAuditPublisher` falso que conta, atrasa e lança erro;
  - nos ITs, o escritor real com o pool `pnl-mismatch-audit`.
- **Disputa:** `CyclicBarrier` com duas threads e duas conexões. Os testes não dependem da ordem entre eles.

## Dados de teste

- **Pessoas e bots:** criados pelos ajudantes existentes (`TestAccounts`, `realBotRow`). Nunca carteira, mint ou dado pessoal real.
- **Sementes do `RealDiscoveryCandidatesPlanIT` e do `RealDiscoveryAcceptancePlanIT`:** 1.000 e 1.001 mints bloqueados e 10.000 aceites, gerados no próprio teste.
- **Isolamento:** cada IT cria os próprios dados e não depende de estado deixado por outro teste.
- **Testes que medem tempo:** esperam o pool de blocos do P&L ficar livre antes de medir, pela regressão do `MismatchAuditAfterTheBlockIT`.
