# Monitoramento: U1 `u1-registration-skeleton`

Fontes: `observability-design.md`, `reliability-design.md` RD-6, `security-design.md` SD-3 e SD-6, `logical-components.md`, `functional-spec.md` F2, F3 e F8, `components.md` e `contract-summary.md` C11.

## Metrics & KPIs

| Metric | Source | Threshold | Why it matters |
|---|---|---|---|
| `memetrade_registrations_completed_total{path}` | API | — | quantas pessoas entraram |
| `memetrade_registrations_refused_total{reason}` | API | — | onde as pessoas param |
| `memetrade_registration_cpf_decrypt_failures_total` | API | qualquer aumento, na U3 | chave errada ou dado adulterado |
| Métrica HTTP de hoje, nas duas rotas | API | — | erros e tempo |

As métricas saem no endereço de gestão de hoje, porta 8081, que não é público.

## Alerts

| Alert | Condition | Severity | Routes to |
|---|---|---|---|
| Falha ao decifrar CPF | qualquer aumento | alta | e-mail do fundador; a regra entra na U3 |

Nenhuma regra entra nesta Unit, porque nenhuma rota lê o CPF ainda.

## SLIs / SLOs

| SLI | SLO target | Measurement window |
|---|---|---|
| Conferência e criação sem 5xx | 99,5% | 30 dias corridos |
| Leitura do CPF sem falha | 100% | 30 dias corridos |

A medição começa quando o cadastro for ligado na mainnet.

## Logs & Tracing

- Uma linha por conferência e uma por recusa na criação com convite: modelo da rota, resultado ou motivo, e correlação.
- O `verify.sh` procura nos logs, inclusive no do `postgres`, o CPF, com e sem pontuação, o nome e o e-mail de teste, e falha se achar.
- Sem rastreamento distribuído e sem painel novos.
