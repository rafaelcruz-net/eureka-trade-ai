# Matriz de validação dos NFRs — intent `261121-paper-real-unico`

Conversa: português (Brasil). Estágio: Performance Validation. Data: 2026-12-01. Evidência principal: a execução `46555212466` do `load-test` (`pnl-by-mode`) no `533ceb1`, com a CI `46549726315` verde; detalhes em `test-results.md`.

## Sources

- `performance-requirements.md` e `scalability-requirements.md` das Units U1 a U4 (`construction/u*/nfr-requirements/`).
- `performance-design.md` e `scalability-design.md` das mesmas Units (`construction/u*/nfr-design/`).
- `operation/observability-setup/dashboards.md` e `slo-config.md`.
- `construction/build-and-test/test-results.md`, seção 6: os alvos cujo dono é esta etapa.
- `docs/perf/u2-real-bot-pnl-2026-12-01.md` e `docs/perf/u3-pnl-views-2026-12-01.md`.

## Alvos desta etapa

Vereditos: `Met` (atingida), `Not Met` (não atingida) e `Unverified` (sem medida possível ainda). O ambiente de todas as medidas é a CI, não produção [Q1].

| Target ID | Meta | Medido | Evidência | Veredito |
|---|---|---|---|---|
| U2-NFR1.1 | C4 (`GET /api/v1/pnl/by-mode`) p95 ≤ 1.000 ms com 20 pessoas | p95 de 0,134 s pelo histograma; 0,124 s no cliente (`byModeAll`) | run `46555212466`, `docs/perf/u2-real-bot-pnl-2026-12-01.md` | Met |
| U2-NFR1.2 | `GET /api/v1/real/pnl` p95 ≤ 1.000 ms | p95 de 0,134 s pelo histograma; 0,109 s no cliente | o mesmo | Met |
| U2-NFR1.3 | Atribuição no caminho `PNL` p95 ≤ 500 ms (D-NFR1) | p95 de 0,25 s | o mesmo | Met. A definição mudou por decisão do fundador depois do `c5b3a66`: mede o que a leitura espera. O prazo do bloco citado no requisito (800 ms) passou para 1,2 s depois do `be19e3b`. As duas mudanças estão no `performance-design.md` da U2. |
| U2-NFR1.6 | Cenário `pnl-by-mode` e seus portões: pool, memória ≤ 900 MB, `EXPLAIN` com o índice da `0023`, `TIMEOUT` ≤ 0,5% e nenhuma outra causa de `UNAVAILABLE` | 0 s de espera no pool; API com 776 MB e Postgres com 370 MB; índice usado, sem `Seq Scan`; 0 `UNAVAILABLE` e 0 divergências | o mesmo | Met |
| U2-NFR1.9 | `load-test.yml` com a opção `pnl-by-mode` | opção aplicada pelo responsável; o workflow roda o cenário desde 2026-11-27 (run `45961551331`) | `.github/workflows/load-test.yml`; runs de `45961551331` a `46555212466` | Met (era `Not Met` no Build and Test) |
| U2-NFR1.16 | Concorrência: `hikaricp_connections_pending` > 0 por no máximo 10 s seguidos, 1 conexão por leitura | maior espera de 0 s | o mesmo | Met |
| U2-NFR1.24 | Repetição de C4 na devnet (SLI pelo `http.server.requests`) | sem ambiente | — | Unverified (até o primeiro apply) |
| U2-NFR1.25 | 1 execução verde de `pnl-by-mode` no SHA candidato fecha o Build and Test da U2 (D-NFR3) | execução verde no `533ceb1` | run `46555212466` | Met |
| U3-NFR1.6 | 7 leituras novas com p95 ≤ 1.000 ms, 0 respostas diferentes de 200, C5 com cursor | p95 de 0,104 s a 0,116 s; 0 diferentes de 200; 0 páginas sem cursor; 0 `UNAVAILABLE` | run `46555212466`, `docs/perf/u3-pnl-views-2026-12-01.md` | Met. A tolerância de `TIMEOUT` nas leituras C4 RANGE, decidida pelo fundador depois do `71bbdfd` e registrada na R-04, não precisou ser usada. |
| U1-NFR1.1 | C4 p95 ≤ 1.000 ms (uma pessoa, teste de integração) | coberta também com 20 pessoas: 0,134 s | o mesmo do U2-NFR1.1 | Met (já `Met` no Build and Test) |
| U1-NFR1.9 | Blocos independentes: a falha de um modo não estende o p95 além de 1.000 ms | 0 blocos indisponíveis na carga; `ModePnlFailureIT` confere a resposta abaixo de 1,5 s com um bloco vencido (`block-timeout` de 1,2 s) | CI `46549726315` | Met. A faixa do `block-timeout` passou de 100–900 ms para 100 ms–1,2 s, por decisão do fundador depois do `be19e3b`. |

## Requisitos de escala

| Target ID | Meta | Resultado | Veredito |
|---|---|---|---|
| U2-NFR1.14 | Volume de referência: até 10 bots e 2 anos (cerca de 14.600 ordens REAL por pessoa) | é a semente da carga (20 pessoas) | Met |
| U2-NFR1.17 | Sem processo, réplica, fila ou cache novos (ADR-004) | **Mudou por decisão do fundador (F8, Loop-back 2):** a passada da pessoa fica guardada na memória da API (32 pessoas, 2 milhões de eventos, 300 s, 2 threads próprias), conferida pela versão dos dados. Não há processo, réplica ou fila externa nova. | Met com a decisão F8, registrada no `scalability-design.md` da U2 |
| U1-NFR1.11, U3-NFR1.13 e U4-NFR8.1 | Nenhuma réplica nem gatilho de escala novo | nenhum; não há auto scaling a validar | Met |
| Capacidade de uma tarefa da API | — (sem meta numérica) | 20 pessoas com p95 de 0,13 s; heap com 482 MB de 512 MB; cache com 1,04 milhão de eventos de 2 milhões | Registrado. Recomendação para o Feedback & Optimization em `test-results.md` [Q4] |

## Fora desta etapa

| Target ID | Dono | Situação |
|---|---|---|
| U4-NFR1.1, U4-NFR1.13 e TGT-U4-ALARM | build-and-test | `Not Met`, falha aceita pelo fundador; a flag `memetrade.real.own-quantity-sell` continua desligada |
| U4-NFR1.2, U4-NFR1.5 e U4-NFR2.17 | build-and-test | `Unverified`; dependem da decisão F7 da U4 |
| U2-NFR8.2, U4-NFR8.2, U4-NFR8.4, TGT-IAC-1 e TGT-IAC-2 | environment-provisioning | `Unverified`; sem conta AWS e sem Terraform instalado |
| U4-NFR8.3 | deployment-execution | `Unverified` |

## Totais desta etapa

11 alvos de desempenho: 10 `Met` e 1 `Unverified` (U2-NFR1.24, devnet). Nenhum `Not Met`.

## SLO e painéis

O SLI de latência do P&L é o p95 do `http.server.requests` por `uri` e o de `pnl_real_attribution_read_seconds` por `path` (U2-NFR1.24, `slo-config.md`). Os painéis do `dashboards.md` do Observability Setup não mudam: a linha "P&L por modo e quantidade própria" continua mostrando as divergências e os alarmes do REAL. As métricas novas do Loop-back 2 (`pnl_real_pass_*` e as do GC) ficam só no relatório da carga, sem entrar na lista do CloudWatch, então o custo não muda.
