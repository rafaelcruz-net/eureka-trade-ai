# Runbook — encerramento das posições e exclusão do bot REAL

Intent `261201-bot-delete-discovery`, Unit U4 (`u4-real-close-delete`). Fontes: `nfr-design/security-design.md` (SD-1 a SD-6), `nfr-design/reliability-design.md` (RD-1 a RD-6), `nfr-design/observability-design.md` (OD-1 a OD-3), `nfr-design/scalability-design.md` (SC-2), `infrastructure-design/infrastructure-specification.md` e `infrastructure-design/monitoring-design.md`.

Quem executa: o fundador, revisor único dos gates do REAL. Nada deste runbook usa devnet: a pré-produção é o ambiente local (`bash scripts/verify.sh`), a CI e o `load-test`.

## O que a Unit faz

- `POST /api/v1/bots/{botId}/position-close-requests` pede o encerramento das posições REAL de um bot **parado** (`STOPPED`). O pedido grava um item por token com a quantidade do próprio bot naquele momento e responde 202. Recusas: `409 BOT_STATE_FORBIDS_CLOSE`, `409 REAL_DISABLED` (o REAL ou o encerramento desligado: use o saque), `409 CLOSE_REQUEST_ALREADY_OPEN`, `409 ORDER_IN_PROGRESS`, `409 NO_OPEN_POSITIONS` e `503 POSITIONS_UNAVAILABLE`.
- O `CloseRequestJob` do worker roda a cada 5 s e cria **uma venda por token, uma de cada vez**, com a origem `CLOSE_REQUEST` e a chave `requestId:mint`. A venda passa pela barreira e pela conferência antes do envio como a liquidação: o kill switch e a falta da liberação **não** a param; `DIVERGENCE`, `RESTORE` e `RESTORE_CHECK_PENDING` param. A política do TxSigner não muda.
- Todo item termina: uma espera (outra venda do token, ordem do bot, REAL desligado, saída automática em cancelamento, leitura indisponível) dura no máximo 10 minutos e termina com o motivo.
- `GET /api/v1/bots/{botId}/position-close-requests/{requestId}` mostra a situação calculada (`OPEN`, `COMPLETED`, `PARTIALLY_FAILED`).
- `DELETE /api/v1/bots/{botId}` passa a aceitar bot REAL parado ou validado **sem posição, sem pedido aberto e sem ordem em andamento** (`reason` novos: `CLOSE_PENDING`, `ORDER_IN_PROGRESS`). A exclusão só grava a marca; o ledger REAL não muda.
- Flag nova: `memetrade.real.close-requests.enabled` (variável `MEMETRADE_REAL_CLOSE_REQUESTS_ENABLED`, Terraform `real_close_requests_enabled`), **desligada por padrão** na API e no worker. Com ela ou o REAL (`memetrade.real.enabled`) desligado, o pedido responde 409 `REAL_DISABLED` e o job deixa os itens esperando.

## 1. Antes da primeira implantação da U4: o banco `db.t4g.small`

O pico de conexões no rolling passa a 118 a 130 (2 × 20 da API + 2 × 39 do worker, mais o TxSigner e os pools pequenos). O `db.t4g.micro` aceita algo como 80 a 110. Por isso o RDS `app` passa a `db.t4g.small` (`infra/terraform/modules/data/main.tf`), numa **implantação de infraestrutura separada e anterior**, antes dos convites:

1. Rodar o `plan` da conta `mainnet` e conferir que a única mudança do RDS é `instance_class` de `app` (`db.t4g.micro` para `db.t4g.small`); o banco do TxSigner continua `db.t4g.micro`.
2. Aplicar numa janela em que o fundador acompanha: o RDS reinicia (alguns minutos sem banco). O saque fica indisponível durante o reinício, como qualquer rota.
3. Conferir o limite novo, com o usuário mestre, pelo db-bootstrap ou pelo console do RDS:

   ```sql
   SHOW max_connections;
   ```

   O valor precisa ser **pelo menos 150**. Com menos, não implante a U4: abra um ajuste do grupo de parâmetros antes.
