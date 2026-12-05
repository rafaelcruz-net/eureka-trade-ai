# Desenho de confiabilidade — U4 `u4-real-close-delete`

## RD-1 — Todo item termina

O job `CloseRequestJob` (`realexecution`) trata cada item sem ordem e sem fim. O motivo da espera fica em `last_wait_reason`, e a primeira espera em `wait_started_at`, com o relógio injetável.

- **Fim por espera.** Quando `now - wait_started_at >= 10 min`, o job grava `ended_at` e `end_reason` com o último motivo.
- **Nada a vender.** Quantidade zero ou `NOTHING_TO_SELL` do guard grava `end_reason = NOTHING_TO_SELL` na hora.
- **Item terminado.** Nunca ganha ordem, porque a criação da ordem confere `ended_at IS NULL` sob a trava da linha.

Testes escritos antes do código, um por motivo, com o relógio avançando 10 minutos. (NFR4.13)

## RD-2 — Job seguro em várias instâncias

- **Passagem e concessão.** A cada 5 s, o job escolhe até 50 itens abertos, sem ordem e sem fim, do pedido mais antigo para o mais novo. Nenhuma transação fica aberta entre os passos. Cada item segue esta sequência:
  1. **Concessão.** Numa transação curta, `UPDATE real_close_item SET lease_owner = :instancia, lease_until = now + 30 s WHERE ... AND ended_at IS NULL AND (lease_until IS NULL OR lease_until < now) RETURNING`. Se nenhuma linha volta, outra instância tem o item, e o job pula.
  2. **Leitura.** Fora de qualquer transação, o job confere o dono, relê a quantidade por `CloseQuantitySource.available` e consulta o `PositionExitGuard`. O `RealBotHoldingsReader` recusa ser chamado dentro de transação, e aqui ele nunca é.
  3. **Criação.** Numa transação curta, o job trava a linha do item com `FOR UPDATE` e confere `ended_at IS NULL` e `lease_owner = :instancia`. Então faz uma de duas coisas:
     - cria a ordem com `ON CONFLICT DO NOTHING`;
     - grava a espera ou o fim.

     Por último limpa a concessão.

  Uma concessão vencida, como a de uma instância que caiu, é retomada por outra instância depois de 30 s. A chave `requestId:mint` impede a segunda ordem mesmo assim.
- **Coluna nova.** A concessão ocupa as colunas `lease_owner` e `lease_until` do item (RD-5).
- **Testes.**
  - Um `CloseQuantitySource` falso falha se encontrar transação ativa. Com ele, o job roda com duas instâncias sobre o mesmo pedido, e a leitura nunca acontece dentro de transação.
  - Uma concessão vencida é retomada.
- **Fim do pedido.** O job grava um recibo em `real_close_outcome (request_id PK, result, finished_at)` com `ON CONFLICT DO NOTHING`. O evento `REAL_CLOSE_FINISHED` e a métrica do NFR5.1 só saem quando a linha é inserida, então saem uma vez.
- **O recibo não decide nada.** Ele não é a fonte da situação, que continua calculada (BR1.9). Ele só evita a auditoria repetida.

Teste: duas passagens simultâneas sobre o mesmo pedido criam uma ordem por item e um único evento de fim. (NFR4.14)

## RD-3 — Falhas externas

- **Repetição.** A ordem `CLOSE_REQUEST` passa pelo mesmo `OrderDriver`: as repetições de RPC e da Jupiter usam a mesma chave, `NO_ROUTE` leva a `FAILED`, e `AMBIGUOUS` segue a resolução atual.
- **Fim do item.** O job não repete uma ordem `FAILED` nem `CANCELLED`. A chave `requestId:mint` faz o job reencontrar a mesma ordem, e o item termina com a situação dela:
  - `CANCELLED` com `LIQUIDATION` ou `MODE_LOWERED` (SD-3) leva a posição a `FAILED`, com esse código como motivo;
  - "Tentar de novo" abre um pedido novo.

  Testes: a posição termina `FAILED` depois do cancelamento pela liquidação e depois do rebaixamento do modo. (NFR4.15)
- **Lista fechada dos motivos.**
  - `end_reason` aceita `NOTHING_TO_SELL`, `OTHER_SALE_IN_PROGRESS`, `BOT_ORDER_IN_PROGRESS`, `REAL_DISABLED`, `EXIT_GUARD_WAIT` e `POSITIONS_UNAVAILABLE`. O banco confere a lista com `CHECK`.
  - A etiqueta `reason` das métricas aceita esses valores, todos os de `RealFailureCode` e `NONE`.

## RD-4 — Exclusão e pedido sob disputa

- **Exclusão de bot REAL `STOPPED` ou `VALIDATED`.**
  1. Lê a versão do bot.
  2. **Antes de ler as posições,** pergunta `RealExecutionPort.hasOrderInProgress(tenantId, botId)`. Se há ordem em `PROPOSED`..`SENT` ou `AMBIGUOUS`, recusa com `ORDER_IN_PROGRESS`.
  3. Lê as posições fora da transação.
  4. Abre a transação e trava o bot com `SELECT ... FOR UPDATE`.
  5. Pergunta de novo ao `realexecution`, com `MANDATORY`:
     - `PositionClose.hasOpen(tenantId, botId)`: há item aberto?
     - `hasOrderInProgress`: a ordem ainda está em andamento?
  6. Grava a marca com `WHERE version = :lida`.

  **Por que o intervalo fecha.** Com o bot `STOPPED` ou `VALIDATED`, nenhuma ordem nova do bot nasce depois do passo 2:
  - o `DecisionConsumer` descarta decisão de bot que não está `ACTIVE`;
  - a ordem `CLOSE_REQUEST` exige um pedido, e o pedido incrementa a versão;
  - a ativação também incrementa a versão.

  Uma compra que estava em andamento no passo 2 já foi recusada ali. Então nenhuma compra confirma entre a leitura das posições e a trava sem ser vista.
