# Requisitos de observabilidade — U3 `u3-real-discovery`

As métricas da descoberta da U1 (`discovery_selected_tokens`, `discovery_empty_cycles`, `discovery_cycle_unavailable` e as demais) já levam a etiqueta `mode`. Na U3 elas passam a receber valores `REAL`, sem métrica nova para isso. Entram só os contadores do aceite [Q3].

## Métricas

| ID | Métrica | Etiquetas | Critério de aceite mensurável |
|---|---|---|---|
| NFR5.1 | `discovery_selected_tokens` e `discovery_empty_cycles` também para bot REAL em descoberta | `mode=REAL`, `kind=DISCOVERY` | Um teste de integração do ciclo REAL em descoberta mostra as duas métricas com `mode=REAL`. |
| NFR5.2 | Ciclos com `BLOCKLIST_UNAVAILABLE`, pela métrica existente `discovery_cycle_unavailable` | `mode=REAL`, `reason=BLOCKLIST_UNAVAILABLE` | Um teste com a leitura da lista falhando incrementa a métrica com essa razão. |
| NFR5.3 | Contador novo dos aceites gravados e contador novo das recusas por falta do aceite, no padrão de nomes da U2 | aceites: `origin` (`WIZARD_VALIDATE` ou `EDIT_SELECTION`); recusas: `route` | Um teste por origem e por rota. As recusas contam todas, também as que a auditoria não grava (NFR3.7). |
| NFR5.4 | Contagem dos tokens tirados pela lista de bloqueio, como um sumário por ciclo | `mode=REAL` | Um teste com 3 bloqueados que passam no filtro registra 3 no sumário e no registro do ciclo (BR2.6). |

## Logs

- **Log do ciclo** de um bot REAL em descoberta: leva `botId`, o estado da leitura e `blockedRemoved`. Nunca leva mints bloqueados, o motivo nem o autor de um bloqueio (NFR3.8).
- **Log do aceite e da recusa:** leva só `botId`, a origem ou a rota e o resultado.

## Alertas

- Nenhum alerta novo na U3 [Q3].
- O alerta de 24 horas sem token selecionado, da U5, passa a cobrir também o bot REAL em descoberta, porque se baseia em `discovery_selected_tokens` sem filtrar o modo. A U5 confere isso quando escrever a regra.

## Sources

- `nfr-requirements-questions.md`, Q3 [Q3].
- `inception/requirements-analysis/requirements.md`: NFR5.
- Código lido: `apps/api/src/main/java/com/memetrade/bots/infra/DiscoveryMetrics.java` (métricas com a etiqueta `mode`).

## Assumptions & Open Questions

1. [assumption] A pergunta Q3 dizia que as métricas da U1 "ganham a etiqueta do modo". No código, elas já a têm. A U3 só passa a publicar os valores do REAL.
