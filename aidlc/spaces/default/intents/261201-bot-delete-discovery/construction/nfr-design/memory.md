<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs. Add observations at the review step, not by editing here directly.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->
- 2026-12-04T10:33:51Z — [unit u3-real-discovery] Q1: a recusa sem aceite vai pelo executor de recusas da U2 (renomeado BotRefusalAuditExecutor) e nunca muda a resposta; corrige a BR1.8 do Functional Design, que pedia 503 na falha da auditoria.

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->
- 2026-12-04T19:40:00Z — [unit u4-real-close-delete] um recibo de fim do pedido (real_close_outcome) só para a auditoria e a métrica saírem uma vez; a situação continua calculada das ordens e dos itens, e o recibo nunca decide nada.

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
- 2026-12-05T19:25:00Z — [unit u5-admin-filter] decisão do fundador depois da revisão (READY, 1 Major): a regra U8ArchitectureTest.NO_LEDGER_PNL_OR_PAPER (AC7.4.2) ganha uma exceção estreita só para ledger.api.PaperFirstOrder (só a data da primeira ordem executada por bot, sem valor, token, quantidade nem conta); o resto do ledger, pnl e decision continua proibido ao admin. Levar ao plano de código, junto com: IdempotentOperation nova ADMIN_DEFAULT_FILTER_VERSION (escopo por tenant e administrador) e as duas ações novas em AuditActions com target e details sem dado pessoal.
