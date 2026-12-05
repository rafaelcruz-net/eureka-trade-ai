# Especificação Funcional — U4 u4-real-close-delete

A U4 entrega duas coisas: o encerramento das posições de um bot REAL parado e a exclusão do bot REAL.

Histórias de `inception/user-stories/stories.md`:
- **US2.3, parte REAL:** o diálogo de recusa e o encerramento no modo REAL. A U2 já entregou a recusa, o diálogo e a parte PAPER.
- **US4.3:** excluir um bot REAL só quando é seguro.

Este documento é a fonte dos fluxos e das transições. Os dados estão em `entities.md`, e as decisões em `rules.md`.

## 1. O que muda em relação a hoje

### Antes

- **Tokens de um bot REAL parado:** ficam na carteira do bot. A única venda possível é "vender tudo e sacar", que vende a carteira inteira e atinge outros bots.
- **Bot REAL parado com ordem em andamento:** a parada não espera ordens em andamento (`BotCommandService.stop`).
- **Exclusão de bot REAL:** é recusada com `REAL_DELETE_NOT_AVAILABLE`, por decisão da U2.

### Depois

- **Encerramento:** a pessoa pede o encerramento só das posições daquele bot. Sai uma venda por token, limitada ao que é do bot, e todo pedido termina.
- **Exclusão:** quando não sobra posição nem ordem em andamento, o bot REAL pode ser excluído.

## 2. Dependências entre módulos

- **`bots` lê `pnl.api.RealBotHoldings`:** essa dependência já existe no ciclo do bot (`OwnHoldingsStep`). A leitura passa a existir também no processo da API (BR2.1).
- **`bots` chama `realexecution.api.PositionClose`:** para gravar os itens e ler a situação do pedido.
- **`realexecution` declara `realexecution.api.CloseQuantitySource`:** o `bots` a implementa com a mesma leitura. Assim o `realexecution` relê a quantidade do bot sem importar o `pnl`.
- **`pnl` continua dependendo do `realexecution.api`,** como hoje. Não surge ciclo novo.
- **Dono do bot:** é conferido pelo `bots.api.RealBotOwnership`, já existente (ADR-004).

## 3. Fluxos

### F1 — Pedir o encerramento (API)

1. `POST /api/v1/bots/{botId}/position-close-requests` com `Idempotency-Key`. O tenant e a pessoa vêm do token.
2. Se a chave já foi usada, a resposta gravada volta sem efeito novo (BR1.4).
3. Bot inexistente, de outra conta ou excluído responde 404. Outra conta é auditada como `TENANT_MISMATCH` (BR1.1).
4. Com `memetrade.real.enabled` desligado, a resposta é 409 `REAL_DISABLED`, com a orientação de usar o saque (BR1.2).
5. Bot PAPER, ou fora de `STOPPED`, responde 409 `BOT_STATE_FORBIDS_CLOSE` (BR1.1).
6. A versão do bot é guardada, e as posições são lidas fora da transação (BR2.1):
   - leitura que falha: 503 `POSITIONS_UNAVAILABLE`;
   - posição em venda ou ordem do bot em andamento: 409 `ORDER_IN_PROGRESS`;
   - nenhuma posição aberta: 409 `NO_OPEN_POSITIONS` (BR1.5).
7. Numa transação, sob a trava do bot:
   - o estado é conferido de novo;
   - um pedido já aberto dá 409 `CLOSE_REQUEST_ALREADY_OPEN` (BR1.3);
   - ordem REAL do bot em andamento dá 409 `ORDER_IN_PROGRESS`;
   - a versão é comparada com a guardada, e diferença dá 409 `BOT_CONFLICT`.

   Passando as conferências, a mesma transação:
   - grava o pedido e um item por mint, com a quantidade disponível;
   - incrementa a versão do bot (BR1.3);
   - grava a auditoria `REAL_CLOSE_REQUESTED`.
8. A resposta é 202 com o `CloseRequest`, com todas as posições em `CLOSING`.
9. As recusas 409 vão ao executor de recusas depois do rollback (BR4.3).

### F2 — Vender (worker, job de encerramento)

1. A cada passagem, o job pega os pedidos que ainda têm posição em `CLOSING`.
2. Os itens são tratados em ordem crescente de mint (BR1.8). Um item com ordem em andamento segue o caminho atual da ordem.
3. Para um item sem ordem e sem fim, o job verifica, nesta ordem:
   1. Com `memetrade.real.enabled` desligado, o item espera com `REAL_DISABLED` (BR1.7).
   2. A quantidade do bot no mint é relida por `CloseQuantitySource`. Se a leitura falha, o item espera com `POSITIONS_UNAVAILABLE`.
   3. A quantidade é `min(planejada, disponível do bot)`. Com 0, o item termina com `NOTHING_TO_SELL` e conta como vendido (BR1.6).
   4. O `PositionExitGuard` decide: `WAIT` faz o item esperar com `EXIT_GUARD_WAIT`, e `NOTHING_TO_SELL` o encerra como vendido.
   5. O job tenta criar a ordem `SELL` com origem `CLOSE_REQUEST`, a chave `requestId:mint` e a quantidade calculada. Se a ordem não pode ser criada, o item espera:
      - com `OTHER_SALE_IN_PROGRESS`, quando há outra venda do mesmo token da pessoa;
      - com `BOT_ORDER_IN_PROGRESS`, quando há outra ordem do bot.
