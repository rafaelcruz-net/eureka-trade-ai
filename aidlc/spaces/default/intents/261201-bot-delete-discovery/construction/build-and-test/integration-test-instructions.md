# Instruções de testes de integração — intent `261201-bot-delete-discovery`

Data: 2026-12-05. Commit de referência: `9283e48`. Test Strategy `Standard` (unidade mais integração nas fronteiras principais); escopo `feature`.

Fontes: `code-generation-plan.md` (Testing Contract e passos), `unit-test-instructions.md` e `code-summary.md` de `u1-discovery-paper`, `u2-bot-deletion`, `u3-real-discovery`, `u4-real-close-delete` e `u5-admin-filter`; `team.md` (Testing Posture, Determinismo); `project.md` (Testing Posture, prefixo `zz-`).

## 1. Ferramentas e configuração

- **Backend (`apps/api`):** JUnit 5, AssertJ, Spring Boot Test, Testcontainers (PostgreSQL 17 com as migrações da aplicação, pelas bases `AbstractPostgresIT`, `AbstractPaperRealIT`, `AbstractSelectionRoutesIT`, `AbstractRealCloseIT` e `AbstractU5AdminIT`) e ArchUnit. ITs (`*IT`) no Failsafe; configuração existente em `apps/api/pom.xml`. Nada novo para instalar.
- **Ponta a ponta:** Playwright em `apps/web/e2e/`, pelo `bash scripts/verify.sh` (Compose de teste, validador Solana local, KMS simulado, Jupiter gravada).
- **Contrato:** `*OpenApiContractTest` (Surefire) e `check:api` dos dois apps web.
- Docker Desktop no ar antes de qualquer IT.

## 2. Fronteiras entre Units e módulos

| Fronteira | Units | O que é verificado | ITs principais |
|---|---|---|---|
| `discovery` (filtro padrão vigente) ↔ ciclo do `bots` ↔ `decision` (seleção) ↔ `marketdata` (candidatos) | U1, U3, U5 | leitura prévia `readOnly` fora da transação do ciclo; no máximo 10 tokens; nenhum `unknown`, velho ou sem avaliação; `EXIT_ONLY`; registro do ciclo na mesma transação da decisão; falha da leitura vira `FILTER_UNAVAILABLE` ou `LISTING_UNAVAILABLE` sem compra | `DiscoveryCycleIT`, `MarketSelectionQueryIT`, `DefaultFilterQueryIT`, `DiscoveryRealRulesIT`, `DiscoveryTenantIT` |
| `riskcontrol` (lista de bloqueio) → seleção do REAL em descoberta → barreira do REAL | U3 | uma leitura da lista por ciclo, só no REAL + DISCOVERY; exclusão e contagem numa só consulta; `BLOCKLIST_UNAVAILABLE` sem compra; barreira ainda recusa token bloqueado; PAPER nunca lê a lista | `CandidatesExcludedMintsIT`, `RealDiscoverySelectionFailuresIT`, `RealDiscoveryBlockedExitIT`, `RealDiscoveryBuyThroughBarrierIT`, `PaperDiscoveryIgnoresBlockListIT` |
| Aceite do REAL em descoberta ↔ comandos do `bots` (rascunho, seleção, ativação) ↔ `audit` | U3 | aceite gravado na mesma transação; 422 sem aceite; recusa auditada uma vez por hora | `RealDiscoveryAcceptanceIT`, `RealDiscoveryAcceptanceRaceIT`, `Migration0033IT` |
| Exclusão do `bots` ↔ `pnl` e ledger PAPER/REAL | U2, U4 | exclusão nunca altera ledger; bot excluído continua nas linhas de P&L do próprio modo; totais não mudam; 404 de outra conta igual ao do id inexistente | `BotDeletionLedgerIntegrityIT`, `BotDeletionPnlIT`, `RealBotDeletionLedgerIT`, `BotDeletionControllerIT`, `BotDeletionNotFoundTimingIT` |
| Exclusão ↔ ciclo do worker e comandos | U2, U4 | um único vencedor sob a trava do bot; bot marcado não roda ciclo nem gera ordem; 409 `BOT_CONFLICT` nos comandos | `BotDeletionRaceIT`, `BotDeletionLockIT`, `BotDeletionCommandsIT`, `RealBotDeletionRaceIT`, `ClosePendingBlocksCommandsIT` |
| Pedidos de encerramento do `realexecution` ↔ `bots` (dono, posições) ↔ `riskcontrol`/`botwallet` | U4 | venda `CLOSE_REQUEST` por token com chave `requestId:mint`; quantidade nunca acima da posição do bot; kill switch e revogação poupam a venda, liquidação e rebaixamento a cancelam; política do TxSigner inalterada; REAL desligado por padrão | `CloseRequestJobIT`, `CloseRequestJobConcurrencyIT`, `CloseRequestJobTenantIT`, `CloseRequestCancellationIT`, `PositionCloseRequestIT`, `PositionClosePreviewIT`, `CloseRequestRealOffByDefaultIT` |
| `administration` ↔ `discovery`, `bots`, `identity`, `ledger`, `riskassessment` | U5 | versão nova só por INSERT, auditada na mesma transação; recontagem ao afrouxar; só ADMIN; metas com três leituras fixas, sem endereço de carteira e sem contas anonimizadas; PAPER e REAL nunca somados | `DefaultFilterCreationIT`, `AdminDiscoveryControllerIT`, `AdminBetaGoalsControllerIT`, `DiscoveryUsageIT`, `FirstLoginIT`, `PaperFirstOrderIT`, `RiskBandLimitsIT`, `AdminGuestRoutesIT` |
| Exclusão de conta (`privacy`) ↔ registros novos | U1, U2 | anonimização apaga o registro de ciclo e o fato de criação do tenant e enxerga os bots marcados | `DiscoveryErasureIT`, `BotDeletionPrivacyIT` |

