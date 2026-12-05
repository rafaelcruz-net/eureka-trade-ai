# Desenho de segurança — U4 `u4-real-close-delete`

## SD-1 — Dono, tenant e bot em todo caminho

- **API.** O `BotController` recebe o pedido, a leitura do pedido e a exclusão. Tenant e pessoa vêm do token. O bot é conferido de duas formas:
  - na transação do comando, pela consulta do `bots` filtrada pelo tenant;
  - pelo `bots.api.RealBotOwnership`, que ganha `stoppedRealBotOf(tenantId, botId)`: só devolve o bot quando ele é REAL, está `STOPPED`, não está excluído e pertence à conta.

  Um `botId` de outra conta segue o 404 auditado da U2 (`BotOwnership.ownedByAnotherTenant`). (NFR3.1)
- **Leitura do pedido.** `PositionClose.status(tenantId, botId, requestId)` filtra pelos três valores. Se qualquer um não bate, a resposta é "não encontrado", e a rota devolve 404. (NFR3.2)
- **Job.** Cada item guarda `tenantId`, `userId` e `botId`, copiados do pedido na gravação, que acontece na mesma transação. O job usa só esses valores. Antes de reler a quantidade e de criar a ordem, ele chama `RealBotOwnership.stoppedRealBotOf` com eles.
  - Se o bot não confere (é de outra conta ou já não é REAL parado), o item termina com `POSITIONS_UNAVAILABLE` e uma linha de log de aviso.
  - Nesse caso, nenhuma leitura de posição nem ordem acontece.

  (NFR3.11)
- **Repositórios novos.** `JdbcPositionCloseRequestRepository` (`bots`) e `JdbcCloseItemRepository` (`realexecution`) recebem `TenantScope` em todo método público, e toda instrução filtra `tenant_id = :tenant`. Um teste ArchUnit por repositório confere isso, como o da U3. (NFR3.3)

## SD-2 — Venda limitada ao bot e uma transação por item

- **Quantidade.** O job relê a quantidade por `CloseQuantitySource.available(tenantId, botId, mint)` numa transação própria, só de leitura. Depois cria a ordem com `min(planejada, disponível)` em outra transação. Nada vende acima disso, porque duas regras do banco já existem e valem também para `CLOSE_REQUEST`:
  - **uma ordem em andamento por bot:** com o bot parado, nenhuma outra ordem do próprio bot nasce entre a leitura e a criação, e o `DecisionConsumer` descarta decisão de bot que não está `ACTIVE`;
  - **uma venda em andamento por pessoa e mint:** uma venda de outro bot do mesmo token espera.

  (NFR3.4)
- **Chave da ordem.** A chave é `requestId:mint`, com a restrição única atual de `idempotency_key`. A criação faz `INSERT ... ON CONFLICT (idempotency_key) DO NOTHING` e relê a ordem existente.
  - Reprocessar o job reencontra a mesma ordem, e o mesmo vale para uma ordem `AMBIGUOUS` resolvida pelo caminho atual.
  - Repetir o POST devolve a resposta gravada pelo mecanismo comum de idempotência, sem chamar `requestClose`.

  (NFR3.5)

## SD-3 — Travas e cancelamentos

- **Contrato interno da origem nova.**
  - `OrderOrigin` ganha `CLOSE_REQUEST`.
  - `OrderIntent` ganha a fábrica `closeRequestSell(tenantId, userId, botId, closeRequestId, mint, baseUnits)`, só para venda (`SELL`).
  - **Avaliação de risco.** Seu `decision_id` é `UUID.nameUUIDFromBytes("CLOSE_REQUEST:" + requestId + ":" + mint)`. Ele é determinístico por item, então uma avaliação repetida esbarra em `uq_real_risk_evaluation_decision`, e a avaliação existente é usada.
  - A forma nova de `real_risk_evaluation_bot_ck` está no RD-5.
- **Barreira.** O `RealRiskPolicy.stateAndSource` ganha um ramo para `CLOSE_REQUEST`:
  - não exige a liberação, ou seja, não dá `NOT_RELEASED`;
  - para só com `DIVERGENCE`, `RESTORE` e `RESTORE_CHECK_PENDING`, no conjunto novo `STOP_CLOSE_REQUEST`, ao lado do `STOP_LIQUIDATION`;
  - deixa a venda passar como a liquidação.
- **Conferência antes do envio.** `RealExecutionWallet.recheckBeforeSend(tenantId, userId, orderMode, boolean liquidation)` troca o `boolean` por `OrderOrigin origin`. Em `RealExecutionWalletService.recheckBeforeSend`, a conferência `paused.contains(KILL_SWITCH)`, que hoje cancela qualquer ordem, passa a valer para toda origem menos `CLOSE_REQUEST`. Depois vem o conjunto de pausas de cada origem:

  | Origem | Pausas que cancelam |
  |---|---|
  | `BOT` | qualquer pausa |
  | `USER_LIQUIDATION` | `STOP_LIQUIDATION` |
  | `CLOSE_REQUEST` | `STOP_CLOSE_REQUEST` |

  Os chamadores atuais passam `BOT` ou `USER_LIQUIDATION` no lugar do `boolean`, sem mudar o comportamento.
