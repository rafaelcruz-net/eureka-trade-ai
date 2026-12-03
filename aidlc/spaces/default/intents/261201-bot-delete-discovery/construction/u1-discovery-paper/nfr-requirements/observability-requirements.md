# Requisitos de observabilidade — U1 `u1-discovery-paper`

Conversa: português (Brasil). Data: 2026-12-02. Revisado depois da revisão 1 (R-06, R-09).

Os requisitos herdam o NFR5 do intent. A parte da exclusão (contagem de exclusões, desfazeres e recusas) fica com a U2. As métricas seguem o padrão de nomes das existentes (`snake_case`, sufixo `_total` nos contadores, como `real_own_holdings_unavailable_total`). Os rótulos possíveis são só `mode`, `kind` e `reason`, todos de valores fixos; nenhuma série leva id de bot, de tenant nem mint [Q4].

## Métricas

| ID | Métrica | Tipo | Rótulos | Origem |
|---|---|---|---|---|
| NFR5.1 | `discovery_selected_tokens` — quantidade de tokens selecionados por ciclo de bot em descoberta ou com regras | distribuição (0 a 10) | `mode`, `kind` (`DISCOVERY`, `CUSTOM_RULES`, `TOKENS`) | worker, fim da seleção (BR2.6) |
| NFR5.2 | `discovery_empty_cycles_total` — ciclos com zero tokens selecionados | contador | `mode`, `kind` | worker (BR2.6, BR2.8) |
| NFR5.3 | `discovery_bots_without_selection_24h` — bots em descoberta que estão `ACTIVE` sem interrupção há pelo menos 24 horas (desde a última passagem para `ACTIVE`) e que não tiveram nenhum ciclo com pelo menos 1 token selecionado nessas 24 horas | gauge | `mode` | worker, recalculado a cada 5 minutos pela tarefa de sistema de NFR3.11 [Q4] |
| NFR5.4 | `discovery_cycle_unavailable_total` — ciclos sem compra nova por falha na leitura do filtro ou da seleção | contador | `mode`, `reason` (`FILTER_UNAVAILABLE`, `LISTING_UNAVAILABLE`) | worker (NFR5.7) |
| NFR5.5 | `discovery_filter_mismatch_total` e `discovery_exit_only_buy_discarded_total` — divergência entre o filtro do banco e o do domínio, e compra descartada para mint `EXIT_ONLY` | contadores | `mode` | worker (NFR5.6, NFR5.8) |

Regras do gauge de NFR5.3: um bot pausado, parado, em `CLOSING_PENDING` ou que saiu da descoberta não conta; ao voltar para `ACTIVE`, a janela de 24 horas recomeça. Como o registro de ciclo é guardado por 30 dias, a janela de 24 horas sempre tem os registros de que precisa. Critério de aceite: teste de integração com relógio injetável e quatro bots: ativo há 1 hora com ciclos vazios (não conta), ativo há 25 horas com ciclos vazios (conta), ativo há 25 horas com um ciclo de 1 token há 3 horas (não conta), pausado há 2 horas depois de 30 horas de ciclos vazios (não conta). E teste do registro de métricas que confere os nomes, os tipos e que nenhuma série tem rótulo de bot, tenant ou mint.

## Alertas

Regras em `infra/observability/discovery-alerts.yml`.

| ID | Alerta | Condição | Severidade |
|---|---|---|---|
| NFR5.11 | `DiscoveryBotStarved` | `discovery_bots_without_selection_24h > 0` por 30 minutos; como o gauge só conta bots com 24 horas seguidas sem token, o alerta segue o NFR5 do intent (Q13) | aviso |
| NFR5.12 | `DiscoveryUnavailable` | `increase(discovery_cycle_unavailable_total[15m]) > 0` por 15 minutos seguidos | aviso |
| NFR5.13 | `DiscoveryFilterMismatch` | `increase(discovery_filter_mismatch_total[15m]) > 0` ou `increase(discovery_exit_only_buy_discarded_total[15m]) > 0` | aviso (é defeito: a correção ganha teste de regressão) |

Verificação das regras: na Code Generation, cada alerta ganha um caso em `infra/observability/tests/` (dispara e não dispara) e é conferido à mão com `promtool check rules` e `promtool test rules`, com a saída registrada no resumo do Build and Test. A CI de hoje roda só `promtool check rules` numa lista fixa de arquivos do `ci.yml` e não roda `promtool test rules`; incluir o arquivo novo nessa lista e rodar os testes das regras na CI é **pendência do responsável**, porque só ele altera `.github/workflows/` (`team.md`). O alarme equivalente no CloudWatch (leitura a cada 120 s, janelas de pelo menos 240 s para alarme com dado ausente, `project.md`) entra na IaC `infra/terraform/` nos estágios de operação deste intent (Observability Setup), antes da implantação na mainnet; a U1 não muda a IaC.

## Logs

| ID | Requisito | Critério de aceite |
|---|---|---|
| NFR5.14 | Uma linha de log por ciclo de bot em descoberta, no nível `DEBUG`, com `botId`, `mode`, `kind`, versão do filtro, quantidade selecionada e `correlationId`; falhas de NFR5.7 em `WARN` com o motivo; divergência de NFR5.6 em no máximo uma linha `WARN` por ciclo; compra descartada de NFR5.8 em `ERROR`, porque é defeito do motor. Nenhum dado pessoal nem segredo. | Teste de captura do appender. |

## Metas de nível de serviço

A U1 não cria SLO novo. O sinal de saúde da descoberta é `discovery_bots_without_selection_24h` igual a 0, e o de erro é `discovery_cycle_unavailable_total`; os SLOs do worker e da API seguem os do intent `261201-mainnet-beta-launch`.

## Sources

- `nfr-requirements-questions.md`: Q4 e o resumo confirmado [Q4].
- `reviews/review-01.md`: R-06, R-09.
- `inception/requirements-analysis/requirements.md`: NFR5.
- `construction/u1-discovery-paper/functional-design/rules.md`: BR2.5, BR2.6, BR2.7, BR2.8.
- Código lido: `bots/infra/OwnQuantityMetrics.java` (padrão de nomes e do gauge de bots presos), `infra/observability/*.yml`, `.github/workflows/ci.yml` (passo das regras de alerta).
- `aidlc/spaces/default/memory/project.md`: Corrections (CloudWatch a cada 120 s, janelas de 240 s); `team.md`: Way of Working (só o responsável altera os workflows).

## Assumptions & Open Questions

1. [assumption] O recálculo do gauge de NFR5.3 a cada 5 minutos é escolha deste estágio; o NFR Design pode encurtá-lo.
