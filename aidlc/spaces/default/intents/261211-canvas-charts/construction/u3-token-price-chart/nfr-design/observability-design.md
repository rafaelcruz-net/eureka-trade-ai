# Desenho de observabilidade — U3 `u3-token-price-chart`

Base:
- `nfr-requirements/observability-requirements.md` (NFR8.1 a NFR8.11, Q2 de NFR Requirements);
- `functional-design/entities.md` (`PassOutcome`) e `rules.md` (BR1.8, BR6.1);
- `inception/contract-design/contract-summary.md` (C4, C5);
- `nfr-design-questions.md` (nomes finais, onde cada leitura é contada, o medidor da idade e o evento do orçamento);
- no código: o `ChartSeriesScheduler` (publica as `charts_pass_*` e os eventos `charts_pass_completed` e `charts_pass_failed` a partir do `PassOutcome`), o `ScannerRateLimitFilter` (`scanner_rate_limited_total`), o `scanner_trend_reads_total` da U2 e o `http_server_requests` do Actuator;
- `project.md` (Corrections: CloudWatch Agent a cada 120 s; alarme que dispara com dado ausente em janelas múltiplas de 240 s, os demais em pelo menos 180 s) e `team.md` (Deployment: alarmes dos jobs novos em `infra/observability/` e no CloudWatch nos estágios de operação deste intent).

## Métricas (Micrometer, nomes finais)

| ID | Nome exportado | Tipo | Rótulos | Origem |
|---|---|---|---|---|
| NFR8.1 | `charts_pass_runs_total` (existe) | contador | `pass="price"`, `result="ok\|failed\|skipped_locked"` | `ChartSeriesScheduler`, a partir do `PassOutcome` |
| NFR8.2 | `charts_pass_duration_seconds` (existe, temporizador `charts_pass_duration`) | temporizador | `pass="price"` | `PassOutcome.durationMillis` |
| NFR8.3 | `charts_pass_points_written_total` (existe) | contador | `pass="price"`, `status="KNOWN\|UNKNOWN"` | `knownWritten`, `unknownWritten`, somando as horas da passada |
| NFR8.4 | `charts_pass_purged_rows_total` (existe) | contador | `pass="price"` | `purgedRows` |
| NFR8.5 | `charts_price_latest_hour_age_seconds` (nova; nome Micrometer `charts.price.latest.hour.age`) | medidor | nenhum | componente do medidor no worker (abaixo) |
| NFR8.6 | `charts_price_reads_total` (nova) | contador | `window="1h\|4h\|1D\|none"`, `outcome="ok\|not_found\|rate_limited\|invalid\|error"` | ver "Onde cada leitura é contada" |
| NFR8.7 | `http_server_requests` (existe) | temporizador | os de hoje; o `uri` é o modelo `/api/v1/tokens/{chain}/{mint}/price-history`, sem a query | Actuator |

- **Sem código novo no agendador:** as métricas de NFR8.1 a NFR8.4 saem do `PassOutcome`. O `charts_pass_account_failures_total{pass="price"}` também aparece e fica sempre em zero, porque a passada do preço não tem contas.
- **Rótulos só de enum:** nenhum rótulo leva o token, o mint, a janela recebida sem validação nem a conta (NFR13.2). A latência por janela (p95 de NFR1.1) sai do cenário de carga e de `http_server_requests`, sem métrica nova.
- **Leitura:** o CloudWatch Agent lê as métricas a cada 120 s, como hoje.

### Medidor da idade da hora mais recente (NFR8.5) [Q2 de NFR Requirements]

- **Componente:** um componente do `marketdata.infra` só no worker (por exemplo, `LatestPriceHourTracker`) guarda o último `L` conhecido. A `HourlyPricePass` o atualiza no fim de toda passada, inclusive `skipped_locked`, por uma consulta pontual no índice da hora, para uma instância sem a trava nunca publicar uma idade falsa.
- **Valor na leitura da métrica:** `agora − (L + 1 h)` em segundos, com o relógio injetável, calculado quando o Micrometer lê o medidor. Assim a idade cresce mesmo com a passada parada.
- **Tabela vazia:** o medidor só é registrado depois do primeiro `L` conhecido; antes disso, não publica valor, e o alarme de passada sem execução cobre o caso.
- **Regime normal:** de cerca de 5 min a 1 h 10 min (a hora `H` só é gravável em `H + 1 h 5 min`, e a passada roda a cada 5 min).

### Onde cada leitura é contada (NFR8.6)

