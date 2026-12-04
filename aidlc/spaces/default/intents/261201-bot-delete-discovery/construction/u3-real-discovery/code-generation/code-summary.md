# Resumo do código — U3 `u3-real-discovery`

Data: 2026-12-04. Plano aprovado, Steps 1 a 22 feitos pelo desenvolvedor. Não houve commit nem push. O Testing Contract é `custom` (sha256:a5a77179…): testes antes do código na seleção com a lista de bloqueio, nas regras do aceite, na idempotência e no "REAL desligado por padrão"; nas demais camadas, implementação e depois testes.

## O que foi construído

- **Regra do aceite (domínio puro):**
  - `RealDiscoveryAcceptancePolicy` decide, pelo mercado, pelo tipo da seleção, pela etapa e pelo campo, entre `NOT_REQUIRED`, `MISSING` e `ACCEPTED` (`AcceptanceDecision`), para a etapa 3 do rascunho, para cada gravação da edição da seleção e para a ativação (`start`/`resume`).
  - `normalizedField()` dá o valor do campo que entra no conteúdo comparado pela `Idempotency-Key` (BR1.10).
- **Banco:**
  - Migração `0033-real-discovery-acceptance.sql` (4 changesets, todos com rollback): tabela `bot_real_discovery_acceptance` com FK em cascata para `bot`, `CHECK` de `origin` e índices `(bot_id)` e `(tenant_id)`; gatilhos `BEFORE UPDATE` e `BEFORE TRUNCATE` (reuso de `real_risk_reject_change()` da 0018); matriz de privilégios da 0018/0032 com só `SELECT, INSERT` para a aplicação; colunas `blocked_removed` (padrão 0, `>= 0`) e `unavailable_detail` (`'BLOCKLIST'` ou nulo) em `cycle_selection_record`, sem mudar `cycle_selection_outcome_ck`.
  - As contagens de changesets de `AnonymizationMigrationIT`, `Migration0026IT` e `Migration0032IT` foram atualizadas (+4).
- **Serviço e rotas (US4.1):**
  - `ErrorCode.REAL_DISCOVERY_ACCEPTANCE_REQUIRED` (422) e `RealDiscoveryAcceptanceRequired` (rota `DRAFT_VALIDATE`, `SELECTION` ou `START`), tratado em `BotWebErrors`.
  - `realDiscoveryAccepted` em `DraftInput`, `RawSelection`, `DraftStepRequest` e `TokenSelection` (só no pedido; a resposta não o traz por causa do `non_null`).
  - A recusa da U1 saiu do `SelectionValidator` e da validação do `BotCommandService` (BR1.7).
  - `BotCommandService`: o conteúdo comparado pela chave passou a ser calculado depois da trava (com o campo normalizado pela política do bot travado); a etapa 3, a edição (também com a seleção igual, que grava só o aceite sem subir a versão) e `start`/`resume` chamam a política sob a trava, depois das violações atuais; o aceite grava a linha (`JdbcRealDiscoveryAcceptanceRepository`, com `TenantScope` em todo método) e o evento `REAL_DISCOVERY_ACCEPTED` na transação do comando; a métrica e o log saem só depois do commit.
  - A recusa vai ao executor de recusas depois do rollback, conta na métrica e escreve uma linha de log; a resposta é sempre 422.
