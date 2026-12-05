# NFR Design U4 (u4-real-close-delete) — Perguntas

Contexto:

- **Dono das tabelas.** O desenho funcional põe o pedido no `bots` e os itens no `realexecution`. A revisão apontou que uma chave estrangeira entre tabelas de módulos diferentes vai contra a regra de que um módulo não lê as tabelas do outro.
- **O que o pedido grava.** Na mesma transação, sob a trava do bot, o pedido grava três coisas: o pedido, os itens e a versão nova do bot (BR1.3).
- **Precedente.** O `bots` já chama interfaces de outros módulos dentro da própria transação. Exemplo da U3: a lista de bloqueio com `MANDATORY`.

## Q1. [Arquitetura] Como ficam o pedido e os itens no banco?

A. O pedido fica no `bots`, na tabela `bot_position_close_request`. Os itens ficam no `realexecution`, na tabela `real_close_item`, com o `requestId` e sem chave estrangeira para a tabela do `bots`. O `bots` grava o pedido e chama `realexecution.api.PositionClose.requestClose` com propagação `MANDATORY`, na mesma transação, então um rollback não deixa item sem pedido. A situação do pedido é lida só por `PositionClose.status`. O `bots` não lê a tabela dos itens, e o `realexecution` não lê a do pedido.
B. Pedido e itens ficam os dois no `realexecution`. O `bots` só guarda a versão nova do bot e pergunta ao `realexecution` se há pedido aberto.
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Resumo (Q1):
- O pedido fica no `bots` (`bot_position_close_request`).
- Os itens ficam no `realexecution` (`real_close_item`), sem chave estrangeira entre módulos.
- Os dois são gravados na mesma transação, pela interface do `realexecution` com `MANDATORY`.
- Cada módulo lê só a própria tabela.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
