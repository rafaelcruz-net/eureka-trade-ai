<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs. Add observations at the review step, not by editing here directly.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->
- 2026-12-01T18:44:14Z — Correção da regra Forbidden de 2026-11-21 (Q4) sobre a devnet: desde o intent 261201-mainnet-beta-launch não existe devnet na AWS, e a pré-produção é o ambiente local, a CI, o load-test e uma janela na mainnet com o REAL desligado; a parte "a devnet fica para os testes do fundador e a pré-produção" deixa de valer, e o primeiro teste com rede real é a carteira do fundador na mainnet com teto baixo. O fundador recusou um bot na rede devnet dentro da mainnet, porque a Jupiter não roda na devnet e misturar redes no REAL é risco novo.

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
