# Desenho de observabilidade — U1 `u1-discovery-paper`

Conversa: português (Brasil). Data: 2026-12-02. Revisado depois da revisão 1 (gauge pela interface do `decision`, valor inicial e modo ausente, teste do plano, contador da seleção trocada, alerta de divergência por razão).

## OD-1 — Métricas (NFR5.1 a NFR5.5)

`DiscoveryMetrics` (worker, Micrometer, no padrão de `OwnQuantityMetrics`):

| Métrica | Registro | Tags |
|---|---|---|
| `discovery_selected_tokens` | `DistributionSummary` com SLOs 0, 1, 5, 10 | `mode`, `kind` |
| `discovery_candidates_total` | `Counter` (candidatos devolvidos pelo banco, base da razão de OD-3) | `mode` |
| `discovery_empty_cycles_total` | `Counter` | `mode`, `kind` |
| `discovery_bots_without_selection_24h` | `Gauge` sobre um `AtomicLong` por modo | `mode` |
| `discovery_cycle_unavailable_total` | `Counter` | `mode`, `reason` (`FILTER_UNAVAILABLE`, `LISTING_UNAVAILABLE`) |
| `discovery_selection_changed_total` | `Counter` (ciclo com `SELECTION_CHANGED`, fora de qualquer alerta) | `mode` |
| `discovery_filter_mismatch_total`, `discovery_exit_only_buy_discarded_total` | `Counter` | `mode` |
| `discovery_starvation_query_failures_total` | `Counter` | — |
| `discovery_starvation_last_success_timestamp_seconds` | `Gauge` | — |

- Tags só de valores fechados (enums); teste do registro confere que nenhuma tem bot, tenant ou mint.
- Na partida do worker, os gauges de `discovery_bots_without_selection_24h` são registrados para **os dois modos** (`PAPER` e `REAL`) com valor 0. A cada execução do job, o modo que não aparece no resultado é gravado como 0, nunca deixado com o valor anterior.

## OD-2 — Gauge de 24 horas (NFR5.3) [Q3]

- `bot.active_since` (nova) é gravada em `Bot.withStatus` e no `start` sempre que o estado passa para `ACTIVE`; a migração a preenche com `activated_at` nos bots já `ACTIVE`.
- `DiscoveryStarvationJob` (worker, a cada 5 minutos), em duas leituras, cada uma no módulo dono (SD-2):
  1. `bots` lê os próprios bots (pelo índice `bot_active_idx`): `state = 'ACTIVE'`, `token_selection->>'kind' = 'DISCOVERY'` e `active_since <= :now - 24 h`, devolvendo `bot_id` e `mode`.
  2. `decision.api.CycleSelectionHistory.botsWithSelectionSince(botIds, now - 24 h)`: `select distinct bot_id from cycle_selection_record where bot_id = any(:ids) and selected_count > 0 and cycle_at >= :since`, pelo índice parcial `cycle_selection_record_hit_idx (bot_id, cycle_at DESC) WHERE selected_count > 0`.
  3. O gauge de cada modo recebe a quantidade de bots da leitura 1 que não estão no resultado da leitura 2.
- As duas leituras rodam numa transação `readOnly` com `statement_timeout` de 5 s. Se alguma falhar, os gauges mantêm o último valor, `discovery_starvation_query_failures_total` sobe 1 e `discovery_starvation_last_success_timestamp_seconds` não muda.
- Teste de plano e tempo, `DiscoveryStarvationMeasurementIT` (Testcontainers, sem portão de tempo): 200 bots em descoberta e 30 dias de registros a 1 ciclo por minuto (cerca de 8,6 milhões de linhas, 5% com `selected_count > 0`). O teste grava no log o `EXPLAIN (ANALYZE, BUFFERS)` da leitura 2, que deve mostrar `Index Scan` (ou `Index Only Scan`) em `cycle_selection_record_hit_idx`, e o p95 de 50 execuções. Ele falha só se o resultado estiver errado.

## OD-3 — Alertas (NFR5.11 a NFR5.13)

`infra/observability/discovery-alerts.yml`:

| Alerta | Condição |
|---|---|
| `DiscoveryBotStarved` | `max(discovery_bots_without_selection_24h) > 0` por 30 minutos |
| `DiscoveryUnavailable` | `increase(discovery_cycle_unavailable_total[15m]) > 0` por 15 minutos seguidos (a seleção trocada não entra) |
| `DiscoveryFilterMismatch` | `increase(discovery_filter_mismatch_total[1h]) / increase(discovery_candidates_total[1h]) > 0.2` com pelo menos 50 candidatos na hora, ou `increase(discovery_exit_only_buy_discarded_total[15m]) > 0` |
| `DiscoveryStarvationQueryFailing` | `time() - discovery_starvation_last_success_timestamp_seconds > 1800` |

A divergência usa razão porque a linha resolvida pode ficar até cerca de 60 s atrás das observações (PD-1): uma recusa isolada perto do limite de frescor é esperada, e 20% dos candidatos numa hora é sinal de defeito. A compra para mint `EXIT_ONLY` continua alertando na primeira ocorrência.

Os testes ficam em `infra/observability/tests/discovery-alerts.test.yml`, com um caso que dispara e um que não dispara para cada alerta. Eles rodam à mão com `promtool check rules` e `promtool test rules` no Build and Test. Incluí-los na CI é pendência do responsável. O alarme no CloudWatch entra no Observability Setup deste intent.

## OD-4 — Logs (NFR5.14)

- Uma linha `DEBUG` por ciclo de descoberta (`Discovery selection: botId=.., mode=.., kind=.., filterVersion=.., selected=..`), dentro do MDC do `correlationId` do ciclo que o `CycleRunner` já define.
- `WARN` para seleção indisponível, divergência e seleção trocada.
- `ERROR` para compra `EXIT_ONLY` descartada.

## Sources

- `nfr-design-questions.md`: Q3 [Q3].
- `reviews/review-01.md` (revisão 1 do NFR Design).
- `nfr-requirements/observability-requirements.md`: NFR5.1 a NFR5.5, NFR5.11 a NFR5.14.
- Código lido: `bots/infra/OwnQuantityMetrics.java`, `bots/application/BotCommandService.java` (`start`, `resume`), tabela `bot` (`activated_at`, índice `bot_active_idx`).

## Assumptions & Open Questions

1. [assumption] A razão de 20% e o mínimo de 50 candidatos por hora do alerta de divergência são escolhas deste estágio; o requisito NFR5.13 pede alerta para divergência, e a razão evita o ruído do atraso de até 60 s da linha resolvida.