- **Executor de recusas:** `DeletionAuditExecutor` renomeado para `BotRefusalAuditExecutor` (thread `bot-refusal-audit-1`), com `acceptanceMissing` (impressão digital `SHA-256("REAL_DISCOVERY_ACCEPTANCE_MISSING|<route>|<botId>")`) e a etiqueta `operation` em `bot_deletion_audit_failures` (`DELETE`, `UNDO`, `REAL_DISCOVERY_ACCEPTANCE`, todas pré-registradas). Log `event=BOT_REFUSAL_AUDIT_FAILED`.
- **Seleção do REAL em descoberta (US4.2):**
  - `RealRiskGate.blockedSolanaMints()` (`MANDATORY`, `readOnly`, só os mints de `solana`), implementado no `TransactionalRealRiskGate` e no `JdbcRealRiskStore`.
  - `DiscoverySelectionReader`: passo novo entre o filtro e os candidatos, só para REAL + DISCOVERY, na própria transação `REQUIRES_NEW` com `applyTimeout()`; a falha vira `BLOCKLIST_UNAVAILABLE`.
  - `MarketListingQuery.SelectionRequest.excludedMints` (vazio por padrão) e `selectCounted` com `CandidateSelection(tokens, excludedCount)`; `JdbcMarketListingQuery` usa a consulta da U1 sem exclusão e, com exclusão, uma instrução com `mint <> all(:excluded)` antes da ordenação e do `limit` e a contagem por `count(*) filter (where mint = any(:excluded))` sobre as linhas que passam.
  - `CycleMarketReader.candidates(rules, now, excluded)`; `SelectionSnapshot.Read.blockedRemoved`; `SelectionStatus.BLOCKLIST_UNAVAILABLE` (o `decision` já trata qualquer estado diferente de `READ` como só saídas); `CycleSelectionHistory.NewRecord.blockedRemoved`; o `CycleRunner` leva a contagem da leitura ao registro.
  - `CycleSelectionRecordRepository` grava `BLOCKLIST_UNAVAILABLE` como `LISTING_UNAVAILABLE` + `BLOCKLIST` e lê a dupla de volta; a rota do último ciclo responde `LISTING_UNAVAILABLE` (contrato da rota sem mudança, BR2.6).
- **Métricas e logs (OD-1, OD-2):** `RealDiscoveryAcceptanceMetrics` (`bot_real_discovery_acceptances{origin}`, `bot_real_discovery_acceptance_refusals{route}`); `discovery_cycle_unavailable` com `BLOCKLIST_UNAVAILABLE`; `discovery_blocked_removed{mode}`; as linhas `Real discovery acceptance recorded/missing` e `Discovery selection: ... mode=REAL, status, selected, blockedRemoved`.
- **ArchUnit:** `ONLY_SELECTION_READER_READS_BLOCKED_MINTS` com a amostra que viola (`ReadingBlockedMintsSample`) e um teste de tenant do repositório novo (todo método público recebe `TenantScope`, toda instrução filtra `tenant_id = :tenant`, nenhum módulo de fora o alcança).
- **Contrato:** `openapi-guest.yaml` regenerado; `schema.d.ts` do `apps/web` regenerado (`gen:api`) e conferido (`check:api`).
- **Telas:** componente `RealDiscoveryAcceptance` (aviso na caixa de alerta atual, caixa desmarcada, motivo ligado ao botão por `aria-describedby`); M3 no `BotWizard` (etapa 3, desmarca ao voltar ou trocar o tipo, envia `realDiscoveryAccepted: true`, mensagem do 422); M10 no `EditSelectionDialog` (desmarcada a cada abertura e ao trocar o tipo); um rascunho REAL deixa de ser forçado para "Tokens escolhidos".
- **Ponta a ponta:** `apps/web/e2e/zz-real-discovery/real-discovery.spec.ts`.
- **Carga:** `scripts/load/real.mjs` (bot 2 de cada carteira em descoberta com o aceite na etapa 3; 50 mints bloqueados pela rota do administrador, 20 entre os candidatos; relatório com as duas contagens), `real-stats.mjs` (grupos por `selection=<kind>` e portão de 1,2 com 500 ciclos, com a função importada de `u5-discovery.mjs`), `load-test.mjs` (passa as linhas do cronômetro ao cenário).
- **Runbooks:** `docs/runbooks/real-discovery.md` (primeiro uso só na carteira do fundador com teto baixo, métricas, logs, rollback, consulta só de leitura, ensaio, portão) e o ajuste de `docs/runbooks/bot-deletion.md` (nome do log e etiqueta `operation`).

## Decisões principais