## 3. Comandos por Unit

Todos a partir da raiz do repositório. Formatação antes: `cd apps/api && ./mvnw -q spotless:apply`. Os comandos vêm dos `unit-test-instructions.md` de cada Unit.

**U1 `u1-discovery-paper`:**

```bash
./apps/api/mvnw -q -f apps/api/pom.xml verify -Dit.test='DiscoveryMigrationIT,DiscoveryErasureIT,MarketTokenResolvedRefresherIT,MarketSelectionQueryIT,DefaultFilterQueryIT,DiscoveryCycleIT,DiscoveryRealRulesIT,DiscoveryTenantIT,SelectionControllerIT,SelectionBodyLimitIT,LastCycleControllerIT,DiscoveryStarvationIT,CycleSelectionPurgeIT' -Dtest=none -Dsurefire.failIfNoSpecifiedTests=false
./apps/api/mvnw -q -f apps/api/pom.xml verify -Dit.test='DiscoveryListingMeasurementIT,DiscoveryStarvationMeasurementIT' -Dtest=none -Dsurefire.failIfNoSpecifiedTests=false
```

**U2 `u2-bot-deletion`:**

```bash
cd apps/api && ./mvnw -q -DskipTests=false -Dtest=none -Dsurefire.failIfNoSpecifiedTests=false -Dit.test='BotDeletion*IT,Migration0032IT,AuditLanesIT,AnonymizationMigrationIT,Migration0026IT' verify
```

**U3 `u3-real-discovery`:**

```bash
cd apps/api && ./mvnw -q -DskipTests=false -Dtest=none -Dsurefire.failIfNoSpecifiedTests=false -Dit.test='RealDiscovery*IT,CandidatesExcludedMintsIT,CycleSelectionRecordCompatibilityIT,PaperDiscoveryIgnoresBlockListIT,Migration0033IT,AuditLanesIT,AnonymizationMigrationIT,Migration0026IT' verify
```

**U4 `u4-real-close-delete`:**

```bash
cd apps/api && ./mvnw -q -DskipTests=false -Dtest=none -Dsurefire.failIfNoSpecifiedTests=false -Dit.test='Migration0034IT,CloseRequestJob*IT,PositionCloseRequestIT,RealBotDeletion*IT,ClosePendingBlocksCommandsIT,RealClose*IT,ProcessRoleContextIT,AnonymizationMigrationIT,Migration0026IT,Migration0032IT,Migration0033IT' verify
```

O `PositionClosePreviewIT`, o `Migration0023AdditiveIT` e o `CloseRequestCancellationIT` também são da U4 e rodam no `mvnw verify` completo.

**U5 `u5-admin-filter`:**

```bash
cd apps/api && ./mvnw -q -DskipTests=false -Dtest=none -Dsurefire.failIfNoSpecifiedTests=false -Dit.test='RiskBandLimitsIT,DiscoveryUsageIT,FirstLoginIT,PaperFirstOrderIT,DefaultFilterCreationIT,AdminDiscoveryControllerIT,AdminBetaGoalsControllerIT,AdminDiscoveryPerformanceIT' verify
```