4. Rodar o smoke da implantação e a janela de observação de 10 minutos.

## 2. Implantação da U4 (flag desligada)

- A migração `0034-real-close-request.sql` roda antes das imagens, como sempre (só expansão: 3 tabelas, a coluna `real_order.close_request_id` e as quatro restrições de origem com `CLOSE_REQUEST`).
- A imagem nova sobe com o agendador do worker em 31 e o pool em 39 (`RuntimeSettingsGuard` aceita de 31 a 33 e pool a partir de 39). A imagem anterior aceita até 32, então o rolling passa.
- Com a flag desligada, nada muda para as pessoas: o pedido responde 409 `REAL_DISABLED` e nenhuma venda `CLOSE_REQUEST` é criada.
- Como a mudança toca o REAL, a implantação exige `ci` e `security` verdes e um run verde do `load-test` (cenário `real`) do mesmo SHA.

## 3. Ligar a flag: uma implantação separada

Só depois que **toda** instância da API e do worker roda a imagem da U4 (BR1.11: uma imagem anterior não conhece a origem nova).

1. No `tfvars` da conta `mainnet`, fora do repositório: `real_close_requests_enabled = true`.
2. Implantar pelo `deploy.yml`, sem nenhuma mudança de código junto (team.md "Flags").
3. Durante o rolling, a API e o worker trocam em momentos diferentes. Com a API ligada e o worker ainda desligado, o pedido é aceito e o item espera; se o worker não ligar em 10 minutos, o item termina `REAL_DISABLED` e a pessoa tenta de novo. Nenhuma venda sai fora das regras.

## 4. Primeiro uso: só a carteira do fundador, com teto baixo

Antes de qualquer convidado (project.md: o primeiro uso do REAL na mainnet é só a carteira do fundador, com teto baixo):

1. Com um bot REAL do fundador que comprou e foi parado, abrir o bot, tentar excluir e escolher "Encerrar posições".
2. Pedir o encerramento e acompanhar até "Vendida". Conferir no P&L REAL que a venda foi atribuída ao bot.
3. Excluir o bot e conferir que ele continua no P&L REAL com "Excluído", em SOL.
4. Conferir as métricas da seção 5 e o evento `REAL_CLOSE_FINISHED` do pedido na auditoria.

## 5. Leitura das métricas

Todas aparecem com zero desde a subida, com rótulos de listas fechadas (nunca bot, pessoa, mint ou quantidade). Não há alerta novo (OD-3): `RealExecutionAmbiguousOld` e `RealExecutionSigningRefused` não filtram a origem e já cobrem as vendas `CLOSE_REQUEST`.

| Métrica (Prometheus acrescenta `_total`) | Rótulos | Processo | O que indica |
|---|---|---|---|
| `real_close_requests` | `result` (`COMPLETED`, `PARTIALLY_FAILED`) | worker | pedidos que terminaram, contados uma vez pelo recibo `real_close_outcome` |
| `real_close_positions` | `status` (`CLOSED`, `NO_ROUTE`, `FAILED`), `reason` (código da venda, motivo do item, `NONE`) | worker | posições de pedidos terminados |
| `real_close_waits_expired` | `reason` | worker | esperas que chegaram a 10 minutos |
| `real_close_holdings_unavailable` | `route` (`CLOSE_REQUEST`, `DELETE`, `JOB`) | api e worker | leituras das posições do bot que falharam |
| `bot_deletion_refusals` | `reason` (agora com `CLOSE_PENDING`, `ORDER_IN_PROGRESS` e os códigos do pedido), `operation` (agora com `CLOSE_REQUEST`) | api | recusas da exclusão e do pedido |

Leitura rápida:

- `real_close_waits_expired{reason="REAL_DISABLED"}` subindo depois de ligar a flag: o worker ainda não recebeu a flag (seção 3) ou o REAL está desligado no worker.
- `real_close_waits_expired{reason="OTHER_SALE_IN_PROGRESS"}`: outro bot da pessoa ou a liquidação vendia o mesmo token por 10 minutos.
- `real_close_holdings_unavailable{route="CLOSE_REQUEST"}` ou `{route="DELETE"}` frequente: a leitura das posições passa do orçamento de 1 s da API; olhe o pool da API e o P&L REAL.
- Logs úteis (só ids, contagens e motivos): `Real close request accepted botId=... items=...`, `Real close request finished requestId=... result=... closed=... failed=... noRoute=...` e o `WARN` `Real close item wait expired requestId=... reason=...`.

