# Observabilidade — U3 `u3-token-price-chart`

Base:
- `inception/requirements-analysis/requirements.md` (NFR8);
- `construction/u3-token-price-chart/functional-design/entities.md` (`PassOutcome`) e `rules.md` (BR1.8, BR6.1);
- `inception/contract-design/contract-summary.md` (C4, C5);
- `construction/u1-pnl-chart/nfr-requirements/observability-requirements.md` (as métricas `charts_pass_*` e os alarmes candidatos) e `construction/u2-scanner-trend/nfr-requirements/observability-requirements.md` (o contador de leituras por resultado);
- o código de hoje: o `ChartSeriesScheduler` publica as métricas `charts_pass_*` e os eventos de log `charts_pass_completed` e `charts_pass_failed` a partir do `PassOutcome`; a métrica HTTP do Actuator (`http_server_requests`);
- `project.md` (Corrections: CloudWatch Agent a cada 120 s; alarme que dispara com dado ausente em janela de 240 s, os demais em pelo menos 180 s) e `team.md` (Deployment: alarmes dos jobs novos em `infra/observability/` e no CloudWatch nos estágios de operação deste intent);
- `nfr-requirements-questions.md` ("Já decidido", Q2).

## Métricas

| ID | Métrica (proposta; nome final no desenho não funcional) | Tipo | Rótulos |
|---|---|---|---|
| NFR8.1 | `charts_pass_runs_total` (já existe, publicada pelo agendador) | contador | `pass` (`price`), `result` (`ok`, `failed`, `skipped_locked`) |
| NFR8.2 | `charts_pass_duration` (já existe) | temporizador | `pass` (`price`) |
| NFR8.3 | `charts_pass_points_written_total` (já existe) | contador | `pass` (`price`), `status` (`KNOWN`, `UNKNOWN`), somando todas as horas gravadas na passada |
| NFR8.4 | `charts_pass_purged_rows_total` (já existe) | contador | `pass` (`price`) |
| NFR8.5 | `charts_price_latest_hour_age_seconds` (nova) | medidor | nenhum: a idade da hora mais recente gravada, `agora − (L + 1 h)`, em segundos |
| NFR8.6 | `charts_price_reads_total` (nova) | contador | `window` (`1h`, `4h`, `1D`, `none` quando a janela não chegou validada), `outcome` (`ok`, `not_found`, `rate_limited`, `invalid`, `error`) |
| NFR8.7 | `http_server_requests` (já existe) | temporizador | o de hoje: o `uri` é o modelo do endereço (`/api/v1/tokens/{chain}/{mint}/price-history`), sem a query, então o token nunca vira rótulo |

- As métricas de NFR8.1 a NFR8.4 saem do `PassOutcome` da passada do preço, sem código novo no agendador; o `charts_pass_account_failures_total` também é publicado com `pass="price"`, mas fica sempre em zero, porque a passada do preço não tem contas (BR6.1).
- **Medidor de NFR8.5:** o valor é calculado no instante da leitura da métrica, com o relógio injetável e o último `L` conhecido, para crescer mesmo com a passada parada. Toda instância do worker atualiza o `L` a cada passada, inclusive quando não pega a trava (`skipped_locked`), por uma consulta pontual no índice da hora, para uma instância sem a trava não publicar uma idade falsa. Com a tabela vazia, o medidor não publica valor, e o alarme de passada sem execução cobre esse caso. No regime normal a idade vai de cerca de 5 min a 1 h 10 min (a hora `H` só é gravável em `H + 1 h 5 min`, e a passada roda a cada 5 min) [Q2].
- Os rótulos são só esses enums: nunca o token, o mint, a janela recebida sem validação nem a conta (NFR13.2). A latência por janela (p95 de NFR1.1) sai do cenário de carga e de NFR8.7, sem métrica nova.

## Log

- **NFR8.8:** a passada segue os eventos de hoje do agendador: `charts_pass_completed` no fim, com o nome da passada, a duração e as contagens, e `charts_pass_failed` na falha, com o nome da passada e a classe da exceção (BR6.1). Quando o orçamento de tempo de NFR7.4 interrompe a recuperação, a passada registra uma linha `INFO` com o nome da passada e quantas horas ficaram para a próxima, sem marcar falha. Na leitura, um estouro do tempo máximo ou uma falha do banco registra uma linha `WARN` com o motivo e o `correlationId`; um `400`, um `404 TOKEN_NOT_FOUND` e um `429` não geram linha além da contagem de NFR8.6. Nenhuma linha leva o token pedido, o valor de um parâmetro inválido, identificador de conta nem dado pessoal.
- **NFR8.9:** o log segue o formato estruturado de hoje, com o `correlationId` da requisição ou da passada.

## Alarmes (regras entregues pelos estágios de operação deste intent)

- **NFR8.10:** três alarmes, no padrão da U1, nas regras de `infra/observability/` (conferidas pelo `promtool check rules` do job `backend`) e no CloudWatch, nos estágios de operação deste intent (`team.md`, Deployment), com as janelas da regra do projeto (leitura a cada 120 s; com dado ausente, janela de 240 s; os demais, pelo menos 180 s) [Q2]:
  - **falha repetida:** `charts_pass_runs_total{pass="price",result="failed"}` subiu em duas passadas seguidas (janela de 10 min);
  - **passada sem execução:** nenhum `charts_pass_runs_total{pass="price",result="ok"}` em 15 min; dado ausente conta como violação (cobre o worker parado e a tabela vazia sem passada);
  - **`1D` atrasado:** `charts_price_latest_hour_age_seconds` acima de 2 h (7 200 s) por 240 s. Ele pega a hora que falha sempre e a passada que roda sem gravar, mesmo quando as passadas não contam falha; depois de um worker parado por várias horas, o alarme continua ativo até a recuperação alcançar o presente, o que corresponde a um `1D` de fato atrasado.

## SLI e SLO

- **NFR8.11:** são candidatos, a confirmar na etapa de observabilidade:
  - **SLI da passada:** a fração do tempo com `charts_price_latest_hour_age_seconds` ≤ 2 h; **SLO candidato:** 99% em 30 dias corridos;
  - **SLI da leitura:** `ok / (ok + error)` em `charts_price_reads_total` (o `not_found`, o `invalid` e o `rate_limited` ficam fora, porque não são falha do serviço); **SLO candidato:** 99% em 30 dias corridos.

## Assumptions & Open Questions

- [assumption] Os nomes finais das métricas novas (`charts_price_latest_hour_age_seconds`, `charts_price_reads_total`) são fixados no desenho não funcional, sem mudar o que é medido; os limiares dos três alarmes já estão decididos [Q2], e o SLO fica para a etapa de observabilidade.
