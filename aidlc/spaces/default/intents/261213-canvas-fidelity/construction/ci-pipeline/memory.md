<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs. Add observations at the review step, not by editing here directly.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->
- 2026-12-15T23:30:00Z — o pedido do brief de que o team.md diz que o check:bundle roda no job frontend não confere ao pé da letra: o team.md só lista o guest-bundle-test.mjs entre os testes que continuam verdes; quem pede a CI é o AC1.6.13. Registrado no ci-config.md.

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->
- 2026-12-15T23:30:00Z — escrevi também verification/phase-check-construction.md (passo 5 do arquivo do estágio), além dos três artefatos do brief; nenhum workflow, código ou verify.sh foi mudado e nada foi commitado.

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->
- 2026-12-15T23:30:00Z — o texto (c) usa next build sem --no-lint, para ser o mesmo build da imagem; custa uns 10 s a mais, e o custo total estimado é de 1 a 1,5 min de Actions por run do ci, sem aumentar o tempo total (o backend leva 35 min).

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
- 2026-12-15T23:30:00Z — Q2 (check:bundle no ci.yml) ficou sem resposta por ser decisão de segurança; recomendação A registrada no arquivo.
