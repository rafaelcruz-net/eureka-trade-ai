# Desenho de escalabilidade — U3 `u3-real-discovery`

A U3 não muda a quantidade de bots, de ciclos nem de processos. Ela não precisa de réplica, partição nem cache novo.

| Requisito | Desenho |
|---|---|
| NFR4.8 — lista de até 1.000 mints no prazo de 1 s | A lista é lida uma vez por ciclo de bot REAL em descoberta, só com o mint (PD-1). Ela vai como um parâmetro `text[]`. O custo cresce com o tamanho do array no filtro, não com uma junção. Com mais de 1.000 mints, a leitura continua correta: ou cabe no prazo, ou dá `BLOCKLIST_UNAVAILABLE` ou `LISTING_UNAVAILABLE` sem compra. `RealDiscoveryCandidatesPlanIT` cobre 1.000 e 1.001 mints. |
| NFR4.9 — crescimento dos aceites | Uma linha por gravação aceita, com índice `(bot_id)` para o `EXISTS` do `start`. `RealDiscoveryAcceptancePlanIT` registra o `EXPLAIN` com 10.000 aceites. Não há expurgo: o aceite é o registro do FR5.2 e sai só pela cascata do bot. |
| NFR4.10 — escala do cenário | O cenário `real` mantém 21 carteiras e 3 bots por carteira, com o bot 2 em descoberta (PD-3). |
| Cache | Nenhum. A lista muda pela mão do administrador, e cada ciclo lê a versão vigente. Um cache poderia deixar comprar um token bloqueado há segundos. |
| Pool | A leitura usa a conexão da transação de leitura da U1, no pool do worker, sem conexão nova. A auditoria das recusas fica na faixa `REFUSAL` da U2, que já limita as recusas a 1 conexão do pool `pnl-mismatch-audit` (SD-2). |

## Sources

- `construction/u3-real-discovery/nfr-requirements/scalability-requirements.md`: NFR4.8 a NFR4.10.
- `nfr-design-questions.md`, Q1 [Q1].

## Assumptions & Open Questions

None.