- **Testes escritos antes do código, no caminho da barreira e no do recheck:**
  - com o kill switch acionado, a venda `CLOSE_REQUEST` é aprovada e a ordem `BOT` é cancelada;
  - com `DIVERGENCE`, `RESTORE` ou `RESTORE_CHECK_PENDING`, a venda `CLOSE_REQUEST` é recusada como `PAUSED`;
  - sem a liberação, a venda `CLOSE_REQUEST` é aprovada.

  (NFR3.6)
- **Cancelamentos.** O `cancelUnsent` de cada chamador recebe um filtro de origem explícito. Sem filtro, o comportamento continua o de hoje.

  | Chamador | Filtro novo | Efeito sobre `CLOSE_REQUEST` | Comportamento atual |
  |---|---|---|---|
  | `RealKillSwitchService`, no acionamento e no job de cada minuto | `excludeOrigins = {CLOSE_REQUEST}` | é poupada | mantido |
  | `ReleaseService` (revogação) | `excludeOrigins = {CLOSE_REQUEST}` | é poupada | mantido |
  | `LiquidationService` | sem filtro | é cancelada com `LIQUIDATION` | — |
  | `RealModeService.lowerMode` | sem filtro | é cancelada com `MODE_LOWERED` | — |

  Testes escritos antes do código cobrem cada chamador e cada pausa. (NFR3.6)
- **Flags.** O pedido e o job conferem `memetrade.real.enabled` e `memetrade.real.close-requests.enabled`, lidas da configuração do processo. As duas vêm desligadas por padrão.
  - O pedido com qualquer uma desligada responde 409 `REAL_DISABLED`.
  - O job deixa o item esperando com `REAL_DISABLED`.
  - O TxSigner mantém a própria conferência de `txsigner.real.enabled`.

  O teste "REAL desligado por padrão" ganha um bot REAL parado com posição: sem ordem, sem assinatura e sem pedido ao KMS. (NFR3.7)
- **TxSigner.** A política não muda. Um teste de integração confere uma venda `CLOSE_REQUEST` com a saída mínima abaixo da cotação menos a derrapagem: ela fica `FAILED` com `SIGNING_REFUSED`. (NFR3.8)

## SD-4 — Auditoria e recusas

- **Eventos novos** pelo `AuditEventPublisher`:
  - `REAL_CLOSE_REQUESTED`, na transação do pedido;
  - `REAL_CLOSE_FINISHED`, uma vez por pedido, pelo recibo do RD-2.

  A exclusão REAL usa o evento da U2. (NFR3.9)
- **Recusas.** As recusas 409 vão ao `BotRefusalAuditExecutor` com a operação nova `CLOSE_REQUEST`. A exclusão já usa `DELETE`.
  - **Impressão digital:** `SHA-256("<CODE>|<route>|<botId>")`.
  - **Limite:** uma por hora para a mesma pessoa, bot e motivo.
  - **Fila:** a de 64. Uma fila cheia não muda a resposta.

  (NFR3.10)

## SD-5 — Fronteiras (ArchUnit)

- `REALEXECUTION_DOES_NOT_DEPEND_ON_PNL`: nenhuma classe do `realexecution` importa `pnl`.
- `ONLY_BOTS_IMPLEMENTS_CLOSE_QUANTITY_SOURCE`: a única implementação de `CloseQuantitySource` fica no `bots`.
- `ONLY_BOTS_CALLS_POSITION_CLOSE`: só o `bots` chama `PositionClose`.
- **Regra de tabelas:** nenhum módulo lê a tabela do outro. O `bots` não lê `real_close_item`, e o `realexecution` não lê `bot_position_close_request`.

Cada regra tem uma amostra que viola. (NFR3.3)

## SD-6 — Integridade e separação

- A exclusão REAL só grava a marca do bot, pela atualização condicional da U2. `RealBotDeletionLedgerIT` compara o ledger REAL byte a byte antes e depois. (NFR1.1)
- O pedido de bot PAPER é recusado antes de qualquer leitura de posição. Um teste confere que nenhuma leitura do ledger PAPER acontece. (NFR2.1)

## Sources

- `nfr-requirements/security-requirements.md` (NFR1.1, NFR2.1, NFR3.1 a NFR3.11) e `reliability-requirements.md` (NFR10.2).
- `functional-design/rules.md` (BR1.1 a BR1.11, BR3.1 a BR3.4, BR4.1 a BR4.3).
- `nfr-design-questions.md` (Q1).
- Código atual: `RealRiskPolicy`, `recheckBeforeSend`, os quatro chamadores de `cancelUnsent`, `RealBotOwnership`, `BotRefusalAuditExecutor` e as restrições únicas da 0019.

## Assumptions & Open Questions

None.
