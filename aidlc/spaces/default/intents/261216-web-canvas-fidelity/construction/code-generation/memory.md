<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs. Add observations at the review step, not by editing here directly.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->

- 2026-12-17T17:00:00Z — U2: o `LockOrderIT` falhou duas vezes na CI porque o banco de teste compartilhado acumulou cerca de 1.035 bots ativos deixados por outros testes, e o kill switch passou do teto de 100 mil eventos de auditoria da drenagem; corrigido com banco próprio (`OwnTestDatabase`). Candidato a lição: teste que varre todos os bots ou todas as contas (kill switch, jobs) roda num banco próprio.
- 2026-12-17T17:00:00Z — U2: o spec da fatia abriu o detalhe de muitos tokens nos dois temas e passou das 60 requisições por minuto do scanner (429). Candidato a lição: um spec de ponta a ponta acha o token pela busca (símbolo ou mint) em vez de percorrer as linhas, para caber no limite de requisições do scanner e não depender da ordem nem da página.
- 2026-12-17T17:00:00Z — U2: o run do `captures` da parte ficou para o run completo do fim do intent, por decisão do fundador ("Vamos seguir e o run completo será no final"), contra a prática de comparar por parte. Candidato a lição para o fim do intent.
- 2026-12-17T22:25:00Z — U3: a primeira CI (d0d593b) ficou vermelha por três causas: o `AccountRouteIT` tinha a lista fechada das chaves da conta e não esperava `createdAt`; o `check()` dos specs era interceptado pelo `<label>` sobre rádios `sr-only` (corrigido com o rádio cobrindo a pílula, `absolute inset-0 opacity-0`); e a tela de bots rolava 180 px para o lado em 360 px (grid sem `minmax(0,1fr)`). Candidato a lição: um rádio que um spec dirige com `check()` cobre a área clicável, nunca fica `sr-only` sob um `<label>` estilizado.
- 2026-12-17T22:25:00Z — U3: o spec `u7-ledger-pnl` esperava o bloco PAPER "vazio", mas o smoke da U5 roda antes e deixa um bot PAPER sem operações na mesma conta; o spec passou a conferir 0 ordens e total US$ 0,00 (773d177, CI 50158818015 verde). Candidato a lição: ao mudar o estado vazio de uma tela, conferir contra o texto de cada critério e contra o estado que os specs anteriores deixam na conta do smoke.

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
