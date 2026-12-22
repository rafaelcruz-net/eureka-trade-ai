# Monitoramento: U1 `u1-site-skeleton`

Fontes: `observability-design.md`, `reliability-design.md` RD-4 e RD-8, `security-design.md` SD-5, `logical-components.md`, `functional-spec.md` F3 e F5, `components.md` e `contract-summary.md` C1.

## Metrics & KPIs

| Metric | Source | Threshold | Why it matters |
|---|---|---|---|
| `waitlist_requests_total{outcome}` | API | ver alertas | uso, abuso e falha da rota |
| `waitlist_new_requests_today` | API, lida da tabela a cada 5 minutos | 100 por dia | lista enchendo por abuso |
| `waitlist_purge_runs_total{result}` | API | — | mostra limpeza que falha |
| `waitlist_purged_total` | API | — | confere o apagamento |
| `waitlist_purge_last_success_seconds` | API | 3 horas | prazo de 90 dias |

As métricas saem no endereço de gestão de hoje, porta 8081, que não é público.

## Alerts

Arquivo `infra/observability/waitlist-alerts.yml`, no formato dos outros.

| Alert | Condition | Severity | Routes to |
|---|---|---|---|
| `WaitlistIpLimitHigh` | mais de 100 recusas por limite em 1 hora | média | e-mail do fundador |
| `WaitlistNewRequestsHigh` | total do dia acima de 100 | média | e-mail do fundador |
| `WaitlistPurgeStale` | mais de 3 horas desde o último sucesso; ou métrica ausente por 3 horas com a API respondendo à coleta | média | e-mail do fundador |
| `WaitlistRouteFailing` | 5 ou mais falhas em 1 hora | média | e-mail do fundador |

A segunda parte de `WaitlistPurgeStale` compara com uma métrica que toda API tem. Com a API fora do ar, só o alarme dela dispara.

O teste de regras fica em `infra/observability/tests/waitlist-alerts.test.yml`. Para cada alerta há um caso que dispara e um logo abaixo do limiar; para o de limpeza, também um com a API fora do ar.

Na U5, os mesmos limiares viram alarmes do CloudWatch. O agente lê a cada 120 s, então as janelas têm pelo menos duas leituras.

## SLIs / SLOs

| SLI | SLO target | Measurement window |
|---|---|---|
| chamadas à rota sem falha técnica | 99,5% | 30 dias corridos |
| tempo sem `WaitlistPurgeStale` | 100%, fora de incidente | 30 dias corridos |

A medição começa quando a trava for ligada na mainnet.

## Logs & Tracing

- Uma linha por chamada contada e uma por rodada de limpeza, no log da API, com a correlação de hoje e sem e-mail nem IP.
- O servidor local do site só registra a partida e erros. Ele não registra quem abriu a página.
- Sem rastreamento distribuído e sem painel novos.
