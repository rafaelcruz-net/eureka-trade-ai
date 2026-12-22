# Requisitos de escala: U1 `u1-site-skeleton`

Fontes: `requirements.md` NFR4, NFR7 e NFR11, `functional-spec.md` (Suposições), `rules.md` BR2.4 e BR3.1, `contract-summary.md` C5 e o resumo confirmado em `nfr-requirements-questions.md`.

| ID | Requisito | Alvo | Como se confere |
|---|---|---|---|
| NFR7.9 | Volume esperado | dezenas de pedidos por dia no beta; o desenho aceita 100.000 pedidos guardados sem mudar os alvos | teste de integração com 10.000 linhas e o plano de consulta usando índice |
| NFR7.10 | Lista paginada | cada página lê no máximo 101 linhas, por índice, em qualquer posição da lista | plano de consulta no teste de integração |
| NFR7.11 | Conexões do banco | a rota usa o conjunto de conexões de hoje, sem aumentar o tamanho dele, e cada pedido ocupa uma conexão por uma transação curta | cenário de carga sem espera por conexão acima de 2 s |
| NFR4.8 | Memória do limite por IP | até 10.000 origens, com menos de 10 MB | teste do contador com 10.001 origens |
| NFR11.1 | Custo | nenhum recurso novo na AWS nesta Unit | diferença do commit sem mudança em `infra/terraform` |

O limite por IP vale por processo. Hoje a API roda num processo só; ao passar para dois, o limite efetivo dobra, e isso é revisto junto com a mudança. A página é estática e não consome a API ao abrir.
