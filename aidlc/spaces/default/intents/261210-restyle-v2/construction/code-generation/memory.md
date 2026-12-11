<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs. Add observations at the review step, not by editing here directly.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->
- 2026-12-11T00:00:00Z — U3 `u3-real-screens`: "com o saldo total" do Step 5 foi lido como mostrar o `total` que a API já envia (`balance.totalLamports`), com o rótulo "Saldo total" do catálogo e o test id novo `real-overview-total`; nunca uma soma feita na tela.
- 2026-12-11T00:00:00Z — U3: o "cartão de opção" de W19 é o `<p>` de hoje com classes próprias do REAL (`realOptionCardClasses`, `has-[:checked]`), sem envolver o rádio num `<label>` com a descrição, porque o spec `real-ui` acha o rádio por `getByLabel('Assinada', { exact: true })`.

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->
- 2026-12-11T00:00:00Z — U3: os atalhos "Depósito e saque", "Ordens" e "Trocar modo" de W15 foram para o cartão do saldo e um cartão de modo novo (`ModeCard`), com os mesmos textos, `href` e test ids.
- 2026-12-11T00:00:00Z — U3: saiu `text-muted-foreground` do valor reservado do selo `AMBIGUOUS`, que fica na cor do par `warning` conferido a 4,5:1; texto e símbolo iguais.
- 2026-12-11T00:00:00Z — U3: `SolAmountInput` passou a `font-mono` (`realValueClasses`); cartões de W19 ganharam o test id `real-mode-card-<MODO>`, que nenhum spec lê.

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->
- 2026-12-11T00:00:00Z — U3: `signOfLamports` foi escrita com os testes antes (5 casos vermelhos, depois verdes) por decidir a cor do P&L REAL no núcleo financeiro; as telas seguiram implementar e depois testar.
- 2026-12-11T00:00:00Z — U3: os blocos do saldo de W15 mantêm `realTileClasses` (borda lateral do REAL, BR2.2) com `bg-muted` por cima, em vez dos blocos sem borda da prancheta; o destino do saque ficou sem `font-mono` para não partir o texto `withdrawTo` do catálogo.

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
- 2026-12-11T00:00:00Z — U3: os specs de ponta a ponta não rodaram localmente (Docker parado); a prova é o run do `ci` do commit no ponto de controle, e o tema escuro de W15 a W20 e W16 em ativação só pelas capturas da parte B3.
