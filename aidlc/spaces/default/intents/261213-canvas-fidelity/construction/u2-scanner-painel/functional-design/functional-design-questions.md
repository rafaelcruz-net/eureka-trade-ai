# Desenho funcional — U2 `u2-scanner-painel` — Perguntas

Base: `inception/units-generation/unit-of-work.md` (U2) e `unit-of-work-story-map.md`, `inception/user-stories/stories.md` (US2.1 a US2.5 e a US1.6, compartilhada), `inception/requirements-analysis/requirements.md` (FR7 a FR11; NFR5 a NFR8), `inception/domain-design/components.md`, `inception/contract-design/contract-summary.md` (C1, C2, C6), `inception/delivery-planning/bolt-plan.md` (B2), `inception/refined-mockups/interaction-spec.md`, as pranchetas `Scanner`, `ScannerEscuro`, `Main` e `PainelEscuro`, a comparação de 2026-12-13 e o código de hoje: `ScannerQueryParser.java`, `ScannerQuery.java`, `MarketListingQuery.java`, `JdbcMarketListingQuery.java`, `SimulatedMarketSource.java`, `ScannerScreen.tsx`, `ScannerFiltersForm.tsx`, `ScannerTable.tsx`, `AssessmentPanel.tsx`, `filters.ts`, `DashboardScreen.tsx`, `BotsCard.tsx`, `DashboardModeCards.tsx`, `PnlChartCard.tsx`, `dashboard-loader.ts`, `BotCreate.tsx`, `useRequireSession.ts`, `origin.ts`, `scripts/load/charts.mjs` e os specs `u1-walking-skeleton/smoke.spec.ts`, `u4-discovery/smoke.spec.ts`, `u9-dashboard/smoke.spec.ts`, `zz-pnl-chart` e `canvas-fidelity-slice` [desc] [scope].

As respostas seguem a opção recomendada, por pedido do fundador de 2026-12-14 ("Faça sempre todas as recomendadas") [desc]. A exceção é a Q4: ela pede um desvio novo da lista fechada e toca um controle de risco (pausar o bot), e por isso fica com o fundador (AC1.6.2). A confirmação do resumo está desligada neste intent.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- As perguntas das etapas anteriores são citadas como "Qn dos contratos", "Qn dos esboços refinados" e "Qn das práticas", todas respondidas.

## Assumptions & Open Questions

- A Q4 está sem resposta: espera a decisão do fundador antes da geração de código do painel. As regras BR5.4 e BR5.5 dependem dela.

## Já decidido

- `search` é parâmetro opcional novo da rota de hoje, aparado e validado no servidor (1 a 44 caracteres, `^[A-Za-z0-9$._-]+$`), com `400 VALIDATION_FAILED` e `search` na lista de campos; começo do símbolo sem diferenciar caixa, sem o símbolo `unknown`, ou mint exato com 32 a 44 caracteres Base58; o termo entra no `filtersDigest` (C1, C2).
- O botão "Criar bot PAPER com este token" é um link `/bots/new?chain=&mint=`; o `BotCreate` já repassa a query ao assistente, e o `useRequireSession` passa a guardar a query na origem (C6).
- Detalhe ao lado da tabela a partir de 1280 px, com `xl:sticky`; abaixo disso, embaixo da tabela; escolher uma linha não move o foco (Q4 dos esboços refinados).
- Lista fechada de 21 desvios: na B2 valem os nº 3, 6, 9, 10 e 21.
- Nenhum índice, tabela ou migração (NFR5.2).

## Q1. [Detalhe] Como fica o detalhe do token no layout fixo do canvas?

Hoje o `AssessmentPanel` é um `aside role="dialog"` que só abre ao escolher uma linha, com o título "Avaliação de X" e o botão "Fechar" (`assessment-close`). A prancheta mostra um detalhe sempre presente, sem botão de fechar, com o símbolo como título.

A. O detalhe vira o `aside` da prancheta, sempre presente: sem `role="dialog"` (fica o papel `complementary` do `aside`), com `aria-labelledby` no h2 do token, que passa a ser o símbolo, com a linha "fonte · horário" abaixo. Sem token escolhido, mostra "Escolha um token na lista.". O botão "Fechar" sai. Nenhum spec lê o papel `dialog` do detalhe nem `assessment-close`; os `data-testid` de hoje (`assessment-panel`, `assessment-detail`, `assessment-score` e os demais) e o id `assessment-title` ficam. O caso Jest que clicava em "Fechar" passa a conferir a troca de token ao escolher outra linha, e o caso entra na lista do resumo da Unit (Recomendada: segue a prancheta e o `interaction-spec.md`, que já descrevem um `aside` com `aria-labelledby`, sem nenhum desvio novo)
B. Manter o `role="dialog"` e o botão "Fechar" (um desvio novo, que voltaria ao fundador)
X. Other (please specify)

[Answer]: A

## Q2. [Tabela] Como os specs continuam conferindo "desconhecido" quando Holders, Idade e Risco saem da tabela?

A tabela passa às 7 colunas do canvas, e o desvio nº 9 leva Holders, Idade e Risco ao detalhe. Hoje o `smoke.spec.ts` (U1 do MVP) e o spec da fatia (`canvas-fidelity-slice`) procuram `scanner-holders-*` com `data-status="UNKNOWN"` na tabela.

