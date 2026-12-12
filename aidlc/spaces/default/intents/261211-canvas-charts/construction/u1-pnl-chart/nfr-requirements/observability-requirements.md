# Observabilidade — U1 `u1-pnl-chart`

Base:
- `inception/requirements-analysis/requirements.md` (NFR8);
- `construction/u1-pnl-chart/functional-design/rules.md` (BR3.5);
- `inception/contract-design/contract-summary.md` (C5, `PassOutcome`);
- as métricas Micrometer de hoje (por exemplo, `audit_job_duration` e `audit_job_deleted`);
- `project.md` (Corrections: CloudWatch Agent a cada 120 s, janelas dos alarmes).

## Métricas

| ID | Métrica (proposta; nome final no desenho não funcional) | Tipo | Rótulos |
|---|---|---|---|
| NFR8.1 | `charts_pass_runs_total` | contador | `pass` (`pnl`), `result` (`ok`, `failed`, `skipped_locked`) |
| NFR8.2 | `charts_pass_duration` | temporizador | `pass` |
| NFR8.3 | `charts_pass_points_written_total` | contador | `pass`, `status` (`KNOWN`, `UNKNOWN`) |
| NFR8.4 | `charts_pass_purged_rows_total` | contador | `pass` |
| NFR8.5 | `charts_pass_account_failures_total` | contador | `pass` |
| NFR8.6 | `charts_series_reads_total` | contador | `period`, `outcome` (`ok`, `rate_limited`, `error`) |

As métricas saem do `PassOutcome` e da rota. Nenhum rótulo carrega identificador de conta.

## Log

- **NFR8.7:** cada passada registra uma linha `INFO` no fim, com o nome, a duração e as contagens. Cada falha de conta registra uma linha `WARN`, com o nome da passada, o motivo e o identificador interno, nunca dado pessoal (NFR13.4). Uma falha da passada inteira registra `ERROR` com o motivo.
- **NFR8.8:** o log segue o formato estruturado de hoje, com o `correlationId` da passada.

## Alarmes candidatos (para a operação, sem publicação neste intent)

- **NFR8.9:** os dois alarmes ficam descritos para a etapa de observabilidade. Seguem as janelas da regra do projeto (leitura a cada 120 s; com dado ausente, janela de 240 s):
  - **passada sem execução:** nenhum `charts_pass_runs_total{result="ok"}` em 15 min;
  - **horas `UNKNOWN` demais:** a razão de pontos `UNKNOWN` sobre o total acima de 50% em 3 horas seguidas.

## SLI e SLO

- **NFR8.10:** são candidatos, a confirmar na etapa de observabilidade:
  - **SLI:** a fração das horas fechadas com retrato gravado (`KNOWN` ou `UNKNOWN`) para as contas elegíveis;
  - **SLO candidato:** 99% das horas em 30 dias corridos.

## Assumptions & Open Questions

- [assumption] Os nomes finais das métricas e os limiares dos alarmes são fixados no desenho não funcional e na etapa de observabilidade, sem mudar o que é medido.
