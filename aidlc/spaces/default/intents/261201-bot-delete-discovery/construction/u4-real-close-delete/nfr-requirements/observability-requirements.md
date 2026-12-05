# Requisitos de observabilidade — U4 `u4-real-close-delete`

O padrão de nomes das métricas atuais continua valendo [Q3].

## Métricas

- **NFR5.1** `real_close_requests_total{result}`: conta os pedidos que terminam, com `result` = `COMPLETED` ou `PARTIALLY_FAILED`. Sai uma vez por pedido.
- **NFR5.2** `real_close_positions_total{status, reason}`: conta as posições que terminam.
  - `status` assume `CLOSED`, `NO_ROUTE` ou `FAILED`.
  - `reason` é o código da ordem ou o motivo do item, de uma lista fechada e pré-registrada.
  - As etiquetas nunca levam mint, bot, pessoa nem valor.
- **NFR5.3** Duas métricas novas:
  - `real_close_waits_expired_total{reason}`: itens que terminaram por espera vencida;
  - `real_close_holdings_unavailable_total{route}`: leituras de posições indisponíveis na API, por rota.
- **NFR5.4** As recusas do pedido e da exclusão REAL contam na métrica de recusas da U2, com as etiquetas `operation` (`CLOSE_REQUEST`, `DELETE`) e `reason`, todas pré-registradas.

## Logs

- **NFR5.5** Uma linha por pedido aceito e uma por pedido terminado, com `requestId`, `botId`, a quantidade de itens e o resultado.
  - Nunca entram nas linhas o endereço da carteira, o mint nem a quantidade.
  - Também nunca entram assinatura, chave ou segredo.

## Alertas

- **NFR5.6** Não entra alerta novo. As ordens `CLOSE_REQUEST` entram nos alertas atuais de ordem REAL ambígua e de divergência do ledger, porque são ordens REAL como as outras. Um teste confere que as consultas desses alertas não filtram pela origem.

## Sources

- **Perguntas:** `nfr-requirements-questions.md` (Q3).
- **Requisitos:** `inception/requirements-analysis/requirements.md` (NFR5).
- **Projeto:** `project.md`, que proíbe registrar em log segredo, assinatura e o endereço da carteira.

## Assumptions & Open Questions

None.
