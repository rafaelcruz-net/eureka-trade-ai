<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->
- 2026-12-21T22:40:00Z — Q2 A: os NFR viraram critérios de aceite das histórias que afetam; infraestrutura e textos prontos ficaram como histórias do Fundador, com o valor na operação.

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->
- 2026-12-21T22:40:00Z — Q3 A acrescentou uma trava da rota do pedido de convite (US6.2) que não está no `requirements.md`; ela vem do ponto R-01 da revisão dos requisitos, aceito como risco na aprovação e fechado aqui por decisão do fundador.

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->
- 2026-12-21T22:40:00Z — a trava responde como rota inexistente em vez de 503: não revela a rota a quem a procura, ao custo de um erro menos explicativo, que o site nunca mostra porque só é publicado depois da aprovação.

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