- O aceite na criação vai na etapa 3 do rascunho (functional-spec §5); `POST /bots` não mudou.
- O conteúdo da idempotência passou a ser calculado depois da trava do bot, para normalizar o campo pela política do bot travado (BR1.10). Para os demais comandos o conteúdo continua o mesmo de antes.
- A contagem dos bloqueados é um agregado numa CTE da mesma instrução (`excluded`), unido aos candidatos por `left join ... on true`: a contagem sai mesmo quando nenhum candidato sobra. É uma instrução só, como o PD-1 pede, mas não uma função de janela.
- A rota `GET /bots/{botId}/selection/last-cycle` continua com os quatro valores de `outcome` do contrato; o estado novo aparece lá como `LISTING_UNAVAILABLE` (a tela já diz "o bot só avaliou saídas").
- `RealDiscoveryAcceptanceMetrics` não tem `@ProcessRole` (o `BotCommandService` existe nos dois processos); o executor de recusas é pego por `ObjectProvider` e só existe na API.
- A `GuestOpenApiContractTest` ganhou as três rotas na lista de exceções que podem nomear "REAL" (o código novo cita REAL) e um teste do contrato C3.

## Testes

Contagens dos testes desta Unit (todos verdes na última execução):

| Camada | Testes | Execução |
|---|---|---|
| Política (unidade, antes do código) | `RealDiscoveryAcceptancePolicyTest` 11 | Red: compilação ("cannot find symbol RealDiscoveryAcceptancePolicy/AcceptanceDecision"); Green 11/11 |
| Aceite nas rotas (IT, antes do serviço) | `RealDiscoveryAcceptanceIT` 13 | Red: 12/12 falhando (etapa 1 recusada pela U1 e campo desconhecido); Green 13/13 |
| Disputa e atomicidade | `RealDiscoveryAcceptanceRaceIT` 2 | 2/2 |
| Executor de recusas | `BotRefusalAuditExecutorTest` 9, `BotDeletionMetricsTest` 6, `AuditLanesIT` 1, `BotDeletionAuditLimitIT` 4, `DeletionNotFoundTest` 3, `BotDeletionServiceObservabilityTest` 4 | todos verdes |
| Seleção com a lista (antes do código) | `RealDiscoverySelectionReaderTest` 9, `CandidatesExcludedMintsIT` 5, `RealDiscoverySelectionFailuresIT` 5, `RealDiscoveryBlockedExitIT` 2, `CycleSelectionRecordCompatibilityIT` 3 | Red: compilação (`selectCounted`, `CandidateSelection`, `BLOCKLIST_UNAVAILABLE`, construtor do leitor); Green em todos |
| Controles do REAL e REAL desligado | `RealDiscoveryBuyThroughBarrierIT` 2, `DiscoveryRealRulesIT` 3 (1 novo) | todos verdes |
| Separação dos modos | `PaperDiscoveryIgnoresBlockListIT` 1 | verde |
| ArchUnit | `BotsArchitectureTest` 18 (3 novos) e as demais regras | todas verdes |
| Planos e tempos (sem portão) | `RealDiscoveryCandidatesPlanIT` 2, `RealDiscoveryAcceptancePlanIT` 1, `RealDiscoveryAcceptanceTimingIT` 1 | verdes; p95 local: etapa 3 49 ms, seleção 42 ms; plano dos aceites por `bot_real_discovery_acceptance_bot_idx`; candidatos com filtro `<> ALL`, sem junção por mint |
| Métricas e logs | `RealDiscoveryAcceptanceMetricsTest` 6, `RealDiscoveryLogTest` 2, `DiscoveryMetricsTest` 6, `SelectionLogTest` 4 | verdes |
| Migração | `Migration0033IT` 7, `AnonymizationMigrationIT` 6, `Migration0026IT` 3, `Migration0032IT` 5 | verdes |
| Contrato | `GuestOpenApiContractTest` 20 e os demais `*OpenApiContractTest`; `check:api` | verdes |
| Telas (Jest) | `BotWizard.test.tsx` 8 (novo), `EditSelectionDialog.test.tsx` 18, `BotScreens`, `SelectionStep`, `BotDetail` | 79/79 nos cinco arquivos |
| Carga (`node:test`) | `load-test-real.test.mjs` (4 novos) e `load-test-u5-discovery.test.mjs` | 47/47 |
| Regressão | `SelectionControllerIT` 11, `DiscoveryCycleIT` 5, `MarketSelectionQueryIT` 4, `LastCycleControllerIT` 5, `DiscoveryListingMeasurementIT` 2, `BotRoutesIT` 15, `BotDeletionServiceIT` 22, `SelectionValidatorTest` 10 | verdes |

