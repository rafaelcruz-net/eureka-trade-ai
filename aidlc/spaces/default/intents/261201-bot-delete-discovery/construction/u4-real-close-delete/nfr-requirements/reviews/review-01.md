## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-04T19:19:30Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Major | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u4-real-close-delete/nfr-requirements/performance-requirements.md > NFR4.6 e tech-stack-decisions.md > linha "Job" | O job de encerramento não tem intervalo, trava entre instâncias nem custo de capacidade definidos. O `application-worker.yml` fixa o pool do agendador em 30 threads, uma por método `@Scheduled`, e o `RuntimeSettingsGuard` aceita só de 30 a 32 (o pool do banco do worker vai de 38 a 48). Um método novo e, se houver, um gauge novo levam a 31 ou 32 e exigem mexer no guard e no teste `RuntimeSettingsGuardWorkerCountTest`. O texto diz "job agendado existente", mas NFR4.5 diz que o job roda "separado do ciclo". Sem o intervalo de passagem, as metas NFR4.4 (10 tokens em 15 min) e NFR4.13 (espera de 10 min) não são verificáveis. | Dizer se o job é um método novo ou reaproveita um existente. Se for novo, fixar o intervalo (por exemplo o `queue-interval` de 200 ms, ou outro valor medido), o ShedLock ou o `SKIP LOCKED` usado, a contagem nova do pool do agendador e a faixa do `RuntimeSettingsGuard`. Incluir o teste de contagem entre os testes da Unit. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u4-real-close-delete/nfr-requirements/reliability-requirements.md > NFR10.1 | A migração fala em "origem `CLOSE_REQUEST` nas restrições de `real_order` e de `real_risk_evaluation`". No código, `real_order_origin_shape_ck` (0019) exige `origin = 'BOT'` com `bot_id` e sem `liquidation_id`, ou `USER_LIQUIDATION` com `liquidation_id`. A `real_risk_evaluation_bot_ck` (0018) e a `real_risk_evaluation_origin_ck` também precisam de atenção. Só acrescentar o valor ao `origin_ck` deixaria o INSERT recusado pela restrição de forma. | Listar cada restrição que muda: `real_order_origin_ck`, `real_order_origin_shape_ck` (CLOSE_REQUEST com `bot_id` e `close_request_id` e sem `liquidation_id`, lado SELL), `real_risk_evaluation_origin_ck` e `real_risk_evaluation_bot_ck`. Dizer como a coluna `close_request_id` fica ligada ao pedido, já que o expurgo de `real_order` existe. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u4-real-close-delete/nfr-requirements/security-requirements.md > NFR3.3 | O teste obrigatório do time exige que as tarefas em segundo plano também validem o tenant. NFR3.3 cita só as consultas do pedido, dos itens e da ordem em andamento, e não diz que o job lê o tenant do pedido (e não de outra fonte) ao criar a ordem e ao pedir a quantidade por `CloseQuantitySource.available(tenantId, botId, mint)`. | Acrescentar um teste: item de um pedido com tenant adulterado, ou bot de outra conta, não gera ordem nem leitura. Dizer que o job deriva o tenant do próprio pedido. | New |
| R-04 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u4-real-close-delete/nfr-requirements/reliability-requirements.md > NFR4.13 e NFR10.2 | A BR1.7 lista quatro motivos de espera (venda de outro, ordem do bot, `memetrade.real.enabled` desligado, guard `WAIT`). A flag nova `memetrade.real.close-requests.enabled` desligada depois de o pedido ser aceito não aparece como motivo. Também falta dizer que o REAL de uma instância pode estar ligado e o encerramento desligado em outra durante o rolling. Hoje o item não teria motivo definido nem teste. | Dizer que a flag nova desligada com pedido aberto entra como espera com o motivo `REAL_DISABLED`, ou outro código, e incluir o caso no teste de NFR4.13. | New |
| R-05 | Minor | aidlc/spaces/default/intents/261201-bot-delete-discovery/construction/u4-real-close-delete/nfr-requirements/traceability.json > NFR4 e NFR5 | O NFR4 do intent exige que a seleção da descoberta não aumente o ciclo em mais de 20%. O NFR5 pede métrica de exclusões e desfazeres e um alerta de 24 h sem token. Ambos estão marcados `OK` com alvos da U4 (NFR4.5 "sem piora acima dos limites atuais" e NFR5.1 a NFR5.6) que não repetem esses números. Não afeta a funcionalidade, mas o `OK` fica mais forte do que o texto. | Registrar no `traceability.json` que o limite de 20% e o alerta de 24 h são da U1 e da U3, ou citar o limite de 20% em NFR4.5. Dizer se a exclusão de bot REAL entra na contagem de exclusões da U2. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| Conferência manual de `traceability.json` | NFR1 a NFR11 estão listados; os alvos NFR1.1, NFR2.1, NFR3.1 a NFR3.10, NFR4.1 a NFR4.16, NFR5.1 a NFR5.6, NFR10.1 e NFR10.2 existem nos artefatos | Cobertura e IDs derivados consistentes. As marcações Deferred para NFR6 a NFR9 e N/A para NFR11 são coerentes com a Unit. |
| Alertas de `infra/observability/` | `RealExecutionAmbiguousOrder` usa `real_orders_ambiguous_oldest_seconds`; `RealOpsDivergenceOpen` usa `real_divergences_open`. Nenhum filtra por origem | A premissa de NFR5.6 se confirma no código. |
| Migração | A última é `0033-real-discovery-acceptance.sql`; `0034` está livre | A premissa do `tech-stack-decisions.md` se confirma. |
| `uq_real_order_bot_in_progress` e `uq_real_order_sale_in_progress` (0019) | Índices parciais por `bot_id` e por `(user_id, mint)` com `side = 'SELL'`, sem filtro de origem | Sustentam BR1.8 e a espera de NFR4.12. |
| `application-worker.yml` e `RuntimeSettingsGuard` | Pool do agendador 30, faixa 30 a 32 | Sustenta o achado Major sobre o job. |

### Summary

Os NFRs cobrem NFR1 a NFR11 com alvos mensuráveis e os testes obrigatórios de risco do time. As premissas sobre alertas, migração e índices se confirmam no código. O ponto a corrigir antes do desenho de infraestrutura é o job: o intervalo, o pool do agendador e a faixa do `RuntimeSettingsGuard` não estão definidos, o que deixa as metas de tempo sem base. Um Major e quatro Minor não bloqueiam o READY.