**Contrato (todas as Units):**

```bash
cd apps/api && ./mvnw -q -Dtest='*OpenApiContractTest' -Dsurefire.failIfNoSpecifiedTests=false test
corepack pnpm@10.18.3 --dir apps/web run check:api
corepack pnpm@10.18.3 --dir apps/admin run check:api
```

**Suíte inteira:** `sh apps/api/mvnw -B -ntp -f apps/api/pom.xml verify` (todos os ITs e o JaCoCo). Nesta máquina ela morre por falta de memória; a prova é o run `ci` do commit.

## 4. Ponta a ponta

| Spec | Unit | O que cobre | Situação no `9283e48` |
|---|---|---|---|
| `e2e/zz-discovery-paper` | U1 | assistente com "Descoberta automática" → bot PAPER → ciclo → tokens do último ciclo; 360 px | na lista do `verify.sh`; 3 testes verdes no `smoke` e no `e2e` |
| `e2e/zz-bot-deletion` | U2 | exclusão PAPER, desfazer, rascunho apagado de verdade, "Bot não encontrado", 360 px | na lista; 5 testes verdes |
| `e2e/zz-real-discovery` | U3 | aceite da descoberta REAL, bloqueio pela rota do administrador, último ciclo sem o bloqueado, 360 px | na lista; 5 testes verdes |
| `e2e/zz-real-close-delete` | U4 | recusa da exclusão REAL com posição, encerramento pela M6 até "Vendida", exclusão e linha "Excluído" no P&L REAL | na lista; 4 testes verdes |
| `e2e/zz-admin-default-filter` | U5 | tela M9 do admin: versão nova, histórico, 360 px; termina recriando os valores da versão 1 | **fora da lista do `verify.sh`**; não executado |

Como rodar:

```bash
bash scripts/verify.sh                      # todos os specs da lista, na ordem alfabética das pastas
bash scripts/verify-checkpoint.sh           # o mesmo, com o caminho da CI quando a máquina não aguenta
# só o spec da U5, com o ambiente do verify.sh no ar (SMOKE_ADMIN_WALLET_FILE, ADMIN_BASE_URL, DATABASE_URL)
corepack pnpm@10.18.3 --dir apps/web exec playwright test e2e/zz-admin-default-filter
```

Texto pronto para o responsável (linha 162 do `scripts/verify.sh`): acrescentar `e2e/zz-admin-default-filter` depois de `e2e/zz-real-close-delete`. Como o spec muda o filtro padrão compartilhado, ele roda por último (`project.md`, Testing Posture).

## 5. Dados de teste e isolamento

- Cada IT cria a própria conta, os próprios bots e as próprias ordens pelos ajudantes existentes (`TestAccounts`, `realBotRow`, `RealPnlSeed`, `U5AdminRows`), com mints de `SyntheticIds` e carteiras geradas no código de teste. Nunca carteira, mint ou dado pessoal real.
- Posições PAPER e REAL nascem pelas interfaces públicas do `ledger` e pelos ajudantes de ordem REAL; nunca `INSERT` direto nas tabelas do ledger. A lista de bloqueio é semeada por `blockToken`.
- Relógio injetável (`MutableClock`, `Clock.fixed`) para a janela do desfazer, o aceite, a espera de 10 minutos e as metas; nunca `Thread.sleep` para esperar prazo.
- Disputas com `CyclicBarrier`, duas threads e duas conexões; os testes não dependem da ordem de execução.
- `default_filter_version` é uma tabela única do banco dos testes: os ITs da U5 removem as versões maiores que 1 antes e depois de cada caso. O `AdminBetaGoalsControllerIT` cria os convidados antes do convidado mais antigo do banco (correção do `9283e48`, ver `test-results.md`).
- Os specs `zz-*` mudam a conta do smoke e rodam por último; o `zz-real-close-delete` usa o bot REAL parado que o `zz-paper-real-unico` deixa com o mint gravado.

## 6. Cobertura esperada

Piso de 80% de linhas por parte (`team.md`): `apps/api` (JaCoCo, unidade e integração mesclados), `apps/txsigner` (JaCoCo), `apps/web` e `apps/admin` (Jest, `coverageThreshold.global.lines = 80`). O piso nunca é baixado e nenhuma exclusão é acrescentada para passar.
