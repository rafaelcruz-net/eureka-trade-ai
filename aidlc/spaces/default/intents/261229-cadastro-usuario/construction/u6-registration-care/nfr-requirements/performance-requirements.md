# Requisitos de desempenho: U6 `u6-registration-care`

Fontes: `requirements.md` NFR7, `functional-spec.md` F1 a F4, `rules.md` BR4.1 e BR4.4, `contract-summary.md` C3 e C6 e `nfr-requirements-questions.md`.

| ID | Requisito | Alvo | Como se confere |
|---|---|---|---|
| NFR7.1 | Lista e busca de usuários | p95 de até 1 s, com 1.000 contas e página de 100 | teste com PostgreSQL real |
| NFR7.2 | Consultas da lista | uma por página, sem ler conta por conta | teste conta as consultas |
| NFR7.3 | Ver o próprio cadastro | p95 de até 300 ms com 20 pessoas ao mesmo tempo | teste com PostgreSQL real |
| NFR7.4 | Mudar e corrigir | p95 de até 500 ms com 20 envios ao mesmo tempo, em contas diferentes | teste com PostgreSQL real |
| NFR7.5 | Tela Conta | os dados de hoje aparecem sem esperar o cadastro | teste Jest com o cadastro em espera |
| NFR7.6 | Demais rotas e ciclos | nenhuma leitura nova; os limites de hoje valem | teste que conta as consultas de uma rota comum, já existente, sem mudança; `charts` e `real` no SHA final |

Cada tempo usa 100 medidas ou mais, depois do aquecimento, e vale pela melhor de três rodadas, para a CI não oscilar. Não há cenário de carga novo [Q4].