| `outcome` | Onde | `window` |
|---|---|---|
| `rate_limited` | `ScannerRateLimitFilter`, só quando o caminho casa com o padrão da série de preço | o valor recebido, se for exatamente `1h`, `4h` ou `1D`; senão `none` |
| `invalid` | validação do `TokenPriceHistoryController` | a janela validada; `none` quando a janela é o campo inválido ou ainda não foi validada |
| `ok`, `not_found`, `error` | `TokenPriceHistoryController`, depois de `series` (`not_found` para o `Optional` vazio, `error` para a `PriceHistoryUnavailableException`) | a janela validada |

## Log estruturado (NFR8.8, NFR8.9)

- **Fim e falha da passada:** os eventos de hoje do agendador, sem mudança: `charts_pass_completed` (`INFO`, com `pass=price`, a duração e as contagens) e `charts_pass_failed` (com `pass=price` e a classe da exceção). A própria passada, ao capturar a falha, registra o nome da passada e a classe da exceção, sem mensagem com dado.
- **Orçamento esgotado:** `INFO`, `event=charts_price_pass_deferred`, com `pass=price`, `hoursDeferred` e `correlationId`, sem marcar falha. Vale também para a limpeza interrompida (`purgeDeferred=true`).
- **Recuperação ou limpeza com mais de um passo:** `INFO`, `event=charts_price_pass_catchup`, só quando a passada gravou mais de uma hora ou apagou mais de um lote, com `hoursWritten`, `slowestHourMillis`, `purgeBatches`, `slowestPurgeBatchMillis` e `correlationId`. É a fonte da hora mais lenta e do lote mais lento no relatório do cenário de carga (NFR1.4, NFR7.4). No regime normal (uma hora e um lote por passada) a linha não aparece, então ela não aumenta o volume de log.
- **Leitura:** um estouro do tempo máximo ou uma falha do banco registra `WARN`, `event=charts_price_read_failed`, com `reason="timeout"` (SQLState `57014`) ou `reason="database"`, a classe da exceção e o `correlationId`. Um `400`, um `404 TOKEN_NOT_FOUND` e um `429` não geram linha além da contagem de NFR8.6 (o `INFO` de hoje do filtro para o `429` continua, só com o nome do grupo).
- **Nada sensível:** nenhuma linha leva o token pedido, o valor de um parâmetro inválido, SQL, identificador de conta nem dado pessoal.
- **Correlação:** cada passada usa o `correlationId` que o agendador põe no MDC; a rota usa o da requisição. Formato estruturado de hoje.

## Alarmes (regras entregues pelos estágios de operação deste intent) (NFR8.10) [Q2 de NFR Requirements]

As regras entram em `infra/observability/` (conferidas pelo `promtool check rules` do job `backend`) e no CloudWatch, nos estágios de operação deste intent. Formas propostas:

| Alarme | Regra do Prometheus (ilustrativa) | CloudWatch | Dado ausente |
|---|---|---|---|
| Falha repetida | `increase(charts_pass_runs_total{pass="price",result="failed"}[10m]) >= 2` | soma em período de 600 s, limite 2 | não é violação |
| Passada sem execução | `(increase(charts_pass_runs_total{pass="price",result="ok"}[15m]) == 0) or absent(charts_pass_runs_total{pass="price",result="ok"})` | soma em 4 períodos de 240 s (960 s, cobrindo os 15 min), limite 0 | é violação (cobre o worker parado e a tabela vazia sem passada) |
| `1D` atrasado | `charts_price_latest_hour_age_seconds > 7200` com `for: 4m` | máximo acima de 7 200 em período de 240 s | não é violação (o alarme anterior cobre o worker parado) |

- O `1D` atrasado pega a hora que falha sempre e a passada que roda sem gravar, mesmo quando as passadas não contam falha. Depois de um worker parado por várias horas, ele continua ativo até a recuperação alcançar o presente, o que corresponde a um `1D` de fato atrasado.
- O roteiro de resposta de cada alarme entra no runbook nos estágios de operação.

## SLI e SLO candidatos (NFR8.11)

- **SLI da passada:** fração do tempo com `charts_price_latest_hour_age_seconds` ≤ 2 h; **SLO candidato:** 99% em 30 dias corridos.
- **SLI da leitura:** `ok / (ok + error)` em `charts_price_reads_total`; o `not_found`, o `invalid` e o `rate_limited` ficam fora, porque não são falha do serviço; **SLO candidato:** 99% em 30 dias corridos.
- Os dois são confirmados na etapa de observabilidade.

## Painel

- A etapa de observabilidade acrescenta, ao widget das passadas da U1, as linhas `pass="price"` (execuções, duração, pontos e linhas apagadas), o medidor da idade e `charts_price_reads_total` por resultado e janela, ao lado do p95 da rota. Não há painel novo neste intent.

## Assumptions & Open Questions

None.
