# Desenho de desempenho — U5 `u5-admin-filter`

Base: `nfr-requirements/performance-requirements.md` (NFR4.1 a NFR4.8), `scalability-requirements.md`, `security-requirements.md`, `reliability-requirements.md`, `observability-requirements.md` e `tech-stack-decisions.md` desta Unit, `functional-design/functional-spec.md` (F1, F3, F6), `inception/contract-design/contract-summary.md` (C8, C10) e `nfr-design-questions.md` (Q2).

## PD-1 — Ciclo sem mudança (NFR4.1)

O ciclo continua lendo `JdbcDefaultFilterRepository.current()`, uma leitura pela chave primária. A U5 não toca no pacote do ciclo do `bots` nem no `decision`. Sem cache: o ciclo precisa ver a versão nova no ciclo seguinte (BR2.5), e a leitura já é de uma linha.

## PD-2 — Consultas das rotas (NFR4.2 a NFR4.7)

| Rota | Consultas | Observação |
|---|---|---|
| Histórico | 1 SELECT de todas as versões por `version desc` e 1 leitura de `RiskBandLimits.active()` | tabela pequena |
| Afetados | 1 SELECT agregado no `bots` | `count(*) filter (where market = 'PAPER')` e `... 'REAL'`, com junção à seleção e exclusão dos bots marcados, sem carregar linhas |
| Criar versão | leitura da vigente e dos pesos ativos; recontagem só ao afrouxar; 1 INSERT e a auditoria | a função pura de política não faz I/O |
| Metas | 3 SELECT: convidados, fatos de criação dos convidados (com o modo do bot) e primeiras ordens dos bots da janela | número fixo, independente da quantidade de convidados (NFR4.6) |

- A primeira ordem de cada bot é lida numa só consulta, com `bot_id = any(:ids)`, `status in ('FILLED','PARTIALLY_FILLED')` e `min(created_at)` agrupado por `bot_id` (Q2). O índice `paper_order_bot_created_idx (bot_id, created_at DESC, order_id DESC)` já existe; a U5 não cria índice nem migração.
- O cálculo dos indicadores é uma função pura do `administration.domain` (`BetaGoalsCalculator`), que recebe as três listas e "agora" e devolve o relatório. É testada sem banco.
- Sem cache em nenhuma rota: o administrador quer ver o dado atual, e cada rota fica dentro da meta sem cache.

## PD-3 — Medição (NFR4.2 a NFR4.5, NFR4.8)

- Um teste de integração (`AdminDiscoveryPerformanceIT`) semeia o volume de beta (20 convidados, 200 bots, 2.000 ordens PAPER, 50 versões), faz 5 chamadas de aquecimento e 50 medidas por rota e confere o p95 de cada uma.
- O mesmo teste conta as consultas SQL da rota das metas com 5 e com 20 convidados, por um contador no `DataSource` de teste, e confere que o número é o mesmo.
- Sem cenário novo no `load-test`.