A. O detalhe ganha os campos Liquidez, Volume 24h, Holders, Idade e Risco com `data-testid` próprios (`assessment-holders`, `assessment-age` etc.) e o mesmo `data-status` (`KNOWN` ou `UNKNOWN`) das células de hoje. Os dois specs passam a escolher as linhas em ordem, no máximo as da primeira página, até o detalhe mostrar Holders com `data-status="UNKNOWN"` e "desconhecido". A fonte simulada sempre tem esse caso na primeira página (o token nº 0 de cada fonte não tem holders). A conferência "desconhecido, nunca zero" na tabela continua com a célula "24h" (`scanner-change24h-*`) e a liquidez informada como 0 (`scanner-liquidity-*` com `KNOWN`). Nenhum caso é apagado, e o ajuste entra na lista do resumo da Unit (Recomendada: mantém a prova de `unknown` nunca zero na tabela e no detalhe sem inventar coluna fora do canvas)
B. Manter a coluna Holders na tabela (um desvio novo)
X. Other (please specify)

[Answer]: A

## Q3. [Painel] De onde vem o cartão "Do scanner"?

A prancheta `Main` mostra 4 tokens com símbolo, fonte, preço e variação de 24 h. O painel já lê `GET /api/v1/scanner/tokens` com `limit=1` para o aviso das fontes.

A. A mesma leitura passa a pedir `limit=4`, sem filtro nem busca e na ordem padrão da lista, então o painel não faz uma leitura a mais da lista; a variação de 24 h dos 4 vem de uma leitura da rota de tendência de hoje, a mesma que o scanner faz. Um campo ausente aparece como "desconhecido", no selo neutro. As linhas são texto, sem link, como na prancheta. Com a lista vazia, o cartão mostra o texto de lista vazia do catálogo, e um erro mostra o `CardError` de hoje (Recomendada: segue a prancheta, reaproveita a leitura que já existe e cabe no limite de 60 leituras por minuto do `ScannerRateLimitFilter`)
B. Os 4 tokens com mais volume em 24 h, numa leitura nova com `sort=VOLUME_24H`
X. Other (please specify)

[Answer]: A

## Q4. [Painel] O que acontece com "Pausar" e com a contagem de bots do painel? (fica com o fundador)

A prancheta `Main` mostra "Seus bots" como tabela com Nome, Modo, Estado, P&L e Última ordem, sem coluna de ações e sem a linha de contagem. Hoje o cartão de bots do painel tem o botão "Pausar" em cada bot ativo (`dashboard-bot-pause-button-<id>`, AC4.8.1 do MVP) e a linha "Ativos: … · Pausados: …" (`dashboard-bots-counts`). O spec `u9-dashboard/smoke.spec.ts` confere os dois. Tirar o botão apaga um atalho de controle de risco; manter qualquer um dos dois é uma diferença nova fora da lista fechada, e pela AC1.6.2 a decisão é do fundador.

A. Manter: "Seus bots" ganha a coluna "Ações" com "Pausar" nos bots ativos, e a linha de contagem fica logo abaixo da tabela. Isso entra na lista fechada como desvio nº 22, e o spec `u9-dashboard` não muda (Recomendada: não perde o atalho de pausa nem nenhum caso)
B. Seguir a prancheta: "Pausar" e a contagem saem do painel; o caso do spec passa a pausar e conferir pelo detalhe do bot, e a contagem passa a valer pelos cartões por modo ("3 bots ativos")
X. Other (please specify)

[Answer]:

## Q5. [Gráfico] Como fica o spec do gráfico com o painel abrindo em 7D?

O FR11.3 abre o gráfico do P&L PAPER em 7D; hoje ele abre em 1D, e o primeiro caso do `zz-pnl-chart` confere "abre no 1D com a lacuna da hora `unknown` e a legenda".

A. O caso passa a conferir que o cartão abre em 7D, com `aria-pressed`, e em seguida ativa "1D" e confere a lacuna da hora `unknown` e a legenda, como hoje. O caso da troca de períodos continua. Nenhum caso é apagado, e o ajuste entra na lista do resumo da Unit (Recomendada: mantém a prova da lacuna `unknown` do intent `261211-canvas-charts`)
B. Abrir o gráfico em 1D (um desvio novo)
X. Other (please specify)

[Answer]: A

## Q6. [Carga] Como a busca entra no cenário de carga?

O cenário `charts` de `scripts/load/` já tem a parte do scanner (a lista a cada 15 s e a tendência, com p95 de até 1 s) e não está nas opções do `load-test.yml` de hoje.

A. A parte do scanner do cenário `charts` passa a misturar, a cada leitura da lista: metade sem busca, um quarto com o começo de um símbolo (2 caracteres tirados de um símbolo da primeira página lida) e um quarto com um mint exato da mesma página, com e sem `minLiquidity`. O relatório dá o p95 da lista com busca separado do p95 da lista sem busca, as duas com a meta de até 1 s, o pico de memória de cada contêiner abaixo de 900 MB e as pausas do GC e o heap usado, sem portão. O `load-test-charts.test.mjs` ganha os casos da mistura e da meta separada. O texto pronto do `load-test.yml` acrescenta `charts` às opções do cenário (se ainda não estiver lá) e diz que o run vale no SHA final (Recomendada: um só cenário do scanner, como pede o `team.md`, e as rotas do `261211-canvas-charts` medidas no mesmo run)
B. Um cenário novo só da busca
X. Other (please specify)

[Answer]: A
