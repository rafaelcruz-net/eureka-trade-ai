<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs. Add observations at the review step, not by editing here directly.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->
- 2026-12-10T12:00:00Z — a base anterior (2026-12-06) descrevia os apps antes do redesenho; as seções antigas ficaram como registro e as novas "2026-12-10" descrevem o estado atual, em vez de reescrever a prosa anterior.

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->
- 2026-12-10T12:00:00Z — dois componentes novos no inventário (`web-ui-kit`, `admin-ui-kit`) para o kit shadcn/ui, que não existia na varredura anterior.

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->
- 2026-12-10T12:00:00Z — `shallow.paths` manteve a lista anterior sem acréscimos: os caminhos só percorridos nesta execução já estavam nela, e os analisados a fundo são os mesmos da execução anterior (reverificados).

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
- 2026-12-10T12:00:00Z — como aplicar o tema antes da primeira pintura sem `dangerouslySetInnerHTML` (barrado por `react/no-danger`) e sem pasta `public/`; e se `contrast.ts` passa a ler as duas paletas — decisões para o desenho funcional.
