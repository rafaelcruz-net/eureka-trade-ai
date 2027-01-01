# Requisitos de desempenho: U7 `u7-account-block`

Fontes: `requirements.md` NFR7, `functional-spec.md` F1 a F4, `rules.md` BR1.5, BR2.2 e BR3.2, `contract-summary.md` C6, C9 e C10 e `nfr-requirements-questions.md`.

| ID | Requisito | Alvo | Como se confere |
|---|---|---|---|
| NFR7.1 | Leitura da situação | uma consulta pelas chaves, p95 de até 10 ms no banco, com 10.000 contas, 1.000 delas bloqueadas: o limite da U4 | teste com PostgreSQL real |
| NFR7.2 | Requisição comum e compra | com o cadastro ligado, as mesmas idas ao banco da U4; com ele desligado, o mesmo número de quando está ligado | teste conta as idas nos dois estados |
| NFR7.3 | Bloquear | p95 de até 500 ms, sem concorrência pela conta | teste com PostgreSQL real |
| NFR7.4 | Desbloquear | p95 de até 1 s numa conta com 50 bots | teste com PostgreSQL real |
| NFR7.5 | Lista de usuários | o limite da U6, 1 s com 1.000 contas, continua, com uma consulta por página | o teste da U6, com 100 contas bloqueadas |
| NFR7.6 | Ciclos e REAL | os limites de hoje | `charts` e `real` no SHA final |

Cada tempo usa 100 medidas ou mais, depois do aquecimento, e vale pela melhor de três rodadas. Não há cenário de carga novo [Q4].
