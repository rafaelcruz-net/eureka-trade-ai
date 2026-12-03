<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs. Add observations at the review step, not by editing here directly.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->
- 2026-12-03T17:21:52Z — [unit u2-bot-deletion] sem rota de encerrar posições PAPER (Q1): parar um bot PAPER já encerra as posições e ele só chega a STOPPED com a conta fechada; a rota do contrato C2 fica inteira para a U4.
- 2026-12-03T17:21:52Z — [unit u2-bot-deletion] campo aditivo deletionKind na lista e na tela do bot, e reason/state/openPositions no ProblemDetail das recusas, para o diálogo abrir a variante certa sem rota nova.

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->
- 2026-12-03T17:21:52Z — [unit u2-bot-deletion] comando de escrita sobre bot excluído responde 409 BOT_CONFLICT e a leitura responde 404; assim quem perde a disputa com a exclusão recebe 409 (AC2.6.1) sem tornar o bot visível.

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
