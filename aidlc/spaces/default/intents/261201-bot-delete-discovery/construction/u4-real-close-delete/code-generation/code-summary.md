# Resumo do código — U4 `u4-real-close-delete`

Intent `261201-bot-delete-discovery`. Plano aprovado: `code-generation-plan.md` (24 passos, todos marcados). Contrato de testes: `custom` (`contract_sha256` `sha256:a5a77179ba1121e9ea3d4b029bec5f6a27e523dfd39352cee7f68841307aca4e`), estratégia `Standard`, escopo `feature`, piso de 80% de linhas.

## O que a Unit entrega

- **Encerramento das posições de um bot REAL parado.** `POST /api/v1/bots/{botId}/position-close-requests` (202 com o pedido, os itens e a versão nova do bot) e `GET .../position-close-requests/{requestId}` (situação calculada). O `CloseRequestJob` do worker cria uma venda `CLOSE_REQUEST` por token, uma de cada vez, com a chave `requestId:mint`, limitada à quantidade do próprio bot; todo item termina (espera de no máximo 10 minutos).
- **Exclusão do bot REAL.** `DELETE /api/v1/bots/{botId}` aceita bot REAL `STOPPED` ou `VALIDATED` sem posição, sem pedido aberto e sem ordem em andamento; a recusa `REAL_DELETE_NOT_AVAILABLE` da U2 sai (continua documentada como não mais devolvida).
- **Travas.** A barreira e a conferência antes do envio tratam `CLOSE_REQUEST` como a liquidação, sem o kill switch e sem a liberação; param só com `DIVERGENCE`, `RESTORE` e `RESTORE_CHECK_PENDING`. O kill switch e a revogação da liberação poupam a venda; a liquidação e o rebaixamento do modo a cancelam.
- **Telas.** Diálogo M5 do bot REAL com a mensagem de cada `reason` e o caminho "Encerrar posições" / "Ver encerramento"; tela M6 REAL (`RealCloseDialog`) com, antes do pedido, cada token e a quantidade do bot disponível agora, e depois a situação e a quantidade planejada de cada token, "Tentar de novo", "Excluir bot" e o aviso do saque com `REAL_DISABLED`. "Ver encerramento" segue o pedido aberto que o servidor devolve com o bot, inclusive depois de recarregar a página.
- **Acréscimos da revisão (iteração 1).** Rota aditiva `GET /api/v1/bots/{botId}/position-close-requests/preview` (`{ positions: [{ mint, availableBaseUnits }] }`, a mesma leitura do pedido; 404 para outra conta ou bot excluído, 409 `BOT_STATE_FORBIDS_CLOSE` ou `REAL_DISABLED`, 503 `POSITIONS_UNAVAILABLE`); `plannedBaseUnits` (texto) em cada posição do `CloseRequest`; `openCloseRequestId` (pode ser null) no `BotDetail`; `requestId` no problema 409 `CLOSE_REQUEST_ALREADY_OPEN` (esquema `CloseRequestRefusedProblem`).
- **Flag nova** `memetrade.real.close-requests.enabled` (`MEMETRADE_REAL_CLOSE_REQUESTS_ENABLED`, Terraform `real_close_requests_enabled`), desligada por padrão na API e no worker.

## Arquivos

A lista completa está em `source-manifest.json` (138 caminhos). Os principais:

