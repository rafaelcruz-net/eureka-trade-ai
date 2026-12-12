# Monitoramento — U1 `u1-pnl-chart`

Base:
- `construction/u1-pnl-chart/nfr-design/observability-design.md` (NFR8.1 a NFR8.10);
- `project.md` (Corrections: CloudWatch Agent a cada 120 s, janelas dos alarmes);
- `team.md` (Deployment: o fundador é o único on-call).

Os alarmes abaixo ficam descritos para a etapa de observabilidade. Nada é publicado neste intent.

## Metrics & KPIs

| Metric | Source | Threshold | Why it matters |
|---|---|---|---|
| `charts_pass_runs_total{pass="pnl",result}` | Micrometer no `worker`, lido pelo CloudWatch Agent | `ok` pelo menos uma vez a cada 15 min | A passada parada deixa o gráfico sem pontos novos |
| `charts_pass_duration{pass="pnl"}` | Micrometer no `worker` | p95 abaixo de 4 min | Acima de 5 min, a janela de `hh:00` a `hh:20` perde tentativas (NFR7.5) |
| `charts_pass_points_written_total{pass,status}` | Micrometer no `worker` | `UNKNOWN` até 50% do total | Muitas horas `UNKNOWN` indicam falta de preço na coleta |
| `charts_pass_purged_rows_total{pass}` | Micrometer no `worker` | maior que zero pelo menos uma vez por dia, depois dos primeiros 31 dias | A limpeza parada faz a tabela crescer |
| `charts_pass_account_failures_total{pass}` | Micrometer no `worker` | zero na maioria das passadas | Falhas repetidas deixam contas sem horas |
| `charts_series_reads_total{period,outcome}` | Micrometer na API | `error` abaixo de 1% das leituras | Mostra se o cartão está quebrando para o convidado |

## Alerts

| Alert | Condition | Severity | Routes to |
|---|---|---|---|
| Passada de retratos parada | soma de `charts_pass_runs_total{result="ok"}` igual a zero em 3 períodos de 300 s (dado ausente conta como violação) | alta | e-mail e SNS do fundador (on-call único) |
| Passada de retratos lenta | p95 de `charts_pass_duration` acima de 240 s em 3 períodos de 300 s | média | e-mail do fundador |
| Horas `UNKNOWN` demais | razão `UNKNOWN` sobre o total acima de 0,5 em 3 horas seguidas | média | e-mail do fundador |

## SLIs / SLOs

| SLI | SLO target | Measurement window |
|---|---|---|
| Horas fechadas com retrato gravado (`KNOWN` ou `UNKNOWN`) sobre as horas esperadas, para as contas elegíveis | 99% (candidato) | 30 dias corridos |
| Leituras da série sem erro (`ok` sobre `ok` + `error`) | 99,5% (candidato) | 30 dias corridos |
| p95 da leitura da série | até 1 s | cenário de carga antes de cada publicação |

## Logs & Tracing

- **Logs:** os logs da passada (`charts_pass_completed`, `charts_pass_account_failed` e `charts_pass_failed`) seguem para o grupo de logs do `worker` no CloudWatch Logs, no formato estruturado de hoje. A rota segue no grupo da API. A retenção é a dos grupos de hoje.
- **Rastreio:** o `correlationId` vai no MDC durante a passada e em cada requisição. Não há rastreio distribuído novo.
- **Painel:** a etapa de observabilidade acrescenta um widget "Gráficos — passada do P&L" ao painel de hoje, com a duração, as execuções por resultado e os pontos por status.

## Assumptions & Open Questions

None.
