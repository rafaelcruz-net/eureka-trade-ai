# Monitoramento: U5 `u5-site-infra`

Fonte: `security-design.md` SD-7 e `infra/observability/waitlist-alerts.yml`. Não existe `observability-design.md` nesta Unit.

## Metrics & KPIs

| Metric | Source | Threshold | Why it matters |
|---|---|---|---|
| `waitlist_requests_total{outcome}` | API | mais de 100 recusas por limite ou 5 falhas em 1 hora | abuso ou formulário quebrado |
| `waitlist_new_requests_today` | API | mais de 100 | lista enchida por abuso |
| `waitlist_purge_runs_total{result}` | API | nenhum sucesso em 3 horas | a guarda de 90 dias |
| `5xxErrorRate` | CloudFront | mais de 5% | página fora do ar |

São nove séries da API: seis resultados do pedido, o total do dia e dois resultados da limpeza. `waitlist_purged_total` e `waitlist_purge_last_success_seconds` ficam só no Prometheus, porque nenhum alarme da nuvem as lê.

## Alerts

| Alert | Condition | Severity | Routes to |
|---|---|---|---|
| `waitlist-ip-limit-high` | soma maior que 100 em 1 período de 3.600 s | média | tópico de alarmes |
| `waitlist-new-requests-high` | máximo maior que 100 em 1 período de 300 s | média | tópico de alarmes |
| `waitlist-route-failing` | soma de 5 ou mais em 1 período de 3.600 s | média | tópico de alarmes |
| `waitlist-purge-stale` | soma menor que 1 em 3 períodos seguidos de 3.600 s; falta de dado dispara | média | tópico de alarmes |
| `site-5xx` | média maior que 5% em 2 períodos seguidos de 300 s | média | tópico de alarmes |

Os quatro primeiros existem sempre e ficam em `modules/observability/waitlist.tf`. O último nasce com o site e fica no módulo dele. Só o da limpeza dispara com falta de dado. Todos dizem na descrição onde está o runbook.

## SLIs / SLOs

| SLI | SLO target | Measurement window |
|---|---|---|
| Respostas da página sem erro 5xx | 99,9% | 30 dias corridos |

O alarme `site-5xx` avisa muito antes: 5% por 10 minutos gasta cerca de 1% da folga do mês.

## Logs & Tracing

Não há registro de acesso no CloudFront nem no bucket, por causa do IP (NFR3.1). Quem mexe nas configurações continua no CloudTrail da conta. Não há painel novo: as métricas aparecem no console do CloudFront e na consulta do CloudWatch.
