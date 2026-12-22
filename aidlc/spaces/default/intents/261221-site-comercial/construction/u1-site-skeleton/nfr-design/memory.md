<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->
- 2026-12-22T01:10:00Z — os seis ajustes da revisão dos requisitos entram aqui: spec em apps/web (SD-13), alerta de falhas (OD-5), carga definida (PD-6), 100.000 pedidos na carga (CD-1), agendador 25 e cópias de 30 dias (CD-4, SD-7) e conferências corrigidas (SD-6, SD-11, SD-13).

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->
- 2026-12-22T01:10:00Z — NFR11.1 dizia "sem mudança em infra/terraform"; o valor do agendador precisa mudar lá, então a conferência virou "nenhum recurso novo" (CD-6), confirmada pelo fundador.

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
