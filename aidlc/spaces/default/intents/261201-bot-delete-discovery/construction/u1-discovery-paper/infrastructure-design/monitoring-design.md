# Desenho de monitoramento — U1 `u1-discovery-paper`

Conversa: português (Brasil). Data: 2026-12-02.

Este desenho leva o `observability-design.md` do NFR Design para a plataforma em dois lugares:

- **Prometheus**, no ambiente local e na CI (`promtool`).
- **CloudWatch**, na mainnet, pelo CloudWatch Agent, que lê o endpoint do worker a cada 120 s. O agente só publica as métricas da lista de permissão `app_metric_declarations` (`infra/terraform/modules/observability/app-metrics.tf`).

As métricas e os alarmes abaixo só chegam ao CloudWatch depois que essa lista e os alarmes forem acrescentados no Terraform, no Observability Setup deste intent, antes da implantação.

## Metrics & KPIs

| Metric | Source | Threshold | Why it matters |
|---|---|---|---|
| `discovery_selected_tokens` | worker | informativo (distribuição 0 a 10) | mostra se a descoberta está achando tokens |
| `discovery_candidates_total` | worker | base da razão de divergência | denominador do alerta de divergência |
| `discovery_empty_cycles_total` | worker | informativo | ciclos sem token, por modo e tipo |
| `discovery_bots_without_selection_24h` | worker (job a cada 5 min) | > 0 por 30 min | bot em descoberta há 24 h sem nenhum token (NFR5 do intent) |
| `discovery_cycle_unavailable_total` | worker | qualquer aumento em 15 min seguidos | leitura do filtro ou da seleção falhando |
| `discovery_selection_changed_total` | worker | sem alerta | edição normal do usuário durante o ciclo |
| `discovery_filter_mismatch_total` / `discovery_exit_only_buy_discarded_total` | worker | razão > 20% em 1 h (mín. 50 candidatos) / qualquer ocorrência | defeito na consulta ou no motor |
| `discovery_starvation_last_success_timestamp_seconds` | worker | mais de 30 min sem sucesso | o gauge de 24 h parou de ser calculado |
| `FreeStorageSpace` (RDS `app` e `txsigner`) | CloudWatch | < 4 GB | o registro de ciclo e o modelo resolvido crescem no disco de 20 GB [Q2] |

## Alerts

| Alert | Condition | Severity | Routes to |
|---|---|---|---|
| `DiscoveryBotStarved` | `max(discovery_bots_without_selection_24h) > 0` por 30 min | aviso | fundador (único on-call), pelo canal de alarmes atual |
| `DiscoveryUnavailable` | `increase(discovery_cycle_unavailable_total[15m]) > 0` por 15 min | aviso | fundador |
| `DiscoveryFilterMismatch` | razão de 20% em 1 h com pelo menos 50 candidatos, ou qualquer compra `EXIT_ONLY` descartada em 15 min | aviso (defeito) | fundador |
| `DiscoveryStarvationQueryFailing` | `time() - discovery_starvation_last_success_timestamp_seconds > 1800` | aviso | fundador |
| `RdsFreeStorageLow` | `FreeStorageSpace < 4 GB` por 2 leituras (240 s) | aviso | fundador |

- **Prometheus:** as quatro primeiras regras ficam em `infra/observability/discovery-alerts.yml`, com testes em `infra/observability/tests/discovery-alerts.test.yml`. No Build and Test elas rodam à mão com `promtool check rules` e `promtool test rules`.
- **Pendência do responsável:** o passo "Alert rules" do `ci.yml` usa uma lista fixa de seis arquivos no laço do `promtool check rules` e não roda `promtool test rules`. A alteração pedida é acrescentar `discovery-alerts.yml` a essa lista e um passo `promtool test rules infra/observability/tests/*.test.yml`.
- **CloudWatch:** os alarmes equivalentes, com leitura a cada 120 s e janelas de pelo menos 240 s para alarme com dado ausente, e o `RdsFreeStorageLow` entram no Terraform no Observability Setup deste intent, antes da implantação na mainnet.

## SLIs / SLOs

| SLI | SLO target | Measurement window |
|---|---|---|
| Bots ativos em descoberta sem nenhum token selecionado | 0 bot com 24 h seguidas sem token, em 99% do tempo | 30 dias corridos |
| Ciclos de descoberta sem leitura (indisponível) | ≤ 1% dos ciclos de descoberta | 30 dias corridos |

São metas de acompanhamento do beta, sem portão de implantação. Os SLOs do worker e da API continuam os do intent `261201-mainnet-beta-launch`.

## Logs & Tracing

- **Logs:** os logs saem pelo caminho atual (stdout da tarefa para o CloudWatch Logs; no ambiente local, o log do contêiner). As linhas da descoberta usam o MDC do `correlationId` do ciclo e nunca trazem dado pessoal nem segredo (NFR5.14). A U1 não cria tracing distribuído novo.
- **Painel:** o painel atual do CloudWatch (`dashboards.tf`) ganha, no Observability Setup, um bloco "Descoberta" com quatro gráficos:
  - tokens selecionados por ciclo (p50 e máximo), por modo;
  - bots sem token há 24 h;
  - ciclos indisponíveis por motivo;
  - razão de divergência.

## Sources

- `infrastructure-design-questions.md`: Q2 [Q2].
- `nfr-design/observability-design.md`: OD-1 a OD-4.
- IaC lida: `infra/terraform/modules/observability/dashboards.tf`, `infra/observability/*.yml`.
- `aidlc/spaces/default/memory/project.md`: Corrections (CloudWatch a cada 120 s, janelas de 240 s).

## Assumptions & Open Questions

1. [assumption] Os dois SLOs da tabela são metas de acompanhamento escolhidas neste estágio; o fundador pode ajustá-las depois do primeiro mês do beta.