| Área | Arquivos |
|---|---|
| Migração | `db/changelog/changes/0034-real-close-request.sql` (8 changesets com rollback) e `db.changelog-master.yaml` |
| `riskcontrol` | `OrderOrigin` (`CLOSE_REQUEST`), `OrderIntent.closeRequestSell` e `closeRequestDecision`, `RealRiskPolicy` (`STOP_CLOSE_REQUEST`, sem `NOT_RELEASED` para `CLOSE_REQUEST`) |
| `botwallet` | `RealExecutionWallet.recheckBeforeSend(..., Origin)` e `RealExecutionWalletService`; `RealKillSwitchService` e `ReleaseService` passam o filtro de origem |
| `realexecution` | `api`: `PositionClose`, `CloseRequestStatus`, `CloseQuantitySource`, `RealOrderOrigin`, `RealExecutionPort.cancelUnsent(..., excludeOrigins)`; `infra`: `CloseRequestJob`, `JdbcCloseItemRepository`, `RealPositionClose`, `CloseRequestMetrics`, `JdbcRealExecutionStore` (`insertCloseOrder`, `saleInProgress`, filtro no `cancel`), `RealExecutionSchedule` (método agendado novo), `OrderDriver` |
| `bots` | `PositionCloseService`, `CloseRequestRefused`, `PositionsUnavailable`, `CloseRequestView`, `BotDeletionService` (pré-leitura REAL), `BotCommandService` (`CLOSE_PENDING`), `BotDeletionPolicy` e `RealDeletionFacts`, `RealClosePolicy`, `RealHolding`, `BotHoldingsAdapter`, `CloseRequestFlags`, `JdbcPositionCloseRequestRepository`, `RealBotOwnership.stoppedRealBotOf`, `BotController`, `BotDtos`, `BotWebErrors`, `BotRefusalAuditExecutor`, `BotDeletionMetrics`, `DeletionNotFound` |
| `pnl` | `RealBotHoldingsReader` sem `@ProcessRole` (vale na API e no worker) |
| Compartilhado | `ErrorCode` (`BOT_STATE_FORBIDS_CLOSE`, `CLOSE_REAL_DISABLED` com código `REAL_DISABLED`, `CLOSE_REQUEST_ALREADY_OPEN`, `NO_OPEN_POSITIONS`, `POSITIONS_UNAVAILABLE`; `ORDER_IN_PROGRESS` reutilizado), `IdempotentOperation.BOT_POSITION_CLOSE`, `AuditActions` (`REAL_CLOSE_REQUESTED`, `REAL_CLOSE_FINISHED`, `REAL_CLOSE_REQUEST_REFUSED`), `RuntimeSettingsGuard` (agendador 31 a 33, pool 39), `route-registry.yml`, `application.yml`, `application-worker.yml` |
| Contrato | `openapi-guest.yaml` regenerado (`CloseRequest`, `CloseRequestPosition`, as duas rotas, `reason` novos, 503 da exclusão, `origin` `CLOSE_REQUEST` da ordem REAL) e `apps/web/src/lib/api/schema.d.ts` regenerado |
| Web | `RealCloseDialog.tsx`, `close-messages.ts`, `DeleteBotDialog.tsx`, `deletion-messages.ts`, `BotDetail.tsx`, `guest-api.ts`, `test-support.tsx`; spec `e2e/zz-real-close-delete/real-close-delete.spec.ts` |
| Infra | `docker-compose.yml` (worker 31 e 39), `infra/docker-compose.real.yml` (32 e 40, flag ligada na API e no worker), `infra/terraform/main.tf` (variável e flag em `api_environment` e `worker_environment`, worker 31 e 39), `modules/data/main.tf` (`db.t4g.small` só no `app`), testes `services_secrets.tftest.hcl`, `close_requests_flag.tftest.hcl` e `data_instance_class.tftest.hcl` |
| Carga | `scripts/load/real.mjs` (`closeAndDelete` do bot 3), `real-stats.mjs` (`closingSummary`, `closingFailures`, seção do relatório), `load-test-real.test.mjs` |
| Runbook | `docs/runbooks/real-close-request.md` |

## Decisões tomadas no código

