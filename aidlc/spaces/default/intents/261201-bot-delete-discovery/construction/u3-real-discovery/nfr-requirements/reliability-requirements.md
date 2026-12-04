# Requisitos de confiabilidade — U3 `u3-real-discovery`

Toda falha na leitura da seleção de um bot REAL em descoberta faz o ciclo avaliar só as saídas. Nenhuma falha vira compra, e nenhuma falha impede uma saída.

| ID | Requisito | Critério de aceite mensurável |
|---|---|---|
| NFR4.11 | A falha ou o prazo da leitura da lista dá `BLOCKLIST_UNAVAILABLE`. A falha da consulta dos candidatos ou da contagem dá `LISTING_UNAVAILABLE`. A precedência segue a ordem filtro, lista e candidatos (BR2.4). Nenhuma falha chega à transação do ciclo nem a aborta. | Testes de integração com cada passo falhando, um de cada vez e os dois primeiros juntos, conferem o estado gravado, nenhuma ordem de compra e a avaliação das saídas feita. |
| NFR4.12 | Uma posição aberta em token bloqueado continua sendo avaliada para saída, em qualquer estado da leitura (BR2.3). | Um teste de integração com posição aberta num token bloqueado e a lista falhando mostra a avaliação de saída e a venda passando pela barreira. |
| NFR4.13 | A gravação do aceite e a do bot são atômicas: as duas acontecem ou nenhuma acontece. Um conflito de versão (409 `BOT_CONFLICT`) não deixa aceite (BR1.3). | Um teste de integração com duas edições concorrentes do mesmo bot, por `CyclicBarrier`, termina com um 200 e um 409 e exatamente um aceite novo. |
| NFR10.1 | A migração dos aceites e a do registro do ciclo seguem o expand-contract. As colunas e os valores novos são aditivos, com padrão. Nada é removido nem renomeado, e o código anterior continua funcionando com o banco novo. | Os testes de migração contam os changesets novos. Um teste confere que os registros de ciclo antigos ficam com `blocked_removed = 0`. |

## Sources

- `construction/u3-real-discovery/functional-design/rules.md`: BR1.3, BR2.3 e BR2.4.
- `construction/u3-real-discovery/functional-design/functional-spec.md`: seção 2 (estados da leitura) e seção 5 (migrações).
- `inception/requirements-analysis/requirements.md`: NFR10.
- `aidlc/spaces/default/memory/team.md`: Deployment (expand-contract).

## Assumptions & Open Questions

None.
