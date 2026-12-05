<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs. Add observations at the review step, not by editing here directly.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->
- 2026-12-05T23:12:04Z — loop-back 1 para a Code Generation da U5: três metas de log e correlationId (U5-NFR3.11, U5-NFR5.3, U5-NFR5.5) sem teste; plano de correção só com um IT de captura de log. As outras 29 Unverified têm etapa dona posterior. O traceability.json da U2 ainda aponta NFR3.8 e NFR5.7 para um caminho velho (o sensor mostra NFR3 e NFR5 descobertos); fica para o fundador decidir se reabre a U2 só para isso.

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
