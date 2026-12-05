# Instruções de teste — U4 `u4-real-close-delete`

A estratégia é `Standard`: 5 a 8 testes por componente, mais integração nas fronteiras principais. O piso é de 80% de linhas no backend (JaCoCo, unitários e integração mesclados) e no `apps/web` (Jest). Antes do código vêm os testes de três frentes:
- estados e idempotência das ordens `CLOSE_REQUEST`;
- travas e cancelamentos;
- regras de exclusão REAL.

## Ferramentas e configuração

- **Backend:** JUnit 5, AssertJ, Testcontainers e ArchUnit.
  - Os ITs usam PostgreSQL com as migrações da aplicação, pela `AbstractPostgresIT`.
  - Os testes de unidade rodam no Surefire e os de integração no Failsafe, com a configuração atual de `apps/api/pom.xml`.
- **App web:** Jest 30 com Testing Library (`apps/web/jest.config.*`).
- **Ponta a ponta:** Playwright, em `apps/web/e2e/`, no validador Solana local, com o KMS e a Jupiter simulados que o `verify.sh` sobe.
- **Infraestrutura:** `terraform test` em `infra/terraform`, se o Terraform estiver instalado.
- **Carga:** `node:test`, em `scripts/load/`.

## Comandos desta Unit

Todos rodam só os testes da U4, a partir da raiz do repositório. O primeiro ciclo de testes antes do código usa o unitário da barreira (Step 1 do plano).

Unitários do backend:

```bash
cd apps/api && ./mvnw -q -Dsurefire.failIfNoSpecifiedTests=false -Dtest='RealRiskPolicyTest,RealExecutionWalletServiceRecheckTest,OrderIntentTest,CloseRequestStatusTest,CloseRequestMetricsTest,RealCloseLogTest,RuntimeSettingsGuardWorkerCountTest,GuestOpenApiContractTest,*ArchitectureTest' test
```

Integração do backend:

```bash
cd apps/api && ./mvnw -q -DskipTests=false -Dtest=none -Dsurefire.failIfNoSpecifiedTests=false -Dit.test='Migration0034IT,CloseRequestJob*IT,PositionCloseRequestIT,RealBotDeletion*IT,ClosePendingBlocksCommandsIT,RealClose*IT,ProcessRoleContextIT,AnonymizationMigrationIT,Migration0026IT,Migration0032IT,Migration0033IT' verify
```

Formatação, antes dos testes: `cd apps/api && ./mvnw -q spotless:apply`.

App web (o `pnpm` não está no PATH desta máquina):

```bash
corepack pnpm@10.18.3 --dir apps/web exec jest src/features/bots/EditSelectionDialog.test.tsx
```

Os arquivos do diálogo de exclusão e da M6 REAL entram nesse comando quando os Steps 19 e 20 confirmarem os nomes.

Infraestrutura:

```bash
terraform -chdir=infra/terraform test
```

Cenário de carga:

```bash
node --test scripts/load/load-test-real.test.mjs
```

**Ponta a ponta:** o spec `apps/web/e2e/zz-real-close-delete/` roda pelo `bash scripts/verify.sh`, depois que o responsável o acrescenta à lista.

**Suíte completa:** o `mvnw verify` completo, com o JaCoCo, costuma morrer por falta de memória nesta máquina. Nesse caso, a cobertura e a suíte inteira são conferidas no run `ci` do commit da Unit.

## Cobertura esperada

- 80% de linhas no backend e no `apps/web`, conferido pela própria ferramenta. Nunca reduzir o piso nem acrescentar exclusão para passar.
- Toda classe nova da U4 tem teste.
- O cálculo da situação (BR1.9) cobre todos os ramos.
- O job cobre cada motivo de espera e cada fim.

## Simulações e dublês

- **Relógio:** relógio injetável no job, para a espera de 10 minutos e a concessão de 30 s. Nunca usar `now()` direto.
- **Posições:**
  - nos testes do job, um `CloseQuantitySource` falso que devolve quantidades, falha, e falha também se for chamado com transação ativa;
  - nos ITs das rotas, as posições vêm de compras reais no banco, pelos ajudantes de ordem REAL existentes.
- **REAL:**
  - o TxSigner simulado e a Jupiter gravada, que devolve rota, `NO_ROUTE` e erro transitório;
  - nenhum teste usa devnet, mainnet, KMS real ou chave real.
- **Auditoria:** nos ITs, o escritor real com o pool `pnl-mismatch-audit`.
- **Disputa:** `CyclicBarrier` com duas threads e duas conexões. Os testes não dependem da ordem entre eles.

## Dados de teste

- **Pessoas, carteiras e bots:** criados pelos ajudantes existentes (`TestAccounts`, `realBotRow`). Os mints vêm de `SyntheticIds`. Nunca carteira, mint ou dado pessoal real.
- **`RealCloseRequestPlanIT`:** 10.000 pedidos gerados no próprio teste.
- **Isolamento:** cada IT cria os próprios dados.
- **Testes que medem tempo:** esperam o pool de blocos do P&L ficar livre antes de medir.