4. O item que espera grava `waitStartedAt` na primeira vez e o motivo de cada passagem. Depois de 10 minutos sem ordem, ele termina com o último motivo e aparece como `FAILED` (BR1.7).
5. A ordem criada segue o caminho atual: cotação, barreira, assinatura e envio. A barreira e a conferência antes do envio tratam `CLOSE_REQUEST` como a liquidação, sem o kill switch e sem exigir a liberação (BR3.1). A assinatura segue o modo de operação da carteira (BR3.4).
6. Erros de RPC e da Jupiter repetem com a mesma chave. A Jupiter sem rota leva a ordem a `FAILED`/`NO_ROUTE`.
7. Os cancelamentos em massa seguem a BR3.2:

   | Caminho | O que acontece com a venda `CLOSE_REQUEST` |
   |---|---|
   | Kill switch (no acionamento e no job de cada minuto) | É poupada. |
   | Revogação da liberação | É poupada. |
   | "Vender tudo e sacar" | É cancelada, com `LIQUIDATION`. |
   | Rebaixamento do modo da carteira | É cancelada, com `MODE_LOWERED`. |

8. A venda confirmada é lançada no ledger REAL como hoje. O P&L atribui a venda ao bot pela ordem, que leva o `botId`.
9. Quando não sobra posição em `CLOSING`, o pedido termina como `COMPLETED` ou `PARTIALLY_FAILED` (BR1.9). O job grava a auditoria `REAL_CLOSE_FINISHED` uma vez por pedido.

### F3 — Acompanhar o pedido (API e tela)

1. `GET /api/v1/bots/{botId}/position-close-requests/{requestId}` devolve a situação calculada (BR1.9). O `failureReason` traz o código da ordem ou o motivo do item, sem tradução.
2. Outra conta, ou um pedido de outro bot, responde 404.
3. A tela M6 REAL consulta enquanto o pedido está `OPEN` e para quando ele termina (BR5.2).

### F4 — Excluir um bot REAL (API)

1. `DELETE /api/v1/bots/{botId}` segue a U2: chave de idempotência, 404 de outra conta, bot já excluído e rascunho apagado.
2. Bot REAL em `ACTIVE`, `PAUSED` ou `CLOSING_PENDING` recebe 409 `BOT_DELETE_NOT_ALLOWED`, com o motivo da U2: `STATE_ACTIVE`, `STATE_PAUSED` ou `STATE_CLOSING_PENDING` (BR4.1).
3. Bot REAL em `STOPPED` ou `VALIDATED`: a versão é guardada e as posições são lidas fora da transação.
   - Leitura que falha: 503 `POSITIONS_UNAVAILABLE`.
   - Posição aberta (BR2.2): 409 com `OPEN_POSITION`.
4. Na transação da marca, sob a trava do bot:
   - pedido `OPEN`: 409 com `CLOSE_PENDING`;
   - ordem REAL do bot em `PROPOSED`, `QUOTED`, `SIGNED`, `SENT` ou `AMBIGUOUS`: 409 com `ORDER_IN_PROGRESS`;
   - versão mudada (por ativar, editar ou um pedido novo, que incrementa a versão): 409 `BOT_CONFLICT`;
   - sem nenhum desses: a marca de exclusão é gravada como na U2.
5. A janela de desfazer da U2 vale igual. O ledger REAL não muda (BR4.5).
6. O rascunho REAL sem limites e sem ordem é apagado de verdade, como na U2.

### F5 — Diálogo de exclusão e caminho para encerrar (tela M5, bot REAL)

| Motivo da recusa | O que o diálogo mostra |
|---|---|
| `STATE_ACTIVE`, `STATE_PAUSED`, `STATE_CLOSING_PENDING` | O texto da U2: pare o bot antes de excluir. |
| `OPEN_POSITION` | "Este bot ainda tem tokens. Encerre as posições antes de excluir.", com o botão "Encerrar posições", que abre a M6 REAL. |
| `CLOSE_PENDING` | "As posições deste bot estão sendo vendidas.", com "Ver encerramento". |
| `ORDER_IN_PROGRESS` | "O bot ainda tem uma ordem em andamento. Tente em alguns minutos." |

