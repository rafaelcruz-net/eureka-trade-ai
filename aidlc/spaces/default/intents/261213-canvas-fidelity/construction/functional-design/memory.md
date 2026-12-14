<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs. Add observations at the review step, not by editing here directly.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->

- 2026-12-14T19:10:00Z — u2-scanner-painel: o detalhe fixo do canvas foi lido como `aside` sempre presente, sem `role="dialog"` e sem "Fechar" (Q1), porque o `interaction-spec.md` aprovado já o descreve assim e nenhum spec lê o papel `dialog` do detalhe.
- 2026-12-14T19:10:00Z — u2-scanner-painel: o cartão "Do scanner" reaproveita a leitura da lista que o painel já faz, passando de `limit=1` a `limit=4` (Q3), para não gastar leitura nova do limite de 60 por minuto.

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->

- 2026-12-14T19:10:00Z — u2-scanner-painel: a Q4 (coluna "Ações" com "Pausar" e a contagem de bots no painel) ficou sem resposta, contra a instrução de responder sempre a recomendada, porque pede um desvio novo da lista fechada (AC1.6.2) e mexe num atalho de controle de risco.

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->

- 2026-12-14T19:10:00Z — u2-scanner-painel: Holders, Idade e Risco saem da tabela (desvio nº 9); a prova de "desconhecido, nunca zero" do `smoke.spec.ts` e da fatia passa ao detalhe, escolhendo linhas até achar Holders `UNKNOWN` (Q2), em troca de um spec um pouco mais longo.

## Open questions
- 2026-12-14T19:10:00Z — u2-scanner-painel: decisão do fundador na Q4 (manter "Pausar" e a contagem no painel como desvio nº 22, ou seguir a prancheta e mover o caso do `u9-dashboard` para o detalhe do bot).
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
