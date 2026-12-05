<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs. Add observations at the review step, not by editing here directly.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->
- 2026-12-04T03:29:43Z — [unit u3-real-discovery] a Q3 dizia que as métricas da descoberta ganham a etiqueta do modo; no código (DiscoveryMetrics) elas já a têm, então a U3 só passa a publicar valores REAL e acrescenta os contadores do aceite.

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->
- 2026-12-04T18:30:00Z — [unit u4-real-close-delete] a flag nova do encerramento (Q1) protege a imagem anterior no rolling, ao custo de um piso de rollback: depois da primeira ordem CLOSE_REQUEST o rollback não volta para antes da U4.

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
- 2026-12-03T17:33:45Z — [unit u2-bot-deletion] a revisão 2 deixou aberto um Major: a auditoria síncrona do TENANT_MISMATCH de excluir/desfazer faz o 404 de outra conta demorar mais que o de id inexistente (contra NFR3.4), e as escritas competem pelas 2 conexões do pool pnl-mismatch-audit; o NFR Design resolve (escrita fora da thread do pedido ou custo igual nos dois casos, e o tamanho do pool).
- 2026-12-05T19:13:00Z — [unit u5-admin-filter] a revisão (READY) deixou para o NFR Design: escolher o padrão da auditoria das recusas do filtro (REQUIRES_NEW síncrono próprio do administration, garantido ou melhor esforço, e a resposta quando a auditoria da recusa falha); mapear "primeira ordem executada" para os status de paper_order (FILLED/PARTIALLY_FILLED, e qual instante); o índice paper_order_bot_created_idx já existe (sem migração); um teste de idempotência por tipo de recusa; e a janela recontagem-gravação vai para a pessoa confirmar.