Depois de um pedido `COMPLETED`, a M6 oferece "Excluir bot", que volta ao diálogo M5.

### F6 — Tela de encerramento REAL (M6 REAL)

1. **Antes de pedir.** A tela lista cada token com a quantidade disponível do bot, em unidades do token. O aviso diz: "As vendas saem da carteira do bot e o SOL fica nela. Cada venda tem saída mínima pela cotação." O botão é "Encerrar posições".
2. **Depois de pedir.** Cada token ganha uma linha com a situação: "Vendendo", "Vendida", "Sem rota de venda" ou "Falhou". O motivo aparece em texto, pela tradução do `failureReason` feita na tela.
3. Com `PARTIALLY_FAILED`, aparece "Tentar de novo", que faz um POST novo com chave nova (BR1.10).
4. Com `REAL_DISABLED`, a tela mostra: "O modo real está desligado. Use o saque para retirar o SOL."
5. Em 360 px, a tabela rola dentro de `TableScroll`, e a página nunca rola para o lado.

## 4. Estados

### Pedido (calculado)

```mermaid
stateDiagram-v2
    [*] --> OPEN: POST aceito
    OPEN --> COMPLETED: todas as posições CLOSED
    OPEN --> PARTIALLY_FAILED: nenhuma CLOSING e alguma FAILED ou NO_ROUTE
    COMPLETED --> [*]
    PARTIALLY_FAILED --> [*]
```

Em texto:
- O pedido nasce `OPEN`.
- Fica `COMPLETED` quando todas as posições estão vendidas, ou quando não havia o que vender.
- Fica `PARTIALLY_FAILED` quando nenhuma posição segue em andamento e pelo menos uma falhou ou ficou sem rota.
- Todo pedido termina, porque todo item termina (BR1.7). Nenhum pedido volta a `OPEN`; "Tentar de novo" cria outro pedido.

### Posição do pedido (calculada)

```mermaid
stateDiagram-v2
    [*] --> CLOSING
    CLOSING --> CLOSING: espera (outra venda, ordem do bot, REAL desligado, guard WAIT, leitura indisponível) por até 10 min
    CLOSING --> CLOSED: ordem CONFIRMED, ou NOTHING_TO_SELL
    CLOSING --> NO_ROUTE: ordem FAILED com NO_ROUTE
    CLOSING --> FAILED: ordem FAILED com outro código, CANCELLED, ou espera acima de 10 min
```

Em texto:
- A posição começa `CLOSING` e pode esperar até 10 minutos.
- Vira `CLOSED` com a venda confirmada, ou quando não sobrou nada do bot para vender.
- Vira `NO_ROUTE` quando a Jupiter não tem rota.
- Vira `FAILED` em qualquer outra falha, no cancelamento ou quando a espera vence.
- Uma ordem `AMBIGUOUS` mantém a posição `CLOSING` até a resolução atual da ordem.

### Bot REAL

A U4 não cria estado novo. Os pedidos só existem com o bot em `STOPPED`. Enquanto há pedido `OPEN`, o bot recusa ativar, editar e excluir (BR4.4, BR4.1). A exclusão leva `STOPPED` ou `VALIDATED` à marca de exclusão da U2.

## 5. Diagrama de entidades (derivado de `entities.md`)

```mermaid
erDiagram
    BOT ||--o{ POSITION_CLOSE_REQUEST : "pede"
    POSITION_CLOSE_REQUEST ||--|{ POSITION_CLOSE_ITEM : "tem um por mint"
    POSITION_CLOSE_ITEM ||--o| REAL_ORDER : "gera no maximo uma"
    BOT ||--o{ REAL_ORDER : "atribui"
```

Em texto:
- Um bot tem vários pedidos ao longo do tempo.
- Cada pedido tem um item por mint.
- Cada item gera no máximo uma ordem REAL.
- A ordem guarda o bot, e é por ela que o P&L atribui a venda.

## 6. Resumo das regras (derivado de `rules.md`)

### Pedido

- Só bot REAL em `STOPPED`, da própria conta, com o REAL ligado.
- Um pedido aberto por bot, e gravar o pedido incrementa a versão do bot.
- O pedido é idempotente e é recusado com ordem em andamento.
- Uma ordem por mint, com a chave `requestId:mint`, limitada à posição do próprio bot.
- Todo item termina, com espera de até 10 minutos.
- As vendas saem uma de cada vez.
- A situação é calculada dos itens e das ordens.
- "Tentar de novo" cria um pedido novo.
- Nenhuma ordem `CLOSE_REQUEST` sai antes de toda instância conhecer a origem.

### Posições

- Vêm da leitura do P&L REAL, sem ciclo entre módulos.
- Uma posição está aberta com 1 unidade base ou mais.

### Travas