1. **Origem no recheck sem depender da barreira.** O desenho pedia `recheckBeforeSend(..., OrderOrigin)` com o enum do `riskcontrol`. Duas regras ArchUnit existentes (`RealOpsArchitectureTest.theBotWalletNeverDependsOnTheRiskControl` e `RealRiskArchitectureTest.theBotWalletNeverDependsOnTheBarrier`) proíbem o `botwallet` de depender do `riskcontrol`. Sem afrouxar as regras, o recheck recebe o enum próprio `RealExecutionWallet.Origin` (`BOT`, `USER_LIQUIDATION`, `CLOSE_REQUEST`, os mesmos nomes da coluna) e o filtro do `cancelUnsent` usa `realexecution.api.RealOrderOrigin`.
2. **`PositionClose.requestClose` e `CloseQuantitySource.available` recebem também a pessoa** (`userId`), além do que o C9 lista: o item guarda tenant, pessoa e bot (SD-1) e a leitura `RealBotHoldings` precisa da pessoa.
3. **A regra R1 do `OwnQuantityArchitectureTest`** passa a aceitar, pelo nome, só o `bots.infra.BotHoldingsAdapter` além do ciclo do worker, porque o desenho aprovado (BR2.1, logical-components) leva a leitura das posições ao pedido e à exclusão na API. A amostra que viola continua falhando. Nenhuma outra regra foi mudada.
4. **Ordem das recusas da exclusão REAL.** Além das duas perguntas do RD-4 antes de ler as posições, a pré-leitura pergunta também `hasOpen` (pedido aberto), para que um bot com encerramento em andamento responda `CLOSE_PENDING` ("Ver encerramento") e não `OPEN_POSITION`. A política pura decide `CLOSE_PENDING`, depois `ORDER_IN_PROGRESS`, depois `OPEN_POSITION`. Sob a trava, as duas perguntas são feitas de novo e a versão é comparada com a lida antes das posições.
5. **O `PositionExitGuard` é consultado no passo 3 do job** (transação curta, sob a trava da pessoa), não no passo 2: o guard exige transação (`MANDATORY`) e a trava da pessoa, como na liquidação e no consumidor de decisões. A leitura do `CloseQuantitySource` continua fora de qualquer transação.
6. **Uma venda do pedido em andamento não é espera dos outros itens.** Enquanto um item do mesmo pedido tem venda em andamento, o job não tenta os outros (BR1.8) e não grava espera neles, para que o limite de 10 minutos não vença durante a venda do item anterior. `BOT_ORDER_IN_PROGRESS` fica para uma ordem do bot que não é do pedido.
7. **Quantidade da venda** = `min(planejada, disponível do bot, posição da carteira no ledger REAL)`; zero termina o item com `NOTHING_TO_SELL`.
8. **Venda recusada pela barreira** é gravada `FAILED` com `PAUSED` (pausa do conjunto) ou `RISK_REJECTED`, com a mesma chave, e nunca é tentada de novo.
9. **Leitura do scan do job.** O job lê os pedidos sem recibo que têm item sem fim, ou cujo último item terminou na última hora (uma passagem que parou antes do recibo). O recibo `real_close_outcome` garante um único `REAL_CLOSE_FINISHED` e uma única contagem.
10. **Concessão** pelo relógio do banco (`now() + 30 s`), como as concessões das ordens; a espera de 10 minutos usa o relógio injetável.
11. **Métricas das posições** são contadas no fim do pedido (uma vez, pelo recibo), com a situação final de cada posição.
12. **Banco `db.t4g.small`:** `instance_class` vale `db.t4g.small` só para o `app`; o banco do TxSigner continua `db.t4g.micro`.
13. **Flags lidas a cada pedido e a cada passagem** (`Environment`), sem cache: desligar a flag numa implantação vale na primeira requisição seguinte.
14. **Prévia das posições (revisão, achado 2).** A prévia confere as mesmas condições do pedido antes de ler (bot da pessoa e não excluído, as duas flags, REAL `STOPPED`) e lê as posições pelo `BotHoldingsAdapter`, fora de transação; não grava nem audita. Além dos códigos pedidos pela revisão, responde 409 `REAL_DISABLED` com uma flag desligada, como o pedido, para a tela mostrar o caminho do saque antes do clique. Uma falha da leitura conta na série `real_close_holdings_unavailable{route="CLOSE_REQUEST"}` (a prévia é a primeira leitura do pedido), sem série nova.
15. **Pedido aberto (revisão, achado 3).** `PositionClose.openRequest(tenant, bot)` devolve o pedido mais novo com item aberto; `hasOpen` passou a usar a mesma consulta (o número de consultas do repositório que o ArchUnit confere continua 10, e o `RealCloseRequestPlanIT` mede o plano da consulta nova). O 409 `CLOSE_REQUEST_ALREADY_OPEN` usa um corpo próprio (`CloseRequestRefusedProblem`, como o `BotDeletionRefusedProblem` da U2), para não mudar o `Problem` compartilhado de todas as rotas. A tela não guarda mais o pedido na memória da aba: segue `openCloseRequestId` do bot ou o `requestId` do 409.
16. **Quantidades na tela** em unidades base, formatadas só por `features/real/money.ts` (`formatBaseUnitsText`), porque o contrato não traz os decimais do mint; o `bigint` fica só nesse arquivo.

