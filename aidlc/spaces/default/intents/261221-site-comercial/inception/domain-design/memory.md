<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->
- 2026-12-21T23:10:00Z — Terraform e textos prontos dos workflows não são componentes; US7.x e US8.x ficaram Deferred para infrastructure-design, ci-pipeline e code-generation.

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->
- 2026-12-21T23:10:00Z — o contador por e-mail em memória pode multiplicar o limite por réplica (ADR-006); aceito porque a API roda em uma réplica e o limite por IP continua.

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
- 2026-12-21T23:10:00Z — a emissão do identity precisa rodar dentro da transação da lista de espera; o desenho funcional confere se a auditoria pela saída permite isso sem mudança.
