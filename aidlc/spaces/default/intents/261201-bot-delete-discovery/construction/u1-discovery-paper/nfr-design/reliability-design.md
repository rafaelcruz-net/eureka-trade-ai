# Desenho de confiabilidade e de entrega — U1 `u1-discovery-paper`

Conversa: português (Brasil). Data: 2026-12-02.

## RD-1 — Fluxo do ciclo com a seleção

```mermaid
flowchart TD
  A[run: leitura prévia readOnly, timeout 1 s] -->|Read| B[transação do ciclo: trava o bot]
  A -->|Unavailable| B
  B --> C{versão do bot igual à lida?}
  C -->|não| D[SELECTION_CHANGED: só EXIT_ONLY]
  C -->|sim| E{snapshot Read?}
  E -->|não| F[FILTER/LISTING_UNAVAILABLE: só EXIT_ONLY]
  E -->|sim| G[decision confere regras, top 10, EXIT_ONLY das posições]
  D --> H[decisão, barreira, execução, registro do ciclo na mesma transação]
  F --> H
  G --> H
```

Texto alternativo: a leitura prévia acontece fora da transação; dentro dela, o ciclo trava o bot, confere a versão e, se a leitura falhou ou a seleção mudou, só avalia saídas; tudo é gravado junto.

| ID | Desenho |
|---|---|
| NFR5.6 | `decision.api.SelectionInput(candidates, rules, snapshotAt, openPositions)`; o `decision` reaplica as regras e a exclusão de `unknown` e velho com o `FieldResolver` (via `MarketDataQuery`) no mesmo `snapshotAt` da leitura. Recusa conta em `discovery_filter_mismatch_total` e gera no máximo uma linha `WARN` por ciclo. |
| NFR5.7 | `SelectionSnapshot.Unavailable(FILTER_UNAVAILABLE | LISTING_UNAVAILABLE)` quando a leitura prévia lança exceção ou estoura 1 s; a transação de escrita nunca vê a falha, então não fica abortada. Sem cache entre ciclos. |
| NFR5.7 (Q2) | A leitura prévia guarda uma impressão da seleção (`SelectionFingerprint`: `kind`, regras, mints e, em `DISCOVERY`, a versão do filtro usada). Dentro da transação, depois de `locks.lockBot`, o ciclo calcula a impressão de novo a partir do bot travado. Ele não usa a versão da linha, que sobe em qualquer regravação do bot. Se a impressão mudou, o ciclo usa `SELECTION_CHANGED` e só avalia saídas. Esse motivo conta em `discovery_selection_changed_total`, separado de `discovery_cycle_unavailable_total`, para uma edição normal não disparar alerta. |
| NFR5.8 | O motor recebe cada mint marcado `SELECTED` ou `EXIT_ONLY`; um `BUY` para `EXIT_ONLY` é descartado antes da barreira, registrado em `ERROR` e contado em `discovery_exit_only_buy_discarded_total`. |
| NFR5.9 | `cycle_selection_record` é gravado pelo `decision` dentro da transação do ciclo; falha da transação desfaz tudo e segue o `failures.record` atual. |
| NFR5.10 | `PUT /selection` grava com `update bot ... where bot_id = :id and version = :expected`; 0 linhas → `409 BOT_CONFLICT`. |
| NFR6.1, NFR6.2 | Componentes do `apps/web`: `SelectionStep` (assistente), `BotFilterPanel` e `LastCycleTokens` (tela do bot), `EditSelectionDialog`; rótulos visíveis, foco visível, cor com texto; tabela em `TableScroll`; Jest com Testing Library e o spec de ponta a ponta em 360 px. |
| NFR7.1 | `Clock` injetado no `DiscoverySelectionReader`, no gravador do registro, no `BotCreationFact` e na `DiscoveryStarvationQuery`; regra ArchUnit atual de relógio cobre os pacotes novos. |
| NFR7.2 | Fixtures gravadas do scanner em `src/test/resources/discovery/`, mints sintéticos. |
| NFR8.1 | No plano da Code Generation, os testes da seleção (BR2.1, BR2.2, BR2.3, BR2.7, BR2.9) e do `SelectionValidator` vêm num passo antes do código. |
| NFR8.2 | Testes obrigatórios por risco nomeados: `DiscoveryNeverPicksUnknownTest`, `DiscoveryAtMostTenTest`, `SelectionTenantIsolationIT`, `SelectionModeSeparationIT`, `RealOffByDefaultSelectionIT`. |
| NFR9.1 | `openapi-guest.yaml` ganha `TokenSelection.kind`, `PUT /selection`, `GET /selection/last-cycle`, `GET /discovery/default-filter` e os três códigos de erro; `pnpm check:api` gera os tipos do `apps/web`. |
| NFR10.1 | Migrações novas: `market_token_resolved` (só a tabela; o preenchimento é o primeiro ciclo do refresher, PD-1), `default_filter_version` com a v1, `bot_creation_fact`, `cycle_selection_record`, `bot.active_since`, `kind` dentro do `token_selection` jsonb derivado pelos três casos da BR4.4. Teste de migração dos três casos. |

## Sources

- `nfr-design-questions.md`: Q2 [Q2].
- `nfr-requirements/reliability-requirements.md`: NFR5.6 a NFR5.10, NFR6 a NFR10.
- Código lido: `bots/worker/CycleRunner.java` (`run`, `cycle`, `lockBot`, `failures.record`), tabela `bot` em `0010-bots-decision.sql`.

## Assumptions & Open Questions

None.