## Ordem dos testes (contrato `custom`)

Testes escritos antes do código, com o Vermelho registrado:

| Passo | Testes | Vermelho |
|---|---|---|
| 3 | `RealRiskPolicyTest` (aninhado `CloseRequestBR31`), `RealExecutionWalletServiceRecheckTest`, `OrderIntentTest` | falha de compilação: `OrderOrigin.CLOSE_REQUEST`, `OrderIntent.closeRequestSell` e a assinatura nova do recheck não existiam |
| 5 | `CloseRequestCancellationIT` | 2 de 4 falharam: o kill switch (`CANCELLED:KILL_SWITCH`) e a revogação (`CANCELLED:REAL_DISABLED`) cancelavam a venda `CLOSE_REQUEST` |
| 7 | `CloseRequestStatusTest`, `CloseRequestJobIT`, `CloseRequestJobConcurrencyIT`, `CloseRequestJobTenantIT` | falha de compilação: `PositionClose`, `CloseQuantitySource`, `CloseRequestJob` e `CloseRequestStatus` não existiam |
| 9 | `BotDeletionPolicyTest` (casos REAL novos), `RealClosePolicyTest`, `PositionCloseRequestIT`, `RealBotDeletionIT`, `RealBotDeletionRaceIT`, `ClosePendingBlocksCommandsIT` | falha de compilação: `RealDeletionFacts` e `RealClosePolicy` não existiam (as rotas não existiam) |

As demais camadas (rotas, telas, métricas, ArchUnit, configuração, Terraform, carga e runbook) foram implementadas e testadas em seguida. Os acréscimos da revisão (prévia, `plannedBaseUnits`, pedido aberto) são de rotas e telas, fora da lista de testes antes do código; foram implementados e testados em seguida (`PositionClosePreviewIT`, testes novos em `PositionCloseRequestIT` e `CloseRequestStatusTest`, Jest).

## Testes e resultados

Comandos (todos em `apps/api`, depois de `./mvnw -q spotless:apply`):

| Comando | Resultado |
|---|---|
| `./mvnw -q test` (suíte unitária inteira do backend) | 2.712 testes, 0 falhas, 0 erros |
| ITs da Unit e vizinhos (lista abaixo), `./mvnw -q -DskipTests=false -Dtest=none -Dit.test='...' verify` | ver "ITs" |
| `corepack pnpm@10.18.3 --dir apps/web run test:coverage` | 97 suítes, 1.100 testes, 0 falhas; linhas 94,09% (piso 80%); `RealCloseDialog.tsx` 85,5%, `DeleteBotDialog.tsx` 92,85% |
| `corepack pnpm@10.18.3 --dir apps/web run typecheck`, `lint`, `check:api` | sem erros; `schema.d.ts matches openapi-guest.yaml` |
| `GuestOpenApiContractTest` com `-Dopenapi.write=true` e de novo sem | 21 de 21 verdes (e as outras 4 classes de contrato verdes) |
| `node --test scripts/load/load-test-real.test.mjs` | 42 de 42 verdes |

ITs (Testcontainers, PostgreSQL real com as migrações): uma rodada com 30 padrões (`Migration0034IT`, `CloseRequest*IT`, `PositionCloseRequestIT`, `RealBotDeletion*IT`, `ClosePendingBlocksCommandsIT`, `RealClose*IT`, `ProcessRoleContextIT`, `WorkerProcessRoleContextIT`, os testes de migração 0026, 0032, 0033 e da anonimização, `BotDeletion*IT`, `BotRoutesIT`, `SelectionControllerIT`, `RealDiscoveryAcceptanceIT`, `DecisionConsumerIT`, `OrderDriverIT`, `Liquidation*IT`, `RealModeIT`, `ReleaseAndGatesIT`, `KillSwitchIT`, `RealRoutesIT`, `RealBotHoldings*IT`, `OwnQuantity*IT`, `BotDeletionPnlIT`, `RealOffByDefaultRoutesIT`, `TransactionalRealRiskGateIT`, `RealDiscoveryBuyThroughBarrierIT`, `RealBotDecisionIT`) somou 349 testes, com 2 problemas em testes de antes da U4, corrigidos e rodados de novo, verdes:

