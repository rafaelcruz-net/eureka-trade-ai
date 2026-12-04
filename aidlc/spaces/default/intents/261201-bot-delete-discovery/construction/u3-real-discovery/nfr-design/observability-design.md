# Desenho de observabilidade — U3 `u3-real-discovery`

## OD-1 — Métricas

| Requisito | Métrica | Onde é publicada |
|---|---|---|
| NFR5.1 | `discovery_selected_tokens` e `discovery_empty_cycles`, com `mode=REAL` e `kind=DISCOVERY` | `DiscoveryMetrics` atual, no worker; nenhuma mudança de código além de o ciclo REAL em descoberta passar a chamá-la |
| NFR5.2 | `discovery_cycle_unavailable{mode="REAL", reason="BLOCKLIST_UNAVAILABLE"}` | `DiscoveryMetrics`, com o valor novo da razão |
| NFR5.3 | `bot_real_discovery_acceptances{origin}` e `bot_real_discovery_acceptance_refusals{route}`, contadores novos | `RealDiscoveryAcceptanceMetrics`, no `bots.infra`, na API, no padrão de nomes de `BotDeletionMetrics` |
| NFR5.4 | `discovery_blocked_removed{mode="REAL"}`, sumário por ciclo | `DiscoveryMetrics`, ao gravar o registro do ciclo |
| SD-2 | `bot_deletion_audit_failures{cause, operation}`: a métrica existente ganha a etiqueta `operation` | `BotRefusalAuditExecutor` |

As recusas contam todas na métrica, também as que a auditoria não grava por causa do limite de uma por hora.

## OD-2 — Logs

- **Ciclo REAL em descoberta.** Uma linha INFO `Discovery selection: botId={}, mode=REAL, status={}, selected={}, blockedRemoved={}`, sem mints, motivo nem autor de bloqueio.
- **Aceite.** `Real discovery acceptance recorded: botId={}, origin={}`.
- **Recusa.** `Real discovery acceptance missing: botId={}, route={}`.
- **Perda de auditoria.** Log ERROR `BOT_REFUSAL_AUDIT_FAILED`, com a causa e o nome simples da classe.
- **Teste.** O teste de log da U1 ganha um motivo de bloqueio semeado e um nome de bot e confere que nenhum dos dois aparece (NFR3.8).

## OD-3 — Alertas e painel

- Nenhum alerta novo [Q3 dos requisitos].
- A regra de 24 horas sem token, da U5, deve usar `discovery_selected_tokens` sem filtrar o modo. Essa nota fica para a U5 no `logical-components.md`.
- O painel do worker ganha o modo como filtro nos gráficos da descoberta.

## Sources

- `construction/u3-real-discovery/nfr-requirements/observability-requirements.md`: NFR5.1 a NFR5.4.
- Código lido: `bots/infra/DiscoveryMetrics.java` e `bots/infra/BotDeletionMetrics.java`.

## Assumptions & Open Questions

None.
