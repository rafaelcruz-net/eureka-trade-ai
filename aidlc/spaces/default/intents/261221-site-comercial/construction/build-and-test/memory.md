<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->
- 2026-12-25T04:29:05Z — as metas que pedem o smoke da publicação (U5-NFR1.5 e NFR1.6) ficaram Unverified, mesmo com a configuração verde: o provedor dos testes é simulado

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->
- 2026-12-25T04:29:05Z — os comandos da API das seis partes foram unidos num só; muitas classes se repetem entre eles

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->
- 2026-12-25T04:29:05Z — os testes de desempenho e de segurança ganharam instruções próprias, que a estratégia Standard não exige, porque o cenário de carga e a CSP são condições da publicação

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
- 2026-12-25T04:29:05Z — rodar agora a carga e as capturas ou deixá-las para antes da publicação; decisão do fundador
