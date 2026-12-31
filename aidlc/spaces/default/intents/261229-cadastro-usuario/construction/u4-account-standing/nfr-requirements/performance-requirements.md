# Requisitos de desempenho: U4 `u4-account-standing`

Fontes: `requirements.md` NFR7, `functional-spec.md` F1, F3, F4, F5, F8 e F9, `rules.md` BR3.1 e BR8.2, `contract-summary.md` C2, C4 e C9 e `nfr-requirements-questions.md`.

| ID | Requisito | Alvo | Como se confere |
|---|---|---|---|
| NFR7.1 | Trava de rotas | uma leitura a mais por requisição, pela chave da conta; nenhuma com o cadastro desligado | teste conta as leituras |
| NFR7.2 | Leitura da situação | p95 de até 10 ms no banco, com 10.000 contas | teste com PostgreSQL real |
| NFR7.3 | Painel, scanner e REAL | os limites de hoje de `charts` e `real` | runs no SHA final do intent |
| NFR7.4 | Completar o cadastro | p95 de até 500 ms com 20 pessoas ao mesmo tempo, o limite da entrada | teste com PostgreSQL real |
| NFR7.5 | Posições por bot e da carteira | p95 de até 1 s com 20 leituras ao mesmo tempo, 10 bots por conta, 50 tokens e 10.000 lançamentos | teste com PostgreSQL real |
| NFR7.6 | Compra no PAPER e no REAL | idas a mais ao banco, contando a trava do ciclo: até 2 no PAPER; no REAL, até 5 com assinatura automática e até 6 com a da pessoa; fora as repetições | teste conta por caminho |
| NFR7.11 | Painel ao vivo | no máximo uma leitura da situação por canal e por envio | teste conta as leituras |

Os tempos medidos em teste valem depois do aquecimento e pela melhor de três rodadas, para a CI não oscilar.

Não há cenário de carga novo [Q4]. O `charts` passa a criar as contas com cadastro, senão mediria só recusas.