- `BotDeletionServiceIT.aRealBotIsRefusedAndAudited` esperava a recusa `REAL_DELETE_NOT_AVAILABLE` da U2; virou `anActiveRealBotIsRefusedByItsStateAndAudited` (22 de 22 verdes).
- `OwnQuantityExitsIT` declarava um `RealBotHoldings` falso; com o leitor real agora também na API, o falso ganhou `@Primary` (1 de 1 verde).

Também rodaram à parte e verdes: `CloseRequestJobIT` com o teste novo da recusa do TxSigner (16), `CloseRequestRealOffByDefaultIT` (1), `RealBotDeletionLedgerIT` (2), `CloseRequestAmbiguousMetricIT` (1), `RealCloseRequestTimingIT` (1), `RealCloseRequestPlanIT` (1), `RealCloseTenTokensIT` (1), `CloseRequestCancellationIT` (4), `KillSwitchIT` (9), `RealOffByDefaultRoutesIT` (1), `BotDeletionPnlIT` (6) e as 5 classes de contrato.

### Depois da revisão (iteração 1)

| Comando | Resultado |
|---|---|
| Comando de ITs da revisão (`Migration0034IT,CloseRequestJob*IT,PositionCloseRequestIT,RealBotDeletion*IT,ClosePendingBlocksCommandsIT,RealClose*IT,ProcessRoleContextIT,AnonymizationMigrationIT,Migration0026IT,Migration0032IT,Migration0033IT`) mais `PositionClosePreviewIT`, `verify` | rodada 1: 18 classes, 98 testes, 0 falhas; rodada 2: 18 classes, 98 testes, 0 falhas |
| `./mvnw -q -DskipTests=false -Dit.test='BotRoutesIT,WorkerProcessRoleContextIT,BotDeletionServiceIT,CloseRequestRealOffByDefaultIT,CloseRequestAmbiguousMetricIT,CloseRequestCancellationIT,OwnQuantityExitsIT,BotDeletionPnlIT' verify` | unitários: 364 classes, 2.714 testes, 0 falhas; ITs: 8 classes, 55 testes, 0 falhas |
| `GuestOpenApiContractTest` com `-Dopenapi.write=true` e de novo sem; `CloseRequestArchitectureTest`, `RouteRegistryTest`, `CloseRequestStatusTest` | 22, 7, 9 e 16 testes, 0 falhas |
| `corepack pnpm@10.18.3 --dir apps/web run test:coverage` | 97 suítes, 1.107 testes, 0 falhas; linhas 94,15% |
| `typecheck`, `lint`, `check:api`, `prettier --check src e2e` do `apps/web` | sem erros; `schema.d.ts matches openapi-guest.yaml` |

O 503 da leitura das posições nos testes (`PositionCloseRequestIT`, `RealBotDeletionIT`, `RealBotDeletionLedgerIT` e `PositionClosePreviewIT`) vem do dublê `SwitchableHoldings`, `@Primary` só nos contextos dos testes do encerramento (`AbstractRealCloseIT`) e religado na leitura real depois de cada teste; o truque do orçamento de 1 ns, que corria contra a leitura e falhava às vezes com 409 `OPEN_POSITION`, saiu. Os dois testes do `CloseRequestJobIT` que comparam a posição inteira passaram a esperar também a quantidade planejada.

Medidas sem portão (registradas pelos testes): pedido p95 177 ms e exclusão p95 96 ms em 12 amostras (`RealCloseRequestTimingIT`); pedido de 10 tokens `COMPLETED` em 10 passagens, 50 s do relógio do job (`RealCloseTenTokensIT`); planos com 10.000 pedidos usam os índices parciais dos itens abertos e as chaves (`RealCloseRequestPlanIT`).

## Depois da CI vermelha (commit `82b4a18`, run `ci` 47468060403)

Duas falhas, corrigidas no commit seguinte:

