<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->

- 2026-12-24T03:12:00Z — hash conferido com 43 caracteres mais `=`, mais estrito que o padrão do C8, para fechar o achado R-09

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->

- 2026-12-24T03:12:00Z — o papel de publicação ficou sem `s3:DeleteObject`, que o NFR1.7 aceitava, porque nenhum passo apaga

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->

- 2026-12-24T03:12:00Z — a forma da CSP fica repetida em `csp.ts` e no Terraform, para o plano parar se o build mudar

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
