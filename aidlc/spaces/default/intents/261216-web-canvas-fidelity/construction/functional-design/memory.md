<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs. Add observations at the review step, not by editing here directly.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->

- 2026-12-17T17:12:00Z — U3: as perguntas foram respondidas com as recomendadas, seguindo o precedente da U2 (tirar o que a prancheta não desenha), menos onde a LGPD, o aceite explícito ou uma função sem outro caminho exigem manter; o fundador confirmou o resumo.
- 2026-12-17T17:12:00Z — U3: AC3.5.1 pede o período anterior em "cada número", mas o contrato C2 aprovado traz só o total; ficou só no "Total do período" (D3-4). Candidato a lição: no Contract Design, conferir o contrato contra a letra de cada critério de aceite que ele atende.

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->

- 2026-12-17T23:05:00Z — U4: a BR4.7 dizia "duas colunas fixas" para os blocos do saque; a revisão do NFR Design mostrou que elas não cabem em 360 px com 9 casas. O desenho NFR mantém a grade `auto-fit` de hoje, que dá duas colunas na largura da prancheta e uma em 360 px (NFR4: abaixo de 1280 px o layout se adapta). A geração de código segue o desenho NFR.
- 2026-12-17T22:40:00Z — U4: ao contrário das U2 e U3, onde o fundador escolheu tirar o que a prancheta não desenha e apagar os casos, na U4 as partes de hoje sem prancheta ficam como desvio (D4-1 a D4-14), porque quase todas tocam dinheiro (9 casas, endereço inteiro, pares Valor/Destino/Efeito, colunas de quantidade e taxa) ou são o único caminho a uma função (saídas, exportação fiscal), e porque a Unit não pode mudar a API para dar o símbolo do token.

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
