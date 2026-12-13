# Monitoramento — U3 `u3-token-price-chart`

Base:
- `construction/u3-token-price-chart/nfr-design/observability-design.md` (NFR8.1 a NFR8.11) e `reliability-design.md` (NFR7.9);
- `infrastructure-design-questions.md` (as regras de alerta só nos estágios de operação);
- `project.md` (Corrections: CloudWatch Agent a cada 120 s; alarme que dispara com dado ausente em janelas múltiplas de 240 s, os demais em pelo menos 180 s);
- `team.md` (Deployment: o fundador é o único on-call; os alarmes dos jobs novos vão para `infra/observability/` e para o CloudWatch nos estágios de operação deste intent).

As métricas, os logs e os alarmes abaixo ficam descritos para os estágios de operação deste intent. Nada é publicado neste intent, e `infra/observability/` não muda nesta Unit: as três regras com `pass="price"` entram junto com as das passadas da U1, conferidas pelo `promtool check rules` do job `backend`.

## Metrics & KPIs

| Metric | Source | Threshold | Why it matters |
|---|---|---|---|
| `charts_pass_runs_total{pass="price",result="ok\|failed\|skipped_locked"}` (existe) | `ChartSeriesScheduler` no `worker`, a partir do `PassOutcome`, lido pelo CloudWatch Agent a cada 120 s | nenhuma falha em duas passadas seguidas; pelo menos uma `ok` a cada 15 min | Mostra se a tabela horária está sendo gravada (NFR8.1) |
| `charts_pass_duration_seconds{pass="price"}` (existe) | `PassOutcome.durationMillis` | até o orçamento de 4 min; a hora mais lenta e o lote mais lento até 20 s (pelo log de recuperação) | Uma passada perto do orçamento indica recuperação longa ou banco lento (NFR8.2, NFR7.4) |
| `charts_pass_points_written_total{pass="price",status="KNOWN\|UNKNOWN"}` (existe) | `knownWritten` e `unknownWritten`, somando as horas da passada | sem limite; `UNKNOWN` alto indica falha da coleta de 5 min | Mostra quantas horas viram lacuna no `1D` (NFR8.3) |
| `charts_pass_purged_rows_total{pass="price"}` (existe) | `purgedRows` | sem limite; zero por mais de um dia depois dos primeiros 7 dias indica limpeza parada | Mantém a tabela em no máximo 168 linhas por token (NFR8.4) |
| `charts_price_latest_hour_age_seconds` (nova) | `LatestPriceHourTracker` no `worker`, calculado na leitura da métrica como `agora − (L + 1 h)`; registrado só depois do primeiro `L` | até 7 200 s (2 h); regime normal de cerca de 5 min a 1 h 10 min | Mede o atraso do `1D` mesmo com a passada parada (NFR8.5) |
| `charts_price_reads_total{window="1h\|4h\|1D\|none",outcome="ok\|not_found\|rate_limited\|invalid\|error"}` (nova) | API: `rate_limited` no `ScannerRateLimitFilter`, `invalid` na validação, `ok`, `not_found` e `error` no `TokenPriceHistoryController` | `error` abaixo de 1% de `ok` + `error` | Mostra se o gráfico do detalhe está quebrando para o convidado (NFR8.6) |
| `http_server_requests` (existe) | Actuator na API; `uri` é o modelo `/api/v1/tokens/{chain}/{mint}/price-history`, sem a query | p95 até 1 s | Latência da rota sem métrica nova; o p95 por janela sai do cenário de carga (NFR8.7) |
| Indicador `ChartSeriesHealthIndicator` (existe) | Actuator no `worker`, percorrendo `passNames()` | `DOWN` com `NO_PASS_COMPLETED` quando a passada `price` não completa há mais de 15 min | Fora dos grupos de liveness e readiness: uma passada parada nunca reinicia o `worker` (NFR7.9) |

Nenhum rótulo leva token, mint, a janela recebida sem validação nem conta (NFR13.2). O `charts_pass_account_failures_total{pass="price"}` aparece e fica sempre em zero, porque a passada do preço não tem contas.

## Alerts

