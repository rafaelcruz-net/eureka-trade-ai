# Backlog do intent — Gráficos do canvas

Base: `scope-document.md`, `scope-definition-questions.md` (Q1 a Q3), `ideation/intent-capture/intent-statement.md` e `ideation/feasibility/feasibility-assessment.md` e `constraint-register.md`.

Os três primeiros itens são Must, e nenhum convite sai sem eles [Q1]. A ordem junta valor e risco [Q2]. Os itens são proto-Units; a divisão final fica para a geração de Units.

| Ordem | Item | Prioridade | O que entrega | Depende de | Restrições |
|---|---|---|---|---|---|
| B1 | Fatia do P&L PAPER | Must | retrato horário por conta (31 dias, purga), rota da série no contrato, gráfico do painel em 1D, 7D e 30D com `unknown` e "histórico desde", cenário de carga da rota | — | C-01 a C-04, C-07 a C-14, C-19 |
| B2 | Tendência e 24h no scanner | Must | série de 5 min exposta ao scanner, colunas "24h" e "Tendência", ajustes listados dos testes e specs que contam colunas ou leem o Tab | B1 (o cenário de carga e o padrão do gráfico) | C-02, C-03, C-08, C-09, C-10, C-13 |
| B3 | Preço no detalhe do token | Must | tabela de preço horária (7 dias, só tokens do scanner, purga), gráfico do detalhe em 1h, 4h e 1D, rota no contrato | B2 (a série do scanner) | C-02, C-03, C-05, C-06, C-08, C-09, C-10, C-13 |

## Justificativa da ordem

- **B1 primeiro:** junta o maior valor para o convidado, que é ver se o bot vai bem, com o maior risco técnico, que é a primeira rota pesada no portão do `load-test` [Q2; R-01].
- **B2 em seguida:** reaproveita a série de 5 min que já existe e o padrão de gráfico de B1.
- **B3 por último:** é o único item que pede a tabela de preço nova.

## Assumptions & Open Questions

None.