- A venda é tratada como a liquidação, sem o kill switch e sem a liberação.
- Cada caminho de cancelamento tem uma decisão explícita.
- A política do TxSigner não muda.
- A assinatura segue o modo da carteira.

### Exclusão

- Exige bot parado, sem posição, sem pedido aberto e sem ordem em andamento, conferido contra a versão do bot.
- A recusa da U2 sai.
- As recusas são auditadas.
- O ledger não muda.
- O bot excluído aparece no P&L REAL em SOL.

## 7. Mudanças de contrato

Todas as mudanças são aditivas, pela regra de propriedade do contrato.

### REST (`openapi-guest.yaml`)

**`POST /position-close-requests`**
- Passa a ser só para bot REAL.
- Códigos novos no 409: `REAL_DISABLED`, `NO_OPEN_POSITIONS` e `ORDER_IN_PROGRESS`.
- Resposta nova 503 `POSITIONS_UNAVAILABLE`.

**`DELETE /bots/{botId}`**
- Mantém os valores de `reason` da U2.
- Ganha os valores `CLOSE_PENDING` e `ORDER_IN_PROGRESS`, e o 503 `POSITIONS_UNAVAILABLE`.
- `REAL_DELETE_NOT_AVAILABLE` e o `reason` `REAL_NOT_AVAILABLE` ficam documentados como não mais devolvidos.

**`CloseRequest`** (como no C2)
- O `failureReason` traz o `RealFailureCode` da ordem, sem tradução.
- Ou traz o motivo do item: `OTHER_SALE_IN_PROGRESS`, `BOT_ORDER_IN_PROGRESS`, `REAL_DISABLED`, `EXIT_GUARD_WAIT` ou `POSITIONS_UNAVAILABLE`.

### Interfaces Java (C9)

- `realexecution.api.PositionClose`: `requestClose(tenantId, botId, requestId, items)` e `status(tenantId, botId, requestId)`.
- `realexecution.api.CloseQuantitySource`: `available(tenantId, botId, mint)`, que devolve `Available(baseUnits)` ou `Unavailable`. É implementada no `bots`.
- A leitura das posições do bot no pedido e na exclusão é a `pnl.api.RealBotHoldings`, chamada pelo `bots`.
- O `contract-summary.md` (C9) é atualizado com essas assinaturas.

### Origem `CLOSE_REQUEST`

A origem nova entra em:
- `OrderOrigin`;
- `OrderIntent`;
- a restrição da tabela `real_order`, que passa a exigir `bot_id`, `close_request_id` e `SELL`;
- a restrição de origem de `real_risk_evaluation`, da migração 0018;
- as leituras do `pnl` que comparam a origem como texto.

Nenhuma ordem `CLOSE_REQUEST` é criada antes de toda instância conhecer a origem (BR1.11). O mecanismo é decidido na NFR e na Infrastructure Design.

## Sources

**Inception**
- `inception/requirements-analysis/requirements.md`: FR6.4, FR6.5, FR6.6, FR6.10, FR8.1, FR8.3, NFR3 e NFR8.
- `inception/user-stories/stories.md`: US2.3 e US4.3.
- `inception/units-generation/unit-of-work.md`: U4.
- `inception/domain-design/components.md` e `decisions.md`: ADR-004.
- `inception/contract-design/contract-summary.md`: C2, C4 e C9.

**Perguntas e revisão**
- `functional-design-questions.md`: Q1 a Q6.
- A primeira revisão desta etapa.

**Código atual conferido**
- `RealBotHoldings` e `RealBotHoldingsReader`, chamados pelo `bots` em `OwnHoldingsStep`.
- `RealRiskPolicy` e `RealExecutionWalletService.recheckBeforeSend`.
- `RealKillSwitchService`, `ReleaseService`, `LiquidationService` e `RealModeService`.
- `OrderOrigin`, `OrderIntent` e `RealFailureCode`.
- As migrações `0018-real-risk.sql` e `0019-real-execution.sql`: uma ordem em andamento por bot, uma venda em andamento por pessoa e mint, e quantidade maior que zero.
- `BotDeletionPolicy`, `DeletionRefusal.Reason` e `BotCommandService.stop`.
- `JupiterClient`, `OrderDriver` e `PositionExitGuard`.
- `SwapPolicy` do TxSigner.

## Assumptions & Open Questions

1. [assumption] A Code Generation habilita o `RealBotHoldingsReader`, hoje `@ProcessRole(WORKER)`, também no processo da API, sem mudar o cálculo. A NFR Requirements fixa o orçamento de 1 s da leitura na API (BR2.1).
2. [assumption] A restrição de uma ordem em andamento por bot vale também para a origem `CLOSE_REQUEST`, por isso as vendas saem uma de cada vez (BR1.8). A NFR Requirements mede o tempo total de um pedido com vários tokens.
