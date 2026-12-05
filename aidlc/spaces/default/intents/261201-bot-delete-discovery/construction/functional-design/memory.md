<!-- INVARIANT: examples are single-line HTML comments so a fresh template parses to total=0 (MEMORY_EMPTY). Do NOT un-comment or split across lines. t100 guards this. -->
> This file is kept up to date automatically while the stage runs. Add observations at the review step, not by editing here directly.

## Interpretations
<!-- example: 2026-05-29T10:14:32Z — chose REST over GraphQL; the consuming team only needs CRUD, revisit if subscriptions land -->

## Deviations
<!-- example: 2026-05-29T10:14:32Z — skipped the optional caching layer the stage prose suggested; the dataset is small enough that it adds risk -->
- 2026-12-03T17:21:52Z — [unit u2-bot-deletion] sem rota de encerrar posições PAPER (Q1): parar um bot PAPER já encerra as posições e ele só chega a STOPPED com a conta fechada; a rota do contrato C2 fica inteira para a U4.
- 2026-12-03T17:21:52Z — [unit u2-bot-deletion] campo aditivo deletionKind na lista e na tela do bot, e reason/state/openPositions no ProblemDetail das recusas, para o diálogo abrir a variante certa sem rota nova.
- 2026-12-04T02:51:24Z — [unit u3-real-discovery] a lista de bloqueio é aplicada na leitura dos candidatos, no banco, e não passada ao decision como o components.md dizia (Q1); vale para todo bot REAL, não só para a descoberta.
- 2026-12-04T02:51:24Z — [unit u3-real-discovery] o código REAL_DISCOVERY_NOT_AVAILABLE do contrato nunca chegou ao código (a U1 recusa com VALIDATION_FAILED); a U3 entra direto com REAL_DISCOVERY_ACCEPTANCE_REQUIRED.
- 2026-12-04T02:57:10Z — [unit u3-real-discovery] depois da revisão 1: a lista de bloqueio voltou ao escopo respondido (só bot REAL em descoberta); a extensão a todo bot REAL foi desfeita.
- 2026-12-04T02:57:10Z — [unit u3-real-discovery] o aceite da criação vai na etapa 3 do rascunho (PUT /draft), não em POST /bots como o contrato C3 dizia, porque a criação não recebe a seleção; o rascunho guarda a descoberta sem aceite.

## Tradeoffs
<!-- example: 2026-05-29T10:14:32Z — picked TDD over BDD this run; the team is unit-first and the domain is well-understood -->
- 2026-12-03T17:21:52Z — [unit u2-bot-deletion] comando de escrita sobre bot excluído responde 409 BOT_CONFLICT e a leitura responde 404; assim quem perde a disputa com a exclusão recebe 409 (AC2.6.1) sem tornar o bot visível.
- 2026-12-04T02:51:24Z — [unit u3-real-discovery] aplicar a lista a todo bot REAL faz um bot REAL TOKENS ou CUSTOM_RULES avaliar só saídas quando a lista não é lida; aceito porque nenhuma compra REAL deve sair sem a lista, e a barreira já lê a mesma base.
- 2026-12-04T02:57:10Z — [unit u3-real-discovery] o "Salvar" sem mudança de um bot REAL em descoberta grava só o aceite, sem subir a versão do bot, para cumprir a Q2 sem gerar conflito de versão para a tela.
- 2026-12-04T17:30:00Z — [unit u4-real-close-delete] as vendas do encerramento saem uma de cada vez, porque o banco aceita uma ordem em andamento por bot; o pedido com vários tokens demora mais, em troca de não mexer na restrição que protege a regra "uma transação por ordem".
- 2026-12-04T17:30:00Z — [unit u4-real-close-delete] a U2 não construiu a rota de encerrar posições (o PAPER fecha ao parar), então a U4 entrega a rota inteira, só para o REAL (Q6), e um item por mint guarda só a espera por outra venda do mesmo token (Q5), sem duplicar a situação das ordens.
- 2026-12-04T18:20:00Z — [unit u4-real-close-delete] a revisão 1 mostrou que `pnl` já depende de `realexecution`; a leitura das posições do bot fica no `bots` (que já lê `pnl.api.RealBotHoldings`) e o `realexecution` recebe a quantidade por uma interface própria implementada no `bots`, em vez da porta `openPositions` do C9 original.
- 2026-12-04T18:20:00Z — [unit u4-real-close-delete] a exclusão de bot REAL também recusa com ordem REAL em andamento, porque a parada do REAL não espera as ordens e uma compra confirmada depois da leitura das posições não muda a versão do bot.

- 2026-12-05T19:03:45Z — [unit u5-admin-filter] o primeiro login vem de app_user.created_at do convidado (criado no resgate do convite), e não de uma tabela nova, porque desafios e sessões são expurgados; assim a meta não perde contas antigas e não há migração.
- 2026-12-05T19:03:45Z — [unit u5-admin-filter] a leitura dos pesos ativos ganhou uma porta nova (riskassessment.api.RiskBandLimits), porque a existente (RiskWeightAdministration) pede a requisição HTTP do admin e não serve ao discovery.

## Open questions
<!-- example: 2026-05-29T10:14:32Z — confirm the retention window with compliance before the next stage hardens the schema -->
- 2026-12-05T19:03:45Z — [unit u5-admin-filter] os requisitos só fixam parcela mínima (50%) para a meta de bots em descoberta; as metas de 5 minutos e de primeira ordem em 24 horas aparecem sem limite agregado até o fundador fixar um.
- 2026-12-05T19:08:00Z — [unit u5-admin-filter] a revisão (READY) deixou 2 achados Major para o plano de código: idempotência real é 409 IDEMPOTENCY_CONFLICT e a tela usa chave nova a cada confirmação depois de AFFECTED_COUNT_CHANGED; recusas auditadas em transação própria (padrão RealCreationRefusalAudit) e aresta discovery -> audit.api. Menores: "bot criado" = saiu do rascunho; contas anonimizadas saem; definir se ordem PAPER não executada conta.
- 2026-12-05T19:03:45Z — [unit u5-admin-filter] a amostra gravada da CoinGecko (FR3.5) depende da chave do fundador, que não está no .env local; fica como pendência que bloqueia os convites.
