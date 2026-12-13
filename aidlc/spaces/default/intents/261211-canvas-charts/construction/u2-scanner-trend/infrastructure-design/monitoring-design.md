# Monitoramento — U2 `u2-scanner-trend`

Base:
- `construction/u2-scanner-trend/nfr-design/observability-design.md` (NFR8.1 a NFR8.8);
- `project.md` (Corrections: CloudWatch Agent a cada 120 s, janelas dos alarmes);
- `team.md` (Deployment: o fundador é o único on-call).

Os contadores, o log e o alarme abaixo ficam descritos para a etapa de observabilidade. Nada é publicado neste intent, e `infra/observability/` não muda nesta Unit.

## Metrics & KPIs

| Metric | Source | Threshold | Why it matters |
|---|---|---|---|
| `scanner_trend_reads_total{outcome="ok\|rate_limited\|invalid\|error"}` | Micrometer na API (`rate_limited` no `ScannerRateLimitFilter`, `invalid` na validação, `ok` e `error` no controlador), lido pelo CloudWatch Agent a cada 120 s | `error` abaixo de 1% de `ok` + `error` | Mostra se a coluna "Tendência" está quebrando para o convidado (NFR8.1) |
| `scanner_change24h_total{status,reason}` | Micrometer na API, uma unidade por linha entregue na lista | `reason="NO_REFERENCE"` até 50% do total, depois das primeiras 24 h | Muita variação sem referência indica falha da coleta de 5 min ou da limpeza de 24 h, que a tela só mostra como selo neutro (NFR8.2) |
| `scanner_trend_directions_total{direction}` | Micrometer na API, uma unidade por item entregue na tendência | sem limite; `INSUFFICIENT` alto acompanha o `NO_REFERENCE` | Mostra quantos tokens chegam sem pontos suficientes (NFR8.3) |
| `http_server_requests` (já existe) | Actuator na API; `uri` é o modelo do endereço, sem a query | p95 até 1 s na lista e na tendência | Latência por rota sem métrica nova (NFR8.4) |
| `scanner_rate_limited_total{route="scanner"}` (já existe) | `ScannerRateLimitFilter` | sem limite novo | Passa a contar também a tendência; a parte da tendência sai de `outcome="rate_limited"` |

Nenhum rótulo leva token, mint, lista pedida ou conta (NFR13.1).

## Alerts

| Alert | Condition | Severity | Routes to |
|---|---|---|---|
| Razão `NO_REFERENCE` alta | `scanner_change24h_total{reason="NO_REFERENCE"}` sobre o total de `scanner_change24h_total` acima de 0,5 durante 1 hora seguida, em períodos de pelo menos 180 s; com dado ausente, janelas de pelo menos 240 s (duas leituras); avaliado só 24 h depois de uma implantação, porque antes disso a referência ainda não existe | média | e-mail do fundador (on-call único) |

O alarme é candidato (NFR8.7): a publicação e o roteiro são da etapa de observabilidade.

## SLIs / SLOs

| SLI | SLO target | Measurement window |
|---|---|---|
| Leituras da tendência sem erro: `ok / (ok + error)` em `scanner_trend_reads_total`; `429` e `400` ficam fora | 99% (candidato) | 30 dias corridos |
| p95 da lista com `change24h` e da tendência com 100 tokens | até 1 s por rota | cenário de carga `charts` antes de cada publicação |

## Logs & Tracing

- **Logs:** a falha da tendência gera uma linha `WARN` `event=scanner_trend_read_failed`, com `reason="timeout"` (SQLState `57014`) ou `reason="database"`, a classe da exceção e o `correlationId`, no grupo de logs da API no CloudWatch Logs, no formato estruturado e com a retenção de hoje. A linha não leva a lista de tokens, SQL, conta nem dado pessoal. Um `400` ou um `429` não gera linha além da contagem (NFR8.5).
- **Rastreio:** o `correlationId` vai no MDC em cada requisição (NFR8.6). Não há rastreio distribuído novo.
- **Painel:** a etapa de observabilidade acrescenta, ao painel de hoje, um widget com `scanner_trend_reads_total` por resultado, a razão de `NO_REFERENCE` e o p95 das duas rotas do scanner. Não há painel novo.

## Assumptions & Open Questions

- [assumption] Tokens recém-listados nunca têm 24 h de amostras, então entram na razão `NO_REFERENCE` sem falha da coleta. O limite de 50% do alarme candidato é provisório: a etapa de observabilidade mede a razão normal nos primeiros dias depois da publicação e ajusta o limite, ou passa a excluir da razão os tokens com menos de 24 h de idade.
