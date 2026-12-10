<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs. Add observations at the review step, not by editing here directly.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->
- 2026-12-10T12:40:00Z — re-run: o team.md afirmado foi copiado sem mudança e só recebeu acréscimos marcados 261210-restyle-v2; a metodologia segue custom, com a troca de visual inteira nas "demais camadas" (test-after).

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->
- 2026-12-10T12:40:00Z — reescrita de duas frases afirmadas: "79 specs" vira referência sem número fixo (pendente Q4) e "Inter e JetBrains Mono" vira Plus Jakarta Sans e JetBrains Mono (decisão do canvas, C-06).

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->
- 2026-12-10T12:40:00Z — recomendado o script embutido com exceção estreita à react/no-danger num só arquivo, em vez de arquivo estático: evita um pedido à rede antes da pintura e a mudança no Dockerfile (sem public/), ao custo de abrir uma exceção numa regra de segurança (Q2).

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
- 2026-12-10T12:40:00Z — o captures.yml tem timeout-minutes: 90 e a viabilidade estimou 1,5 a 2 h com os dois temas (Q5); o CSP do admin já tem style-src 'unsafe-inline' hoje, fora da regra Forbidden (só apps/web); a linha 161 do technology-stack.md do codekb ainda diz "sem next/font".
