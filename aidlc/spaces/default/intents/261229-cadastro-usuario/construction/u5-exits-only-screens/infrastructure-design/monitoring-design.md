# Monitoramento: U5 `u5-exits-only-screens`

Fontes: `security-design.md`, `performance-design.md`, `logical-components.md`, `components.md`, `functional-spec.md` e `contract-summary.md` C2 e C4.

## Metrics & KPIs

| Metric | Source | Threshold | Why it matters |
|---|---|---|---|
| `memetrade_accounts{state}` | API, da U4 | — | quantas pessoas ainda veem as telas de só saída |
| `memetrade_registrations_completed_total{path="existing"}` | API, da U4 | — | as telas estão funcionando |
| `memetrade_registrations_refused_total{reason}` | API, da U1 e da U4 | — | motivo das recusas |

O app não envia métrica nem telemetria do navegador, como hoje.

## Alerts

| Alert | Condition | Severity | Routes to |
|---|---|---|---|
| nenhum novo | — | — | valem o da leitura da situação e o de erros das rotas |

## SLIs / SLOs

Nenhum novo.

## Logs & Tracing

O navegador escreve no console só o tipo da falha, nunca um valor. O erro na tela mantém o código para o suporte.