## 6. Parar as vendas numa emergência

**O kill switch não para uma venda de encerramento** (BR3.2): ele cancela as ordens dos bots, mas poupa as vendas `CLOSE_REQUEST`. Para parar as vendas:

1. Desligar `real_close_requests_enabled` **e** o REAL (`memetrade.real.enabled`) no `tfvars` e implantar pelo `deploy.yml`. É uma implantação completa, com rolling e janela de observação: **espere de 10 a 15 minutos** até valer em todas as instâncias.
2. Enquanto a implantação corre:
   - o saque continua disponível para todos;
   - o fundador pode acionar o kill switch, que para as compras e vendas dos bots, mas não o encerramento;
   - uma venda de encerramento que já saiu termina pelo caminho atual da ordem (confirmação ou `AMBIGUOUS`).
3. Depois, com o REAL desligado, os itens sem venda esperam e terminam `REAL_DISABLED` em 10 minutos; nenhuma venda nova é criada.
4. Se a venda for desfeita por "Vender tudo e sacar" ou pelo rebaixamento do modo, ela é cancelada (`LIQUIDATION` ou `MODE_LOWERED`) e a posição aparece "Falhou".

## 7. Rollback

Ordem: primeiro desligue a flag e o REAL (seção 6) ou acione o kill switch; depois volte as imagens. A migração `0034` **não** é revertida em produção, e o saque continua disponível o tempo todo.

### Piso do rollback

Antes de voltar para uma imagem **anterior à U4**, rode as três consultas só de leitura (usuário de leitura do db-bootstrap ou o mestre):

```sql
select count(*) from real_order where origin = 'CLOSE_REQUEST';
select count(*) from bot_position_close_request;
select count(*) from real_close_item where ended_at is null;
```

- As três em zero: pode voltar a qualquer imagem anterior.
- Qualquer uma acima de zero: volte **só até a primeira imagem da U4**. Uma imagem anterior não conhece a origem `CLOSE_REQUEST` nem as tabelas novas e pode falhar ao ler essas linhas.

### Ensaio do rollback (na carteira do fundador, com a flag ligada)

Entra no ensaio do kill switch e do saque com SOL real, antes de qualquer convidado no REAL:

1. Encerrar as posições de um bot REAL parado do fundador.
2. Desligar a flag (`real_close_requests_enabled = false`) numa implantação.
3. Conferir que o item sem venda espera e termina `REAL_DISABLED` em até 10 minutos (`real_close_waits_expired{reason="REAL_DISABLED"}`).
4. Ligar a flag de novo e pedir o encerramento outra vez ("Tentar de novo" cria um pedido novo só com o que sobrou).
5. Registrar as três consultas do piso antes e depois.

## 8. Perguntas frequentes

- **A pessoa pediu e o pedido ficou `OPEN` muito tempo.** Todo item termina em no máximo 10 minutos de espera; uma venda `AMBIGUOUS` mantém a posição "Vendendo" até a resolução atual da ordem (runbook `real-execution.md`). Confira `real_orders_ambiguous_open`.
- **"Tentar de novo" não aparece.** Ele só aparece com o pedido `PARTIALLY_FAILED`. Com `COMPLETED`, a tela oferece "Excluir bot".
- **A exclusão responde `ORDER_IN_PROGRESS`.** O bot tem uma ordem REAL em `PROPOSED`, `QUOTED`, `SIGNED`, `SENT` ou `AMBIGUOUS`. Espere ela terminar.
- **A exclusão responde `OPEN_POSITION` depois de um encerramento `PARTIALLY_FAILED`.** Sobrou token do bot; peça o encerramento de novo ou use "Vender tudo e sacar" (que vende a carteira inteira).