Suíte completa:

- **Backend, unitários (`mvnw test`, sem JaCoCo):** verde, 0 falha e 0 erro em todas as classes de teste (cerca de 3.230 testes; o diretório de relatórios ainda tinha o relatório antigo de `DeletionAuditExecutorTest`, renomeado).
- **Backend, integração:** rodaram só os ITs listados acima (cerca de 40 classes); o `mvnw verify` completo com o JaCoCo não rodou nesta máquina.
- **`apps/web`:** `jest --coverage` com 96 suítes e 1.088 testes verdes, com o piso de 80% de linhas atendido (o comando sai com 0); `tsc --noEmit`, ESLint, Prettier e `check:api` verdes.

## Testes escritos e não executados aqui

- `apps/web/e2e/zz-real-discovery/real-discovery.spec.ts`: roda pelo `bash scripts/verify.sh` (validador local, KMS simulado, administrador do smoke), que só o responsável altera. A pasta precisa ser acrescentada à lista do `verify.sh` depois de `e2e/zz-bot-deletion`. Só foi conferido com `playwright test --list`, `tsc` e ESLint.
- O cenário `real` de carga roda só pelo workflow manual `load-test`; aqui rodaram os testes `node:test` dele.
- O `mvnw verify` completo com o JaCoCo (piso de 80%) não rodou nesta máquina; a cobertura do backend fica para o run `ci` do commit da Unit.

## Desvios do plano

- **Step 1:** o `BotWizard.test.tsx` não existia; o Jest foi conferido com `EditSelectionDialog.test.tsx` e o arquivo novo foi criado no Step 17.
- **Step 5:** o IT ficou em `bots/web/RealDiscoveryAcceptanceIT` (não em `bots/application`), para usar a base das rotas da seleção (`AbstractSelectionRoutesIT`, que ganhou os ajudantes de rascunho REAL).
- **Steps 9 e 11:** com o REAL desligado na configuração de teste, o ciclo de um bot REAL pula antes da decisão (BR2.9). Por isso `RealDiscoverySelectionFailuresIT` e `RealDiscoveryBlockedExitIT` exercitam, com o banco real, a leitura, a seleção do `decision` e o registro como o ciclo os encadeia; a compra pela barreira ficou em `RealDiscoveryBuyThroughBarrierIT` (base dos ITs da execução REAL, TxSigner simulado) e no spec do Step 19. A venda do token bloqueado pela barreira é a regra existente do intent 261113 e não ganhou teste novo.
- **Step 13:** não havia uma regra ArchUnit de tenant do `bots` para estender; foi criado um teste de tenant específico do repositório novo.
- **Step 14:** o primeiro desenho do `RealDiscoveryAcceptancePlanIT` (100 bots com 100 aceites) levou o planejador a uma varredura sequencial com saída antecipada do `exists`; a semente final é de 1.000 bots com 10 aceites cada (10.000 linhas), e o plano usa o índice `(bot_id)`.
- **Step 19:** o bloqueio do mint é feito pela rota do administrador (`POST /api/v1/admin/real/token-blocks`), a mesma que a tela do administrador chama, e não pela tela.
- **Rename (Step 8):** foi feito com `git mv`, que deixou a renomeação dos dois arquivos no índice do git (nada foi commitado).

## Lacunas e riscos

- O portão do cenário `real` (500 ciclos em cada grupo) foi implementado como o desenho pede; com 21 carteiras e ciclos a cada 5 minutos, um run de 25 minutos pode não chegar a 500 ciclos de descoberta. Se isso acontecer, o `load-test` falha com "ciclos da descoberta REAL abaixo de 500"; o limite não foi alterado.
- A cobertura de linhas do backend (JaCoCo, piso de 80%) não foi medida aqui e fica para o run `ci`. A do `apps/web` foi medida e passou.
