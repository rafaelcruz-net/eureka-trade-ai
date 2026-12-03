# Instruções de teste — U2 `u2-bot-deletion`

Estratégia `Standard` (5 a 8 testes por componente, mais integração nas fronteiras principais) e piso de 80% de linhas no backend (JaCoCo, unitários e integração mesclados) e no `apps/web` (Jest). As regras de exclusão, a privacidade e o P&L do bot excluído têm os testes escritos antes do código.

## Ferramentas e configuração

- **Backend:** JUnit 5, AssertJ, Testcontainers (PostgreSQL com as migrações da aplicação, pela `AbstractPostgresIT` e pela `AbstractPaperRealIT`) e ArchUnit. Unitários no Surefire, integração no Failsafe, configuração existente em `apps/api/pom.xml`. Nada novo para instalar.
- **App web:** Jest 30 com Testing Library (`apps/web/jest.config.*`, existente).
- **Ponta a ponta:** Playwright, em `apps/web/e2e/`.
- **Carga:** `node:test`, em `scripts/load/`.

## Comandos desta Unit

Todos rodam só os testes da U2. Executar a partir da raiz do repositório.

Unitários do backend (pelo `apps/api`):

```bash
cd apps/api && ./mvnw -q -Dsurefire.failIfNoSpecifiedTests=false -Dtest='BotDeletionPolicyTest,DeletionAuditExecutorTest,MismatchAuditWriterLaneTest,BotDeletionMetricsTest,CycleSkipsDeletedBotTest,RuntimeSettingsGuard*Test,*ArchitectureTest' test
```

Integração do backend:

```bash
cd apps/api && ./mvnw -q -DskipTests=false -Dtest=none -Dsurefire.failIfNoSpecifiedTests=false -Dit.test='BotDeletion*IT,Migration0032IT,AuditLanesIT,AnonymizationMigrationIT,Migration0026IT' verify
```

Formatação antes dos testes: `cd apps/api && ./mvnw -q spotless:apply`.

App web (o `pnpm` não está no PATH desta máquina):

```bash
corepack pnpm@10.18.3 --dir apps/web exec jest src/features/bots/DeleteBotDialog.test.tsx src/features/bots/UndoToast.test.tsx src/features/bots/BotList.test.tsx src/features/bots/BotNotFound.test.tsx src/features/pnl/PnlDeletedRow.test.tsx
```

Cenários de carga:

```bash
node --test scripts/load/load-test-pnl-by-mode.test.mjs scripts/load/load-test-u5-slices.test.mjs
```

Ponta a ponta: o spec `apps/web/e2e/zz-bot-deletion/` roda pelo `bash scripts/verify.sh`, depois que o responsável o acrescenta à lista.

O `mvnw verify` completo, com o JaCoCo, costuma morrer por falta de memória nesta máquina. Nesse caso, a cobertura e a suíte inteira são conferidas no run `ci` do commit da Unit.

## Cobertura esperada

- 80% de linhas no backend e no `apps/web`, conferido pela própria ferramenta. Nunca reduzir o piso nem acrescentar exclusão para passar.
- Toda classe nova da U2 tem teste. `BotDeletionPolicy` e `BotDeletionService` cobrem todos os ramos das regras BR1 a BR3.

## Simulações e dublês

- **Relógio:** `MutableClock` (relógio injetável) para a janela do desfazer. Nunca usar `Thread.sleep` para esperar o prazo.
- **Auditoria:** nos testes de unidade do executor, um `RateLimitedAuditPublisher` falso que conta chamadas, atrasa e lança erro. Nos ITs, o escritor real com o pool `pnl-mismatch-audit`.
- **Posições PAPER:** nos ITs, criadas pelas interfaces públicas do `ledger`, com uma compra PAPER e um bot parado pela anonimização. Nunca `INSERT` direto nas tabelas do ledger.
- **Disputa:** `CyclicBarrier` com duas threads e duas conexões. Não depender da ordem dos testes.

## Dados de teste

- Pessoas e bots criados pelos ajudantes existentes (`TestAccounts`, `realBotRow`, `RealPnlSeed`), com mints de `SyntheticIds`. Nunca carteira, mint ou dado pessoal real.
- Semente do `BotDeletionPlanIT`: 10.000 bots em 100 pessoas, 3.000 marcados, gerados no próprio teste numa base criada para ele.
- Cada IT cria os próprios dados e não depende de estado deixado por outro teste. Um teste que mede tempo espera o pool de blocos do P&L ficar livre antes de medir, pela regressão do `MismatchAuditAfterTheBlockIT`.
