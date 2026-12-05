# Requisitos de confiabilidade — U4 `u4-real-close-delete`

- **NFR4.13 — Todo pedido termina.** Todo item chega a um fim em no máximo 10 minutos de espera, mais o tempo da ordem no caminho atual (BR1.7, BR1.9). Teste escrito antes do código para cada motivo de espera, com o relógio injetável:
  - outra venda;
  - ordem do bot;
  - REAL desligado, ou a flag `memetrade.real.close-requests.enabled` desligada com o pedido já aberto (as duas esperam com o motivo `REAL_DISABLED`; no rolling, uma instância pode ter o encerramento desligado e outra ligado, e o item só ganha ordem na instância com as duas flags ligadas);
  - guard `WAIT`;
  - leitura indisponível.
- **NFR4.14 — Reinício e várias instâncias.** O job é seguro em mais de uma instância e depois de um reinício:
  - a chave `requestId:mint` impede a segunda ordem;
  - o item é tratado sob trava de linha, com `SKIP LOCKED`;
  - a auditoria de fim do pedido sai uma vez só.

  Teste: duas passagens simultâneas do job sobre o mesmo pedido.
- **NFR4.15 — Falhas externas.** As falhas de RPC, da Jupiter e do TxSigner seguem as repetições atuais da ordem, com a mesma chave. Quando falta rota, a ordem vira `NO_ROUTE`. A falha nunca deixa a posição sem situação.
- **NFR4.16 — Exclusão sob disputa.** Exclusão, pedido, ativação e edição sobre o mesmo bot terminam com um único vencedor, pela trava do bot e pela versão. Teste com `CyclicBarrier`, duas threads e duas conexões:
  - exclusão contra pedido;
  - exclusão contra ativação;
  - exclusão contra uma compra `BOT` que confirma depois da leitura das posições (BR4.1, `ORDER_IN_PROGRESS`).
- **NFR10.1 — Migração.** A migração da U4 só expande:
  - tabelas novas do pedido e dos itens;
  - coluna `close_request_id` na tabela de ordens REAL, sem chave estrangeira entre módulos, porque o expurgo atual de `real_order` continua valendo;
  - as restrições que mudam para aceitar `CLOSE_REQUEST`:
    - `real_order_origin_ck`;
    - `real_order_origin_shape_ck`: `CLOSE_REQUEST` exige `bot_id` e `close_request_id`, não aceita `liquidation_id` e vale só para o lado `SELL`;
    - `real_risk_evaluation_origin_ck` e `real_risk_evaluation_bot_ck`.

  Ela não remove coluna e tem rollback em cada changeset. Em produção, a migração não é revertida.
- **NFR10.2 — Compatibilidade no rolling e no rollback (BR1.11)** [Q1]:
  - a flag `memetrade.real.close-requests.enabled` é desligada por padrão; com ela desligada, o pedido responde 409 `REAL_DISABLED` e o job não cria ordem;
  - a U4 é implantada com a flag desligada, e a flag é ligada numa implantação separada e auditada, depois que toda instância roda a imagem da U4;
  - depois da primeira ordem `CLOSE_REQUEST`, o rollback só volta até a primeira imagem da U4, nunca para uma anterior;
  - o runbook traz a consulta só de leitura que diz se já existe ordem com essa origem.

  Teste: com a flag desligada, nenhum caminho cria ordem `CLOSE_REQUEST`.

## Sources

- **Perguntas:** `nfr-requirements-questions.md` (Q1).
- **Desenho funcional:** `functional-design/rules.md` (BR1.6 a BR1.9, BR1.11, BR4.1).
- **Requisitos:** `inception/requirements-analysis/requirements.md` (NFR10).
- **Regras do time:** `team.md`, Deployment (rollback, Flags e expand-contract).

## Assumptions & Open Questions

None.