- **`backend`: `Migration0023AdditiveIT.theExistingRealTablesAreTheSameWithoutAndWithTheMigration`.**
  - **Causa:** o teste desfazia a 0023 e todas as migrações seguintes e depois aplicava o changelog inteiro. Com isso, a "foto" de `real_order` depois da 0023 passou a incluir as mudanças da 0034 (`close_request_id` e a nova checagem de `origin`), e a comparação falhou.
  - **Correção:** depois de desfazer, o teste aplica de volta só os 4 changesets da 0023 (`Liquibase.update(4, "")`) e compara as tabelas nesse ponto. Ele também confere no `databasechangelog` que voltaram exatamente os changesets da 0023 e nenhum da 0024 em diante. Só então aplica o restante do changelog.
  - **O que continua protegido:** colunas, gatilhos, privilégios, restrições e linhas de `real_ledger_entry` e `real_order` ficam iguais sem e com a 0023. As mudanças da 0034 são cobertas pelo `Migration0034IT`.
- **`smoke`: `zz-real-close-delete` "a REAL bot of the recorded mint buys once and is stopped".**
  - **Causa:** a estratégia de teste do swap gravado (`RecordedSwapStrategy`, só no perfil `test`) decide `HOLD` quando a carteira do bot já tem posição no mint gravado. O `zz-paper-real-unico` deixa essa posição: o bot REAL dele compra o mint e só é parado. Por isso o primeiro ciclo do bot novo foi `action=HOLD, outcome=NO_ORDER` (log do worker, 02:58:04) e nenhuma compra aconteceu.
  - **Não é defeito do produto:** é uma regra da estratégia de teste, que olha a carteira inteira, combinada com o estado que um spec anterior deixa na conta do smoke.
  - **Correção:** antes de criar o seu bot, o spec procura os bots REAL parados da conta do smoke que ainda têm o mint gravado disponível (pela prévia). Para cada um, faz o pedido de encerramento pela rota desta Unit e espera `COMPLETED`. Só então deposita e cria o bot. O spec continua provando a compra, a recusa da exclusão, o encerramento pela tela M6, a exclusão e o P&L. O passo novo ainda exercita o encerramento pela API em outro bot.
- **Comandos:**
  - `Migration0023AdditiveIT` e `Migration0034IT` com `-Dit.test=... verify`: 3 e 7 testes, 0 falhas.
  - `prettier --write`, `lint` e `typecheck` do `apps/web`: sem erros.
- **Não rodado aqui:** o `bash scripts/verify.sh`. Nesta máquina a execução local costuma morrer por falta de memória, então a prova é o run `ci` verde do commit da correção (team.md "Verificação dos pontos de controle").

### Segunda rodada (commit `0480767`, run `ci` 47472856368)

O `backend` ficou verde e o teste 1 do `zz-real-close-delete` passou. O teste 2 (M5/M6) falhou: a célula da posição mostrou "Falhou" e nunca "Vendida".

- **Causa da venda que falhou:** a ordem da venda foi de `PROPOSED` para `FAILED` com `UPSTREAM_UNAVAILABLE` na cotação, e a tela M6 mostrou a quantidade planejada de **35.728.671** unidades base.
  - O `jupiter-stub` serve uma única venda gravada, de exatamente `RECORDED_SELL_UNITS` = 35.728.672, e o `JupiterClient` recusa uma cotação de outro valor ("quote for another amount").
  - Cada compra no validador local move o pool clonado. A compra do `real-swap` e a do `zz-paper-real-unico` entregam exatamente 35.728.672 unidades, e por isso o encerramento do primeiro conserto vendeu essa posição (`COMPLETED`). A terceira compra, a do próprio spec, entregou uma unidade a menos.
  - Uma posição comprada pelo spec no validador local, depois de duas idas e voltas no pool, não pode ser vendida com a gravação atual.