- **Pedido de encerramento.** Segue a mesma ordem:
  1. pergunta `hasOrderInProgress` antes de ler as posições;
  2. lê as posições;
  3. trava o bot e faz as duas perguntas de novo;
  4. incrementa a versão.
- **Ativação e edição.** Perguntam `hasOpen` sob a mesma trava (BR4.4).
- **Teste.** Usa `CyclicBarrier`, duas threads e duas conexões. Cada disputa termina com um único vencedor:
  - exclusão × pedido;
  - exclusão × ativação;
  - exclusão × compra `BOT` em andamento no começo (`ORDER_IN_PROGRESS`);
  - exclusão × compra `BOT` que confirma entre a primeira pergunta e a trava. Com a primeira pergunta, esse caso termina em `ORDER_IN_PROGRESS`; sem ela, o teste mostra a exclusão passando com posição aberta e falha;
  - os mesmos casos para o pedido de encerramento.

(NFR4.16)

## RD-5 — Migração `0034-real-close-request.sql`

Só expande, e cada changeset tem rollback:
1. **Tabela `bot_position_close_request`** (`bots`):
   - colunas `request_id` PK, `bot_id` (FK para `bot`, com cascata, no mesmo módulo), `tenant_id`, `user_id` e `requested_at`;
   - índice `(bot_id, requested_at desc)`;
   - append-only, com gatilhos `BEFORE UPDATE` e `BEFORE TRUNCATE`, `GRANT SELECT, INSERT` à aplicação e `REVOKE TRUNCATE`, no padrão da 0018.
2. **Tabela `real_close_item`** (`realexecution`):
   - chave `(request_id, mint)`, sem FK para o `bots`;
   - colunas `tenant_id`, `user_id`, `bot_id`, `planned_base_units > 0`, `wait_started_at`, `last_wait_reason`, `ended_at`, `end_reason`, `lease_owner` e `lease_until`;
   - `CHECK (ended_at IS NULL) = (end_reason IS NULL)`;
   - `CHECK` com a lista fechada de `end_reason` e de `last_wait_reason` (RD-3);
   - índice parcial `(bot_id) WHERE ended_at IS NULL`;
   - `GRANT SELECT, INSERT, UPDATE` à aplicação, porque as colunas de espera e de fim mudam.
3. **Tabela `real_close_outcome`** (RD-2), com `GRANT SELECT, INSERT`.
4. **Coluna `real_order.close_request_id uuid NULL`**, com índice parcial `WHERE close_request_id IS NOT NULL`. Não tem FK, porque o expurgo atual de `real_order` continua.
5. **Restrições trocadas.** Cada uma sai e volta no mesmo changeset, e as linhas antigas continuam válidas:

   ```text
   real_order_origin_ck            origin IN ('BOT','USER_LIQUIDATION','CLOSE_REQUEST')
   real_order_origin_shape_ck      (origin='BOT' AND bot_id IS NOT NULL AND liquidation_id IS NULL AND close_request_id IS NULL)
                                OR (origin='USER_LIQUIDATION' AND liquidation_id IS NOT NULL AND bot_id IS NULL
                                    AND close_request_id IS NULL AND side='SELL')
                                OR (origin='CLOSE_REQUEST' AND bot_id IS NOT NULL AND close_request_id IS NOT NULL
                                    AND liquidation_id IS NULL AND side='SELL')
   real_risk_evaluation_origin_ck  origin IN ('BOT','USER_LIQUIDATION','CLOSE_REQUEST')
   real_risk_evaluation_bot_ck     origin = 'USER_LIQUIDATION' OR (bot_id IS NOT NULL AND decision_id IS NOT NULL)
   ```

   A forma atual de cada restrição é lida da 0018 e da 0019 antes de escrever a troca. Os ramos de `BOT` e de `USER_LIQUIDATION` ficam iguais aos de hoje.

`Migration0034IT` confere:
- os changesets;
- a recusa de UPDATE no pedido;
- a forma de cada origem;
- uma ordem `CLOSE_REQUEST` sem `close_request_id` recusada.

As contagens dos testes de migração existentes sobem junto. (NFR10.1)

## RD-6 — Flag, rolling e piso de rollback

- **Flag.** `memetrade.real.close-requests.enabled` vem desligada no `application.yml` e na definição de tarefa do Terraform.
- **Ligar.** É uma implantação separada e auditada, feita depois que toda instância roda a imagem da U4.
- **Piso do rollback.** O runbook `docs/runbooks/real-close-request.md` traz a consulta só de leitura `select count(*) from real_order where origin = 'CLOSE_REQUEST'`. Com resultado maior que zero, o rollback só volta até a primeira imagem da U4.
- **Teste.** Com a flag desligada, o pedido responde 409 e o job não cria ordem.

(NFR10.2)

## Sources

- `nfr-requirements/reliability-requirements.md` (NFR4.13 a NFR4.16, NFR10.1, NFR10.2).
- `functional-design/rules.md` (BR1.6 a BR1.11, BR4.1, BR4.4).
- `nfr-design-questions.md` (Q1).
- Migrações `0018-real-risk.sql` e `0019-real-execution.sql`.

## Assumptions & Open Questions

None.
