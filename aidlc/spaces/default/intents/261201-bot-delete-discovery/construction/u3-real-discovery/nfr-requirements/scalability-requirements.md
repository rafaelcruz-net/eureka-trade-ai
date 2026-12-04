# Requisitos de escalabilidade — U3 `u3-real-discovery`

A U3 não muda a quantidade de bots nem de ciclos. O que cresce é a lista de bloqueio, mantida à mão pelo administrador, e a tabela dos aceites, que ganha uma linha por gravação aceita.

| ID | Requisito | Critério de aceite mensurável |
|---|---|---|
| NFR4.8 | A leitura do ciclo de um bot REAL em descoberta suporta uma lista de bloqueio de até 1.000 mints dentro do prazo de 1 s. Acima disso a leitura continua correta, e o caso é tratado como capacidade a rever [Q2]. | O teste da NFR4.7. Com 1.001 mints, um teste aceita dois resultados: a seleção sem nenhum bloqueado, ou `LISTING_UNAVAILABLE` (ou `BLOCKLIST_UNAVAILABLE`) sem compra. Nunca aceita um candidato bloqueado. |
| NFR4.9 | A tabela dos aceites cresce no máximo uma linha por gravação aceita, e a consulta da BR1.9 (existe algum aceite do bot) usa um índice pelo bot. | O `EXPLAIN` da consulta, numa semente de 10.000 aceites, mostra o uso do índice e nenhum `Seq Scan`. O resultado fica registrado no IT. |
| NFR4.10 | O cenário `real` mede a mesma escala do beta: 21 carteiras, 3 bots REAL por carteira, um deles em descoberta. | O relatório do cenário mostra a quantidade de bots em descoberta e o tamanho da lista semeada [Q1]. |

## Sources

- `nfr-requirements-questions.md`, Q1 e Q2 [Q1] [Q2].
- `construction/u3-real-discovery/functional-design/rules.md`: BR1.3, BR1.9, BR2.1 e BR2.2.
- `aidlc/spaces/default/memory/team.md`: Deployment (até 20 convidados no beta).

## Assumptions & Open Questions

1. [assumption] Mais de 1.000 mints bloqueados não é esperado no beta, porque cada bloqueio é uma ação manual do administrador com motivo.