- **Por que "element(s) not found":** é só a frase final do Playwright. O log mostra o localizador encontrado 5 vezes com "Vendendo" e 176 com "Falhou", e o retrato da página mostra o diálogo com a linha, a quantidade, "Falhou" e "Tentar de novo". A tela está correta, então não há defeito de UI nem teste Jest novo.
- **Não é defeito do produto:** na mainnet a Jupiter cota o valor pedido. O limite é da gravação de uma única venda.
- **Correção (no spec):** o spec não compra mais com um bot próprio. O teste 1 procura, pela prévia, o bot REAL parado da conta do smoke que tem o mint gravado com exatamente `RECORDED_SELL_UNITS` disponível. É o bot que o `zz-paper-real-unico` deixa (`holdersOfTheRecordedSale`).
  - O teste 1 confere que esse bot é REAL, está `STOPPED` e tem a própria compra `CONFIRMED`, e abre a tela dele.
  - Os testes 2 a 4 continuam iguais: a recusa da exclusão, a venda pela M6 até "Vendida" com `COMPLETED`, a exclusão (MARKED) e a linha "Excluído" no P&L REAL. A diferença é que o teste 4 usa o nome lido do bot.
  - A prévia agora confere a quantidade exata (`35.728.672 unidades base`).
  - O passo `emptyTheRecordedMint` do primeiro conserto saiu, porque não há mais compra a destravar.
- **Comandos:**
  - `prettier --write` no spec, `pnpm lint` e `pnpm typecheck` do `apps/web`: sem erros.
  - Jest de `RealCloseDialog.test.tsx` e `DeleteBotDialog.test.tsx`: 27 testes, 0 falhas.
- **Não rodado aqui:** o `bash scripts/verify.sh` (falta de memória nesta máquina). A prova é o run `ci` do commit desta correção.

## Testes não executados aqui

- **`terraform fmt`, `terraform validate` e `terraform test`:** o Terraform não está instalado nesta máquina. O alinhamento do `fmt` foi mantido à mão. O responsável roda `terraform -chdir=infra/terraform test` antes do próximo `apply` (team.md "Testes da IaC"), incluindo os dois arquivos de teste novos.
- **Spec de ponta a ponta `e2e/zz-real-close-delete`:** escrito, tipado e com lint (com a conferência da prévia acrescentada na revisão); não foi executado aqui (precisa do `bash scripts/verify.sh` com o overlay do REAL e das gravações `RECORDED_FIXTURES`). O responsável o acrescenta ao `verify.sh` depois de `e2e/zz-real-discovery`. A venda do spec depende de a cotação gravada de venda da Jupiter simulada aceitar a quantidade comprada pelo bot (`RECORDED_SELL_UNITS`).
- **`mvnw verify` completo com JaCoCo:** não rodado nesta máquina (costuma morrer por falta de memória); a cobertura do backend e a suíte inteira de ITs são conferidas no run `ci` do commit da Unit.
- **Cenário `real` do `load-test`:** só os testes `node:test` com dublês rodaram; o run real é manual (`load-test`) e é pré-requisito da implantação na mainnet, porque a mudança toca o REAL.

## Desvios e lacunas

- **Origem do recheck** com enum do `botwallet` (`RealExecutionWallet.Origin`) e filtro do `cancelUnsent` com `RealOrderOrigin`, por causa de duas regras ArchUnit existentes (decisão 1). Sem mudança de comportamento.
- **C9 com `userId`** em `requestClose` e em `available` (decisão 2). O `contract-summary.md` já traz o `userId` no C9 (atualizado pelo coordenador na revisão).
- **Regra R1** aceita o `BotHoldingsAdapter` pelo nome (decisão 3), exigida pelo desenho aprovado.
- **Prévia com `REAL_DISABLED`** além dos códigos da revisão (decisão 14).
- **409 do pedido com corpo próprio** (`CloseRequestRefusedProblem`) em vez de uma extensão do `Problem` compartilhado (decisão 15).
- **Pedido aberto em outra aba com o bot já carregado:** a tela M6 abre na prévia; o clique em "Encerrar posições" recebe o 409 com `requestId` e passa a seguir esse pedido, sem criar outro.
- **Edição de arquivos pelo shell:** as contagens dos testes de migração (`AnonymizationMigrationIT`, `Migration0026IT`, `Migration0032IT`, `Migration0033IT`) foram atualizadas com um `sed -i`, contra a orientação de editar só com as ferramentas de arquivo. O conteúdo foi conferido depois e os testes passaram.
