<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs. Add observations at the review step, not by editing here directly.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->

- 2026-12-14T19:45:57Z — u2-scanner-painel: a releitura silenciosa de 15 s da ScannerScreen leva a busca do estado; é a leitura que o cenário charts modela (Q2 de nfr-design-questions.md, A recomendada)

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->

- 2026-12-14T19:45:57Z — u2-scanner-painel: o NFR8.7 cita o negativeTest da rota da lista, mas GET /api/v1/scanner/tokens é GLOBAL no route-registry.yml e não tem negativeTest; o desenho mantém a entrada e prova o isolamento por duas contas com a mesma resposta
- 2026-12-14T19:45:57Z — u2-scanner-painel: o NFR6.4 diz "como hoje", mas a ScannerScreen não lê o Retry-After e o relógio de 15 s pode reler antes do prazo; o desenho suspende a releitura até o prazo (Q1, A recomendada)
- 2026-12-14T20:02:53Z — u2-scanner-painel (revisão 1, R-01, Major): conferido no código que os 100 CHRT de chartsSamplesSql não têm linha em market_observation (o único insert do cenário é o dos PRCE em chartsPriceSeedSql) e que a CTE cand exige ListingMembership.observedRecently; CH casava 0 linhas. O desenho acrescenta chartsSearchSeedSql (PRICE KNOWN recente, sem liquidez), passa CH a prefixo de controle e PR (5 000 PRCE) a pior caso da busca, lidos duas vezes cada por pessoa, e faz o run virar medida inválida pela sonda do universo (5 100), de CH (100) e de PR (5 000) e pelo menor total casado medido; o universo do run é de mais de 5 100 tokens, não os cerca de 400 do beta. NFR5.6 e o parágrafo de metas de performance-requirements.md, BR7.1, F5 e LoadSearchMix corrigidos junto
- 2026-12-14T20:02:53Z — u2-scanner-painel (revisão 1, R-05): o fallback das fontes deixa de esperar até 5 s a mais pela leitura do cartão; fica em 5 s no total, com leitura limit=1 na hora se o cartão ainda estiver em voo. A BR5.8 e a F4 mudam junto
- 2026-12-14T21:00:00Z — u3-resto-paper: o desenho funcional cita a leitura de ordens no TradesPanel; conferido no código (BotDetail.tsx, linha 651) que ela engole a falha com setAny(true); o desenho sobe a leitura ao BotDetail e mantém esse comportamento no TradesPanel, enquanto o cartão Ordens PAPER mostra o erro
- 2026-12-14T21:00:00Z — u3-resto-paper: o allowableValues do selectionKind copia o enum decision.api.SelectionKind (não bots.domain); o BotSummaryModeTest ganha um caso por reflexão que compara os dois, para um valor novo no enum não deixar o contrato desatualizado
- 2026-12-14T21:30:00Z — u3-resto-paper (revisão 1, 4 Minor): conferido no código que o TradesPanel remonta por key trades-${revision} a cada comando, então o BotDetail lê listBotTrades limit 1 por [botId, revision] e o teste conta uma por abertura ou por comando; BotSummaryView.of tem cinco chamadores (BotController, DashboardMarkPoller, BotCommandService, BotDeletionService, BotDtos.BotDetailDto.of) e o BotDetailDto não leva selectionKind porque o detalhe já traz tokenSelection.kind; parseSelectionKind reaproveita o SelectionKind de guest-api.ts e serve à lista, ao kind do endereço e ao kindOf; entryQuery guarda o botId e é refeito se ele mudar; o texto diz "a etapa seguinte à de seleção" (Limites REAL da conta no REAL)

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->

- 2026-12-14T19:45:57Z — u2-scanner-painel: a busca entra na CTE cand (antes dos pick por token), então nunca custa mais que a lista sem busca no mesmo universo; sem índice, sem statement_timeout novo, decisão ao fundador se o charts reprovar
- 2026-12-14T19:45:57Z — u2-scanner-painel: a leitura limit=4 do cartão usa o retry de hoje do cliente (503 e tempo esgotado), em vez de retry:false; aceita até 3 pedidos HTTP por leitura nesses casos, bem abaixo das 60 por minuto
- 2026-12-14T20:02:53Z — u2-scanner-painel (revisão 1, R-05): entre aceitar o aviso das fontes em até 10 s (a) e manter 5 s no total (b), ficou a (b): o único teste que lê o prazo (DashboardScreen.test.tsx, "without data.status in 5 s") muda só pela leitura nova do cartão, o dashboard-state.test.ts do loader sozinho não muda, nenhum spec de e2e lê o aviso, e não entra temporizador novo
- 2026-12-14T20:02:53Z — u2-scanner-painel (revisão 1, R-03): o erro do campo search fica num estado próprio (searchError) em vez de ampliar FieldErrors, coerente com o termo fora do FilterState; o 400 separa search dos seis filtros
- 2026-12-14T20:02:53Z — u2-scanner-painel (revisão 1, R-04): duração mínima de 270 s depois do aquecimento (16 leituras da lista por pessoa para os quatro cruzamentos e os quatro prefixos fixos, mais uma de folga); chartsDurationProblem recusa um DURATION_S menor antes das sementes, com node:test
- 2026-12-14T20:02:53Z — u2-scanner-painel (revisão 1, R-02): conferido que o submit do ScannerFiltersForm já chama preventDefault e que nenhum campo tem name; o desenho fixa as duas coisas para o campo "Buscar token" e um teste Jest confere o envio cancelado e nenhuma navegação com search
- 2026-12-14T21:00:00Z — u3-resto-paper: leitura única do rascunho no BotWizard por useRef dos três parâmetros de entrada e fetchDraft sem scanQuery nas dependências, em vez de comparar o endereço a cada render; o router.replace depois do passo 1 deixa de disparar nova leitura por construção
- 2026-12-14T21:00:00Z — u3-resto-paper: selectionKindLabel numa função pura em features/bots/selection-kind.ts, tipada contra o schema gerado com verificação de exaustividade, em vez de ler o campo direto na célula; a mesma lista fechada serve à coluna Seleção e ao kind do endereço do assistente
- 2026-12-14T21:00:00Z — u3-resto-paper: foco das trocas de etapa no primeiro campo da etapa nova (firstField por etapa) no lugar do stepTitle de hoje, que foca o h2; o h2 vira sr-only

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
- 2026-12-14T19:45:57Z — u2-scanner-painel: Q1 e Q2 de nfr-design-questions.md com A recomendada preenchida; nenhuma pergunta de dinheiro, segurança de fundos ou jurídica ficou em aberto
- 2026-12-14T21:00:00Z — u3-resto-paper: sem arquivo de perguntas (o pedido fixou os quatro artefatos); nenhuma escolha de dinheiro, segurança ou jurídica ficou em aberto; o portão de carga segue a Q19 com o gatilho de volta ao fundador se a assinatura de BotSummaryView.of mudar
