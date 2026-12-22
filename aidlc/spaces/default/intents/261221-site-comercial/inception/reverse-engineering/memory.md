<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->
- 2026-12-21T00:00:00Z — varredura focada (escolha do fundador): a cobertura profunda anterior de termos, telas legais e ADRs passou a superficial; a prosa anterior foi preservada.

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
- 2026-12-21T00:00:00Z — a finalidade "pedido de convite" e a contagem de visitas precisam de texto na política; o v4 foi aprovado na íntegra pelo advogado e a regra do catálogo diz que texto novo é pasta nova (v5 exige novo aceite). Decidir em requisitos.
- 2026-12-21T00:00:00Z — o `IdempotencyKeyFilter` exige `Idempotency-Key` em todo POST sob `/api/v1/`, o que impede o beacon por `sendBeacon` e força preflight de CORS; decidir o tratamento das rotas públicas do site.
- 2026-12-21T00:00:00Z — emitir convite exige um tenant ACTIVE e o convite não guarda e-mail; apagar o pedido ao emitir o convite pede um vínculo novo entre os dois.

