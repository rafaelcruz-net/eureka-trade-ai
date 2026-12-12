# Desenho de observabilidade — U1 `u1-pnl-chart`

Base:
- `nfr-requirements/observability-requirements.md` (NFR8.1 a NFR8.10);
- `inception/contract-design/contract-summary.md` (C5, `PassOutcome`);
- as métricas Micrometer e o log estruturado de hoje;
- `project.md` (Corrections: CloudWatch Agent a cada 120 s, janelas dos alarmes).

## Métricas (Micrometer, nomes finais)

| ID | Nome | Tipo | Rótulos | Origem |
|---|---|---|---|---|
| NFR8.1 | `charts_pass_runs_total` | contador | `pass="pnl"`, `result="ok\|failed\|skipped_locked"` | `ChartSeriesScheduler`, a partir do `PassOutcome` |
| NFR8.2 | `charts_pass_duration` | temporizador | `pass` | `PassOutcome.durationMillis` |
| NFR8.3 | `charts_pass_points_written_total` | contador | `pass`, `status="KNOWN\|UNKNOWN"` | `knownWritten`, `unknownWritten` |
| NFR8.4 | `charts_pass_purged_rows_total` | contador | `pass` | `purgedRows` |
| NFR8.5 | `charts_pass_account_failures_total` | contador | `pass` | cada falha de conta |
| NFR8.6 | `charts_series_reads_total` | contador | `period="1D\|7D\|30D"`, `outcome="ok\|rate_limited\|invalid\|error"` | controlador da série |

Nenhum rótulo carrega identificador de conta, para não estourar a cardinalidade nem expor dado da conta. O CloudWatch Agent lê as métricas a cada 120 s, como hoje.

## Log estruturado (NFR8.7, NFR8.8)

- **Fim da passada:** uma linha `INFO`, `event=charts_pass_completed`, com `pass`, `durationMillis`, `knownWritten`, `unknownWritten`, `purgedRows`, `accountFailures` e `correlationId`.
- **Falha de conta:** uma linha `WARN`, `event=charts_pass_account_failed`, com `pass`, o identificador interno da conta (`userId`), o motivo (a classe da exceção e a mensagem sem dado sensível) e o `correlationId`.
- **Falha da passada inteira:** uma linha `ERROR`, `event=charts_pass_failed`.
- **Correlação:** cada passada gera um `correlationId` próprio e o coloca no MDC durante a execução. A rota usa o `correlationId` da requisição, como hoje.

## Alarmes descritos para a etapa de observabilidade (NFR8.9)

| Alarme | Condição | Janela |
|---|---|---|
| Passada parada | soma de `charts_pass_runs_total{result="ok"}` igual a zero | 3 períodos de 300 s, que tratam dado ausente como violação (pelo menos 240 s, pela regra do projeto) |
| Horas `UNKNOWN` demais | razão de `charts_pass_points_written_total{status="UNKNOWN"}` sobre o total acima de 0,5 | 3 horas seguidas |
| Passada lenta | p95 de `charts_pass_duration` acima de 4 min | 3 períodos de 300 s |

Os alarmes ficam só descritos. A publicação e o roteiro de cada alarme são da etapa de observabilidade, sem publicação neste intent.

## SLI e SLO (NFR8.10)

- **SLI:** horas fechadas com retrato gravado sobre as horas fechadas esperadas, para as contas elegíveis, calculado por consulta na própria tabela.
- **SLO candidato:** 99% em 30 dias corridos, confirmado na etapa de observabilidade.

## Painel

- A etapa de observabilidade monta um widget com as quatro métricas da passada, ao lado dos jobs de hoje. Não há painel novo neste intent.

## Assumptions & Open Questions

None.
