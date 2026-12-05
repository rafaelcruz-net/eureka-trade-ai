# Requisitos de escalabilidade — U4 `u4-real-close-delete`

- **NFR4.9 — Teto do beta.** O alvo é o teto do beta: até 20 pessoas, cada uma com poucos bots REAL. No pior caso, todos os bots REAL parados pedem o encerramento na mesma hora. O cenário `real`, com 21 carteiras e um encerramento por carteira, é a medida de referência. Acima de 20 pessoas no REAL, a capacidade é medida de novo antes, como manda a regra do beta.
- **NFR4.10 — Volume por pedido.** Um pedido tem no máximo um item por mint que o bot possui. Sem limite artificial, o caso de referência é de 10 tokens (NFR4.4).
- **NFR4.11 — Crescimento das tabelas.** As tabelas do pedido e dos itens crescem uma linha por pedido e uma por mint, sem expurgo. No teto do beta, ficam abaixo de 1 MB por ano.
- **NFR4.12 — Concorrência com outras vendas.** Uma venda em andamento por pessoa e mint e uma ordem em andamento por bot fazem o item esperar, nunca falhar na hora. O limite de 10 minutos de espera (BR1.7) evita fila sem fim.

## Sources

- **Perguntas:** `nfr-requirements-questions.md` (Q2, Q4).
- **Desenho funcional:** `functional-design/rules.md` (BR1.5, BR1.7, BR1.8).
- **Regras do time:** `team.md`, Deployment (até 20 convidados, nova medida de capacidade acima disso).

## Assumptions & Open Questions

None.
