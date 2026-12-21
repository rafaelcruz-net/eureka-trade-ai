# Instruções de testes de desempenho — intent `261216-web-canvas-fidelity`

A estratégia é `Standard`, mas a U2 e a U3 mudam leituras pesadas do servidor (lista de bots com `lastOrder`, patrimônio PAPER, comparação com o período anterior, contagem de ordens PAPER, símbolos do ledger). Por isso os NFRs de carga delas (U2 NFR8.1 a NFR8.3; U3 NFR8.15 a NFR8.17) entram no inventário. A U1 e a U4 são só visuais e não acionam o portão de carga (NFR8.28 da U4).

## Metas

| Meta | Valor |
|---|---|
| Pessoas simultâneas | 20 |
| p95 por rota | até 1 s |
| Memória do contêiner da API | abaixo de 900 MB |
| Relatório | duração do run, pausas do GC, heap usado e `EXPLAIN` da contagem de ordens PAPER, sem portão |
| Portão de publicação | run verde do cenário `u5` e do cenário `charts` no mesmo SHA (`team.md`, `## Deployment`) |

Rotas medidas pelo cenário `u5` (`scripts/load/u5-dashboard.mjs`): `GET /api/v1/bots` (com `lastOrder`), `GET /api/v1/pnl/paper/equity`, `GET /api/v1/pnl/by-mode` (RANGE, com `paperOrders`), `GET /api/v1/pnl` (7 dias, com `previousFrom`/`previousTo`) e `GET /api/v1/ledger` (com `tokenSymbol`). A semeadura cria contas PAPER marcadas, um bot REAL parado com 50 ordens `CONFIRMED` por pessoa, 50 execuções PAPER por bot e 14 dias de retratos horários.

## Como rodar

1. Estrutura do cenário (local e CI `frontend`):

   ```bash
   node --test 'scripts/load/*.test.mjs'
   ```

2. Carga de verdade: workflow manual `load-test` (`workflow_dispatch`), cenário `u5` e cenário `charts`, no SHA a publicar. Só o responsável dispara, porque os minutos do Actions são dele. O relatório vai para `docs/perf/`.

## Limites

- Não há ambiente de pré-produção na nuvem (sem devnet); a carga roda no runner do Actions com a pilha do Compose.
- Num contêiner de 1 GB a JVM escolhe o GC serial: uma pausa da JVM inteira derruba todas as leituras ao mesmo tempo, por isso o relatório registra as pausas.
- Nenhuma etapa posterior deste plano é dona da carga (`performance-validation` está SKIP no escopo `mvp`).

## Situação nesta etapa

- `node --test 'scripts/load/*.test.mjs'`: 164 de 164 verdes (local e CI).
- Nenhum run do `load-test` existe para os SHAs deste intent (o último é de 2026-12-01, SHA `533ceb1`). As metas de p95, memória e relatório ficam `Unverified` até o run do responsável.
