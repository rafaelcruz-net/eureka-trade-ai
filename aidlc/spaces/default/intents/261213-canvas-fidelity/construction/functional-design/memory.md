<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs. Add observations at the review step, not by editing here directly.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->

- 2026-12-14T19:10:00Z — u2-scanner-painel: o detalhe fixo do canvas foi lido como `aside` sempre presente, sem `role="dialog"` e sem "Fechar" (Q1), porque o `interaction-spec.md` aprovado já o descreve assim e nenhum spec lê o papel `dialog` do detalhe.
- 2026-12-14T19:10:00Z — u2-scanner-painel: o cartão "Do scanner" reaproveita a leitura da lista que o painel já faz, passando de `limit=1` a `limit=4` (Q3), para não gastar leitura nova do limite de 60 por minuto.

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->

- 2026-12-14T19:10:00Z — u2-scanner-painel: a Q4 (coluna "Ações" com "Pausar" e a contagem de bots no painel) ficou sem resposta, contra a instrução de responder sempre a recomendada, porque pede um desvio novo da lista fechada (AC1.6.2) e mexe num atalho de controle de risco.

- 2026-12-14T21:00:00Z — u2-scanner-painel (revisão 1, R-03): o cartão "Do scanner" não lê a rota de tendência, ao contrário do que pedia o texto da reparação ("lista limit=4 + tendência"), porque `ScannerRow.change24h` já traz a variação de 24 h na resposta da lista e a prancheta `Main` mostra só preço e variação; isso tira a falha parcial entre lista e tendência e economiza uma leitura do grupo `scanner`.
- 2026-12-14T21:00:00Z — u2-scanner-painel (revisão 1, R-01): o `safeOrigin` muda (Q7, decisão do fundador "Acrescentar /bots/new"), contra o "o safeOrigin não muda" do primeiro desenho; só o caminho exato entra em `GUEST_ROUTES`, e o `origin.test.ts` ganha casos sem perder nenhum.
- 2026-12-14T19:34:00Z — u2-scanner-painel (consequência da Q3 dos NFR, B, decisão do fundador de 2026-12-14): a BR2.4 passa a manter a busca só no estado da tela, fora do endereço e do histórico, desvio do FR7.5 e da AC2.1.4 registrado na regra, no F2 (passos 3, 7, 9 e 10), no `ScannerFormState` e na nota da AC2.1.4 do traceability.json; a BR2.3, a BR2.6 e a BR6.2 (a fatia confere o endereço sem `search=`) mudam junto; os demais filtros continuam no endereço.
- 2026-12-14T20:02:53Z — u2-scanner-painel (revisão 1 do desenho NFR, R-01 e R-04): a BR7.1, a F5, a `LoadSearchMix` e o traceability.json (AC2.5.1) trocam a premissa "CH casando todos é o pior caso" — os CHRT não estavam na lista (sem `market_observation`) e o pior caso é a lista sem busca ou um prefixo largo — por: semente da busca dos CHRT, CH como controle, PR como pior caso da busca, sonda do universo (mais de 5 100 tokens) com medida inválida e duração mínima de 270 s.
- 2026-12-14T20:02:53Z — u2-scanner-painel (revisão 1 do desenho NFR, R-05): a BR5.8 e a F4 deixam de aguardar a leitura do cartão por até 5 s a mais; o aviso das fontes fica em 5 s no total, com a leitura `limit=1` na hora quando o cartão ainda está em voo.

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->

- 2026-12-14T19:10:00Z — u2-scanner-painel: Holders, Idade e Risco saem da tabela (desvio nº 9); a prova de "desconhecido, nunca zero" do `smoke.spec.ts` e da fatia passa ao detalhe, escolhendo linhas até achar Holders `UNKNOWN` (Q2), em troca de um spec um pouco mais longo.

- 2026-12-14T21:00:00Z — u2-scanner-painel (revisão 1, R-02): no detalhe fixo, o Esc limpa a escolha e devolve o foco à linha, em vez de só devolver o foco sem esconder nada; assim o `toBeHidden` do u4-discovery continua com conferência equivalente (passa ao `assessment-detail`) e o detalhe volta ao estado da carga, ao custo de uma tecla que apaga a escolha. O Indicador da avaliação fica inteiro no detalhe, mesmo sem aparecer na prancheta, porque é ele que mostra NO_TRADE e o motivo do score indisponível.
- 2026-12-14T21:00:00Z — u2-scanner-painel (revisão 1, R-03): o fallback de 5 s das fontes reaproveita a leitura do cartão (`limit=4`) e só lê de novo quando ela falha por motivo que não é 503; no caso normal, uma leitura da lista por abertura do painel, em troca de mudar o caso Jest do fallback para esperar a chamada já na abertura.
- 2026-12-14T21:00:00Z — u2-scanner-painel (revisão 1, R-04): o prefixo do cenário de carga sai do símbolo `CHRT` semeado e casa com todos os 100 tokens; mantido como pior caso intencional em vez de semear símbolos distintos, e o relatório registra o termo e o total casado.
- 2026-12-14T19:34:00Z — u2-scanner-painel (consequência da revisão 1 dos NFR, R-01 e R-04): a BR7.1, o F5 e o `LoadSearchMix` passam a alternar `minLiquidity` dentro de cada tipo de busca por `floor(n / 4)` e a ler `CH` na primeira leitura com prefixo medida de cada pessoa, com p95 à parte; a BR7.3 registra a prova local do `node:test` até o passo do `ci.yml` (R-03).

## Open questions
- 2026-12-14T19:10:00Z — u2-scanner-painel: decisão do fundador na Q4 (manter "Pausar" e a contagem no painel como desvio nº 22, ou seguir a prancheta e mover o caso do `u9-dashboard` para o detalhe do bot).
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
