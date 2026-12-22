<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->
- 2026-12-22T00:20:00Z — a rota desligada responde 404 (contrato), embora uma rota inexistente responda 401 sem sessão hoje.

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->
- 2026-12-22T01:00:00Z — o limite por e-mail do NFR4 saiu (Q3): a revisão mostrou que ele revela quem pediu na última hora.
- 2026-12-22T00:20:00Z — AC1.2.4 era impossível: o localStorage é separado por origem; corrigido em stories.md com a resposta Q2.

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->
- 2026-12-22T00:20:00Z — a chave de idempotência do pedido não é guardada, para não manter hash de e-mail por 24 h; o 409 sai do contrato.

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
- 2026-12-22T00:20:00Z — gerador do site, valor do alerta e lote da limpeza ficam para os estágios de NFR da U1.
