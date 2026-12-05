# Entidades — U4 u4-real-close-delete

Base: `inception/requirements-analysis/requirements.md` (FR6.4, FR6.5, FR6.10, FR8.1, FR8.3), `inception/user-stories/stories.md` (US2.3, US4.3), `inception/domain-design/components.md` e `decisions.md` (ADR-004), `inception/contract-design/contract-summary.md` (C2, C4, C9) e `functional-design-questions.md` (Q1 a Q6).

```yaml
entities:
  - name: PositionCloseRequest
    owner: Bots
    description: Pedido da pessoa para vender as posições REAL de um bot parado. A situação do pedido não é guardada; é calculada dos itens e das ordens (BR1.9).
    attributes:
      - { name: requestId, type: uuid, required: true, unique: true }
      - { name: botId, type: uuid, required: true, references: Bot.botId }
      - { name: tenantId, type: uuid, required: true, constraints: "vem do contexto de autenticação" }
      - { name: userId, type: uuid, required: true, constraints: "vem do contexto de autenticação" }
      - { name: market, type: enum, required: true, allowed: [REAL], constraints: "PAPER nunca tem pedido (Q6)" }
      - { name: requestedAt, type: instant, required: true, constraints: "UTC, relógio injetável" }
      - { name: idempotencyKey, type: string, required: true, constraints: "Idempotency-Key do POST, pelo mecanismo comum do identity" }
    constraints:
      - no máximo um pedido aberto por bot (BR1.3)
      - append-only; nunca é apagado enquanto o bot existe; some em cascata só com o rascunho apagado de verdade, que nunca tem pedido
    relationships:
      - { to: Bot, cardinality: "N:1", direction: "pedido pertence a um bot" }
      - { to: PositionCloseItem, cardinality: "1:N", direction: "pedido tem um item por mint" }

  - name: PositionCloseItem
    owner: RealExecution
    description: Uma posição (mint) incluída no pedido, com a quantidade lida na hora do pedido. Guarda só o que nenhuma ordem guarda (a espera por outra venda do mesmo mint, Q5).
    attributes:
      - { name: requestId, type: uuid, required: true, references: PositionCloseRequest.requestId }
      - { name: mint, type: string, required: true }
      - { name: plannedBaseUnits, type: long, required: true, min: 1, constraints: "quantidade disponível do bot no pedido (BR1.5)" }
      - { name: waitStartedAt, type: instant, required: false, constraints: "primeira vez em que a ordem não pôde ser criada (BR1.7)" }
      - { name: lastWaitReason, type: enum, required: false, allowed: [OTHER_SALE_IN_PROGRESS, BOT_ORDER_IN_PROGRESS, REAL_DISABLED, EXIT_GUARD_WAIT, POSITIONS_UNAVAILABLE] }
      - { name: endedAt, type: instant, required: false, constraints: "item encerrado sem ordem (BR1.6, BR1.7); nunca ganha ordem depois" }
      - { name: endReason, type: enum, required: false, allowed: [NOTHING_TO_SELL, OTHER_SALE_IN_PROGRESS, BOT_ORDER_IN_PROGRESS, REAL_DISABLED, EXIT_GUARD_WAIT, POSITIONS_UNAVAILABLE], constraints: "obrigatório com endedAt; NOTHING_TO_SELL conta como vendida" }
    constraints:
      - "chave (requestId, mint)"
      - no máximo uma ordem por item (a chave de idempotência é requestId + ':' + mint)
    relationships:
      - { to: RealOrder, cardinality: "1:0..1", direction: "item gera no máximo uma ordem de venda" }

  - name: RealOrder
    owner: RealExecution
    description: Ordem REAL existente. A U4 acrescenta a origem CLOSE_REQUEST.
    attributes:
      - { name: origin, type: enum, required: true, allowed: [BOT, USER_LIQUIDATION, CLOSE_REQUEST] }
      - { name: closeRequestId, type: uuid, required: false, constraints: "obrigatório e só permitido com origin CLOSE_REQUEST" }
      - { name: botId, type: uuid, required: false, constraints: "obrigatório com BOT e CLOSE_REQUEST; ausente em USER_LIQUIDATION" }
      - { name: side, type: enum, allowed: [BUY, SELL], constraints: "CLOSE_REQUEST só SELL" }
      - { name: idempotencyKey, type: string, unique: true, constraints: "CLOSE_REQUEST: requestId + ':' + mint" }
      - { name: state, type: enum, allowed: [PROPOSED, QUOTED, SIGNED, SENT, CONFIRMED, FAILED, AMBIGUOUS, CANCELLED] }
      - { name: failureCode, type: enum, required: false, constraints: "RealFailureCode atual, sem código novo (NO_ROUTE, SIGNING_REFUSED, PAUSED, LIQUIDATION, MODE_LOWERED, SIGNING_DEADLINE_EXPIRED, USER_REJECTED e os demais)" }
    constraints:
      - "a origem nova toca: OrderOrigin, OrderIntent, a restrição de origem de real_order (com bot_id, close_request_id e SELL), a restrição de origem de real_risk_evaluation (migração 0018) e as leituras do pnl que comparam a origem como texto"
    relationships:
      - { to: PositionCloseItem, cardinality: "0..1:1" }

  - name: BotRealHolding
    owner: Pnl (leitura existente pnl.api.RealBotHoldings, lida pelo bots e oferecida ao realexecution por realexecution.api.CloseQuantitySource, implementada no bots)
    description: Leitura calculada (não é tabela) da posição REAL atribuída a um bot num mint, pela atribuição por ordem e pela repartição das vendas sem bot (Q2).
    attributes:
      - { name: mint, type: string, required: true }
      - { name: ownTokenBaseUnits, type: long, required: true, min: 0 }
      - { name: openSellBaseUnits, type: long, required: true, min: 0 }
      - { name: availableTokenBaseUnits, type: long, required: true, constraints: "max(0, own - openSells)" }
    constraints:
      - posição aberta = ownTokenBaseUnits >= 1 (BR2.2)
      - a leitura devolve Available(lista) ou Unavailable(motivo); nunca uma lista vazia no lugar de uma falha

  - name: CloseRequestView
    owner: Bots
    description: Visão calculada do pedido devolvida pela API (contrato CloseRequest).
    attributes:
      - { name: requestId, type: uuid }
      - { name: status, type: enum, allowed: [OPEN, COMPLETED, PARTIALLY_FAILED] }
      - { name: positions, type: list, constraints: "mint, status (CLOSING, CLOSED, FAILED, NO_ROUTE) e failureReason" }
```

## Resumo

- **PositionCloseRequest** (dono `bots`): o pedido da pessoa. Só REAL, um aberto por bot e sem situação guardada.
- **PositionCloseItem** (dono `realexecution`): um por mint, com a quantidade planejada. Guarda a espera e o fim do item quando ele termina sem ordem.
- **RealOrder**: ganha a origem `CLOSE_REQUEST`, com o bot e o pedido. A chave de idempotência é `requestId:mint`, e cada item gera no máximo uma ordem. A lista dos pontos que a origem nova toca está na restrição da entidade.
- **BotRealHolding**: a leitura que o P&L REAL já usa. O `bots` a lê também na API e a oferece ao `realexecution` por uma interface, sem ciclo. Ela decide o que vender e se o bot pode ser excluído.
- **CloseRequestView**: a situação do pedido e de cada posição, calculada dos itens e das ordens.
