<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs. Add observations at the review step, not by editing here directly.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->
- 2026-12-14T20:12:18Z — U2 u2-scanner-painel: a busca é parâmetro opcional numa rota de hoje, sem recurso AWS, tabela, índice, métrica nem alarme; o único trabalho de infraestrutura é o texto pronto do load-test.yml (opção charts) e do ci.yml (node:test), mais o portão de carga no SHA final.

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->
- 2026-12-14T20:12:18Z — U2: o comando `node --test scripts/load/` do NFR5.1 falha no Node 24 (pasta vira teste que falha); o texto pronto usa `node --test 'scripts/load/*.test.mjs'`, conferido localmente com 141 testes verdes. O parity.test.ts do NFR1.3 fica em apps/admin, não em apps/web.

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->
- 2026-12-14T20:12:18Z — U2: passo node:test no job frontend (já tem o Node do .nvmrc) em vez de job novo: nenhuma ação, permissão nem job novo; o passo roda todos os cenários de scripts/load, porque são funções puras de menos de 1 s.

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
- 2026-12-14T20:12:18Z — U2: nenhuma pergunta aberta; o rastro do termo no log de acesso do ALB (90 dias) é risco aceito pelo fundador (Q3 da nfr-requirements) e mascará-lo é infraestrutura fora deste intent.
