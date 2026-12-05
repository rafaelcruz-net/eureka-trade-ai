# NFR Requirements U4 (u4-real-close-delete) — Perguntas

Contexto conferido no código e no desenho:

- **Origem nova nas ordens REAL.** A imagem anterior lê a origem como enum (`OrderOrigin.valueOf`), e as consultas do `pnl` a comparam como texto. Uma ordem `CLOSE_REQUEST` lida por uma imagem anterior pode falhar (BR1.11). As flags do REAL ficam nas definições de tarefa, e mudar uma flag é uma implantação auditada separada (`team.md`, Flags).
- **Leitura das posições do bot.** Hoje ela só roda no worker, com orçamento de 500 ms. A U4 a usa também na API, no pedido e na exclusão (BR2.1).
- **Vendas uma de cada vez.** O banco aceita uma ordem em andamento por bot (BR1.8). Cada item espera no máximo 10 minutos (BR1.7).
- **Implantação.** A U4 toca o REAL, então implantar na mainnet exige um run verde do `load-test` do mesmo SHA.

## Q1. [Confiabilidade] Como garantimos que nenhuma ordem `CLOSE_REQUEST` chega a uma imagem que não conhece a origem (BR1.11)?

A. Uma flag nova, `memetrade.real.close-requests.enabled`, desligada por padrão. Com ela desligada, o pedido responde 409 `REAL_DISABLED` e o job não cria ordem. A U4 entra com a flag desligada. Ela é ligada numa implantação separada, depois que toda instância roda a imagem da U4. Depois que existir alguma ordem `CLOSE_REQUEST`, o rollback só volta até a primeira imagem da U4, nunca para uma anterior. O runbook registra isso e a consulta que diz se já existe ordem com essa origem.
B. Sem flag: confiar na ordem da implantação rolling e aceitar o risco de leitura falha por alguns minutos.
X. Other (please specify)

[Answer]: A

## Q2. [Desempenho] Quais metas valem para o pedido, a exclusão e o encerramento inteiro?

A. Metas medidas em teste de integração e na carga, sem portão de tempo, como nas outras Units:
- p95 do `POST` do pedido e do `DELETE` de bot REAL até 1 s, com a leitura das posições no orçamento de 1 s;
- um pedido com 10 tokens, sem espera, termina em até 15 minutos no validador local.

O portão continua sendo o run verde do `load-test` `real` do mesmo SHA.
B. Portão de tempo nos testes de integração (o teste falha acima de 1 s).
X. Other (please specify)

[Answer]: A

## Q3. [Observabilidade] O que a U4 publica e alerta?

A. Contadores novos:
- pedidos de encerramento por resultado (`COMPLETED`, `PARTIALLY_FAILED`);
- posições encerradas por situação final (`CLOSED`, `NO_ROUTE`, `FAILED`), com o motivo;
- itens que terminaram por espera;
- recusas do pedido e da exclusão REAL por motivo;
- leituras de posições indisponíveis na API.

Nenhum alerta novo. As ordens `CLOSE_REQUEST` entram nos alertas atuais de ordem REAL ambígua e de divergência do ledger.
B. Além disso, um alerta quando um pedido fica `OPEN` por mais de 30 minutos.
X. Other (please specify)

[Answer]: A

## Q4. [Desempenho] Como o cenário de carga `real` cobre a U4?

A. No cenário `real`, o bot 3 de cada carteira é parado depois de comprar. Em seguida o cenário pede o encerramento e exclui o bot quando o pedido termina `COMPLETED`. O relatório traz o tempo de cada pedido e a contagem por situação final. O portão é: nenhum pedido preso em `OPEN` no fim do run, nenhuma segunda transação por chave e nenhuma diferença no ledger.
B. Sem carga nova: só os testes de integração.
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Resumo:

- **Q1.** A flag `memetrade.real.close-requests.enabled` fica desligada por padrão e é ligada numa implantação separada, depois que toda instância roda a U4. Depois da primeira ordem `CLOSE_REQUEST`, o rollback só volta até a primeira imagem da U4.
- **Q2.** As metas são medidas sem portão de tempo:
  - p95 de até 1 s no pedido e na exclusão REAL;
  - um pedido com 10 tokens termina em até 15 minutos no validador local.

  O portão é o `load-test` `real` verde do mesmo SHA.
- **Q3.** Entram contadores novos de pedidos, posições, esperas, recusas e leituras indisponíveis. Não entra alerta novo.
- **Q4.** No cenário `real`, o bot 3 de cada carteira é parado, encerrado e excluído. O portão é: nenhum pedido preso, nenhuma segunda transação por chave e nenhuma diferença no ledger.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