| Alert | Condition | Severity | Routes to |
|---|---|---|---|
| Falha repetida da passada do preço | `increase(charts_pass_runs_total{pass="price",result="failed"}[10m]) >= 2`; no CloudWatch, soma em período de 600 s com limite 2; dado ausente não é violação | alta | e-mail do fundador (on-call único) |
| Passada do preço sem execução | nenhuma `result="ok"` em 15 min, ou a série ausente; no CloudWatch, soma em 4 períodos de 240 s (960 s, cobrindo os 15 min) com limite 0; dado ausente é violação (cobre o `worker` parado e a tabela vazia sem passada) | alta | e-mail do fundador (on-call único) |
| `1D` atrasado | `charts_price_latest_hour_age_seconds > 7200` com `for: 4m`; no CloudWatch, máximo acima de 7 200 em período de 240 s; dado ausente não é violação (o alarme anterior cobre o `worker` parado) | média | e-mail do fundador (on-call único) |

Os três alarmes são candidatos (NFR8.10): as regras em `infra/observability/`, a publicação no CloudWatch e o roteiro de resposta no runbook são dos estágios de operação deste intent. Os períodos seguem `project.md`: 240 s no alarme que dispara com dado ausente, pelo menos 180 s nos demais.

## SLIs / SLOs

| SLI | SLO target | Measurement window |
|---|---|---|
| Fração do tempo com `charts_price_latest_hour_age_seconds` ≤ 2 h | 99% (candidato) | 30 dias corridos |
| Leituras da série sem erro: `ok / (ok + error)` em `charts_price_reads_total`; `not_found`, `invalid` e `rate_limited` ficam fora | 99% (candidato) | 30 dias corridos |
| p95 da série de preço em cada janela (`1h`, `4h`, `1D`) com a recuperação de 23 horas rodando | até 1 s por janela | cenário de carga `charts` antes de cada publicação |

Os dois SLOs candidatos são confirmados na etapa de observabilidade (NFR8.11).

## Logs & Tracing

- **Logs da passada:** os eventos de hoje do agendador, sem mudança, `charts_pass_completed` (`INFO`, com `pass=price`, a duração e as contagens) e `charts_pass_failed` (com `pass=price` e a classe da exceção, sem mensagem com dado); `INFO` `event=charts_price_pass_deferred` quando o orçamento acaba (`hoursDeferred`, `purgeDeferred`); `INFO` `event=charts_price_pass_catchup` só quando a passada grava mais de uma hora ou apaga mais de um lote (`hoursWritten`, `slowestHourMillis`, `purgeBatches`, `slowestPurgeBatchMillis`). No regime normal a linha de recuperação não aparece, então o volume de log não cresce (NFR8.8).
- **Logs da rota:** `WARN` `event=charts_price_read_failed`, com `reason="timeout"` (SQLState `57014`) ou `reason="database"`, a classe da exceção e o `correlationId`. Um `400`, um `404 TOKEN_NOT_FOUND` e um `429` não geram linha além da contagem.
- **Destino:** os grupos de logs da API e do `worker` no CloudWatch Logs, no formato estruturado e com a retenção de hoje. Nenhuma linha leva o token pedido, o valor de um parâmetro inválido, SQL, conta nem dado pessoal.
- **Rastreio:** o `correlationId` vai no MDC em cada passada (posto pelo agendador) e em cada requisição (NFR8.9). Não há rastreio distribuído novo.
- **Painel:** a etapa de observabilidade acrescenta, ao widget das passadas da U1, as linhas `pass="price"` (execuções, duração, pontos e linhas apagadas), o medidor da idade e `charts_price_reads_total` por resultado e janela, ao lado do p95 da rota. Não há painel novo.

## Assumptions & Open Questions

- [assumption] Depois de um `worker` parado por várias horas, o alarme do `1D` atrasado continua ativo até a recuperação alcançar o presente (até 23 horas, no ritmo do orçamento de 4 min por passada). Isso corresponde a um `1D` de fato atrasado, e o roteiro do runbook diz para acompanhar o `charts_price_pass_catchup` em vez de reiniciar o `worker`.
