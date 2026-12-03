# Requisitos de observabilidade — U2 `u2-bot-deletion`

O NFR5 do intent pede que a API publique a contagem de exclusões, desfazeres e recusas. Pela Q3, a exclusão não ganha alerta.

## Métricas

| ID | Métrica | Rótulos | Quando conta |
|---|---|---|---|
| NFR5.1 | `bot_deletions` (contador) | `outcome` = `MARKED` ou `HARD_DELETED`; `market` = `PAPER` ou `REAL` | depois do commit de uma exclusão com efeito; uma repetição sem efeito não conta |
| NFR5.2 | `bot_deletion_undos` (contador) | `outcome` = `UNDONE` ou `EXPIRED` | depois do desfazer com efeito, ou da recusa por janela vencida |
| NFR5.3 | `bot_deletion_refusals` (contador) | `reason` = `STATE_ACTIVE`, `STATE_PAUSED`, `STATE_CLOSING_PENDING`, `OPEN_POSITION`, `REAL_NOT_AVAILABLE`, `CONFLICT` ou `TENANT_MISMATCH`; `operation` = `DELETE` ou `UNDO` | toda recusa, todo 409 `BOT_CONFLICT` e toda tentativa contra bot de outra conta, de excluir ou desfazer, inclusive as que não viram evento pelo limite de uma hora (NFR3.7, NFR3.8) |
| NFR5.7 | `bot_deletion_audit_failures` (contador) | nenhum | uma escrita de auditoria de recusa ou de `TENANT_MISMATCH` que falhou (NFR3.8) |
| NFR5.4 | `bot_cycles_skipped_deleted` (contador, no worker) | nenhum | um ciclo despachado que encontrou o bot marcado (BR4.4) |

- Os nomes seguem o padrão das métricas existentes: snake_case, sem prefixo e no plural, como `discovery_starvation_query_failures`. Nenhum rótulo leva id de bot, de pessoa ou de tenant, para a cardinalidade continuar fixa.
- As métricas aparecem no `/actuator/prometheus` da API e do worker que já existem. Nenhuma regra nova em `infra/observability/` [Q3].

## Logs

| ID | Requisito |
|---|---|
| NFR5.5 | Cada exclusão, desfazer e recusa gera uma linha de log no nível INFO (WARN para `BOT_CONFLICT`), com `event`, `botId`, `market`, `outcome` ou `reason` e o `correlationId`. Sem nome do bot, carteira ou cabeçalhos. |
| NFR5.6 | O ciclo pulado por marca gera uma linha INFO `event=CYCLE_SKIPPED_DELETED botId=...`. |

## Alertas

Nenhum [Q3].

## Sources

- `nfr-requirements-questions.md`, Q3 [Q3].
- `inception/requirements-analysis/requirements.md`: NFR5.
- Código lido: `bots/infra/DiscoveryMetrics.java` e `OwnQuantityMetrics.java` (padrão de nomes).

## Assumptions & Open Questions

None.
