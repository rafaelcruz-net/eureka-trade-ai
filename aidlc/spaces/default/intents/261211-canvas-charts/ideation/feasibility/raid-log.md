# Registro RAID — Gráficos do canvas

Base: `ideation/intent-capture/intent-statement.md`, `feasibility-questions.md` (Q1 a Q6), `constraint-register.md` e o levantamento do código de hoje.

## Riscos

| ID | Risco | Probabilidade | Impacto | Mitigação |
|---|---|---|---|---|
| R-01 | As duas rotas novas de série estouram o portão do `load-test` (p95 > 1 s ou contêiner acima de 900 MB), com pausa do GC serial no contêiner de 1 GB | média | alto | leitura por índice de conta e intervalo; 30D já agrupado em 4 h; cenário de carga com as duas rotas antes da implantação (C-08) |
| R-02 | A tabela de preço horária cresce demais no cenário `growth` (10 mil tokens por fonte, cerca de 3,4 milhões de linhas) | média | médio | guardar só os tokens do scanner (C-05); purga em lotes no padrão do `MarketHistoryCleanup`; medir no `load-test` |
| R-03 | O retrato do P&L soma os modos por engano, ou entra nas listas fechadas do ArchUnit sem decisão | baixa | alto | tabela só PAPER, com `CHECK mode='PAPER'`; testes de separação dos modos; regras `NeverSumModes` e `ModeBoundary` intocadas (C-01, C-10) |
| R-04 | Um ponto sem preço vira zero na série ou no gráfico | baixa | alto | o retrato herda o `unknown` da marcação; testes do ponto `unknown` no servidor e no app (C-03) |
| R-05 | Os gráficos mostram pouco histórico no primeiro contato dos convidados | alta | médio | texto "histórico desde <data>" (C-07); convites só depois de alguns dias de dado na mainnet (C-17) |
| R-06 | O job de retratos pesa na API, porque a marcação roda a cada 30 a 60 s com trava por conta | baixa | médio | um retrato por hora, não por marcação (C-04); ShedLock e lote, no padrão dos jobs de hoje |
| R-07 | Desenhar gráfico em SVG sem pacote e sem estilo inline sai mais trabalhoso e falha na CSP | média | médio | valores calculados viram atributos do SVG; spec de CSP no navegador (C-09) |

## Premissas

| ID | Premissa | Origem |
|---|---|---|
| A-01 | O retrato horário pode usar o patrimônio PAPER que o `EquityMarkingJob` já marca | `feasibility-assessment.md` [assumption] |
| A-02 | Os "tokens do scanner" são os da lista no momento da coleta | `feasibility-assessment.md` [assumption] |
| A-03 | A anonimização e a exclusão de conta alcançam a tabela nova de retratos | `constraint-register.md` [assumption] |

## Problemas em aberto

| ID | Problema | Dono |
|---|---|---|
| I-01 | O `captures` da reestilização ainda não rodou nos dois temas (`timeout-minutes` 90); as capturas deste intent dependem da mesma mudança | fundador |
| I-02 | O caso `u3-real-csp` a 360 px ficou instável numa vez no `ci` | fundador |

## Dependências

| ID | Dependência | Dono |
|---|---|---|
| D-01 | Cenário novo ou ampliado no `load-test` para as duas rotas de série (arquivos de `.github/workflows/` e `scripts/load/`) | fundador (workflow) e este intent (cenário) |
| D-02 | Implantação na mainnet com tempo de coleta antes dos convites | fundador |
| D-03 | Contrato OpenAPI com as rotas novas e os tipos gerados nos apps | este intent |

## Assumptions & Open Questions

- [assumption] As premissas A-01 a A-03 acima são confirmadas ou trocadas no desenho de domínio.
