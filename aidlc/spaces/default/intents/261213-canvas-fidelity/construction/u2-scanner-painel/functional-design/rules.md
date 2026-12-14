# Regras — U2 `u2-scanner-painel`

Base: `functional-design-questions.md` desta pasta (Q1 a Q3, Q5 e Q6 com A; Q4 com o fundador) [Q1] [Q2] [Q3] [Q5] [Q6], `inception/requirements-analysis/requirements.md` (FR7 a FR11; NFR5 a NFR8, e os NFR1, NFR2, NFR4, NFR9 a NFR14 que a US1.6 aplica a toda parte), `inception/user-stories/stories.md` (US2.1 a US2.5 e US1.6), `inception/contract-design/contract-summary.md` (C1, C2, C6), `inception/refined-mockups/interaction-spec.md` e `team.md` ("Busca de token: testes obrigatórios por risco", "Portão de carga da busca de token", "Troca de visual que segue um canvas aprovado", "Controles que os testes dirigem") [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q6]: as perguntas de `functional-design-questions.md`, nesta pasta.

## Regras

```yaml
rules:
  # BR1 — Busca no servidor (C1, C2)
  - id: BR1.1
    statement: A rota GET /api/v1/scanner/tokens aceita o parâmetro opcional search; sem ele, a resposta, os contadores e o cursor são os de hoje.
    category: validation
    applies_to: ScannerQueryParser (lista fechada ACCEPTED), ScannerQuery, ScannerService
    trigger: pedido da lista
    logic: SE search não vem ENTÃO a consulta, o filtersDigest e a página são os de hoje, byte a byte; SE vem ENTÃO segue BR1.2
    violation: um parâmetro fora da lista continua recusado com 400 VALIDATION_FAILED
    source: FR7.1, FR7.8, AC2.1.6, AC2.1.11
  - id: BR1.2
    statement: O servidor apara o termo nas pontas e só então valida 1 a 44 caracteres, só ^[A-Za-z0-9$._-]+$; vazio depois de aparar, longo demais, fora do formato ou repetido é recusado.
    category: validation
    applies_to: ScannerQueryParser
    trigger: search presente no pedido
    logic: SE o termo aparado tem de 1 a 44 caracteres do formato e search aparece uma vez ENTÃO gera TokenSearch; SENÃO junta search à lista de campos inválidos
    violation: 400 VALIDATION_FAILED no ProblemDetail de hoje, com search na lista de campos e todos os outros campos inválidos do mesmo pedido
    source: FR7.2, FR7.8, AC2.1.6
  - id: BR1.3
    statement: O termo casa com o começo do símbolo sem diferenciar maiúsculas e minúsculas, e o símbolo unknown nunca casa pelo prefixo.
    category: calculation
    applies_to: JdbcMarketListingQuery (CTE de candidatos)
    trigger: ListingRequest com search
    logic: SE starts_with(lower(symbol), lower(prefix)) E lower(symbol) <> 'unknown' ENTÃO o token é candidato
    violation: os testes de resultado conhecido reprovam (BONK casa com bo e não casa com onk)
    source: FR7.3, FR7.6, AC2.1.1, AC2.1.7
  - id: BR1.4
    statement: Um termo de 32 a 44 caracteres todos Base58 casa também com o mint exato, diferenciando caixa.
    category: calculation
    applies_to: ScannerQueryParser (monta o mint do TokenSearch), JdbcMarketListingQuery
    trigger: TokenSearch com mint
    logic: SE o termo inteiro é Base58 com 32 a 44 caracteres ENTÃO TokenSearch leva mint e a consulta aceita também mint = :mint; o prefixo continua valendo
    violation: os testes de resultado conhecido reprovam (o mint inteiro casa; o mesmo mint com uma letra trocada de caixa não casa pelo mint)
    source: FR7.4, AC2.1.2
  - id: BR1.5
    statement: Os sinais $, ., _ e - são literais; a consulta usa starts_with com parâmetro ligado do JdbcClient, nunca LIKE, expressão regular nem texto montado.
    category: constraint
    applies_to: JdbcMarketListingQuery
    trigger: ListingRequest com search
    logic: SE o termo tem $, ., _ ou - ENTÃO cada sinal só casa com ele mesmo no começo do símbolo
    violation: os testes de resultado conhecido reprovam (a_ casa só com A_B, w. só com W.IF, $ no começo só com símbolo que começa por $)
    source: FR7.9, AC2.1.3
  - id: BR1.6
    statement: A busca vale junto com os filtros, entra na CTE de candidatos antes da ordem, do cursor e do limite, e entra na chave do cursor.
    category: constraint
    applies_to: JdbcMarketListingQuery, ScannerQuery.filtersDigest, ScannerCursor
    trigger: pedido com search, com ou sem filtros e cursor
    logic: SE há busca ENTÃO os contadores total, excludedByUnknown e pendingNewTokens contam só os tokens que casam; o filtersDigest acrescenta |search=<prefixo em minúsculas>|mint=<mint ou vazio>; SE o cursor veio de outra busca ou de nenhuma ENTÃO é recusado como os cursores de hoje
    violation: o teste do digest e o teste da página seguinte reprovam
    source: FR7.5, AC2.1.4
  - id: BR1.7
    statement: Casar com a busca nunca faz de um token com campo unknown um achado.
    category: policy
    applies_to: JdbcMarketListingQuery, ScannerService, a tela do scanner
    trigger: pedido com search e filtros
    logic: SE um token casa com a busca e tem campo filtrado unknown ENTÃO ele continua fora da página e contado em excludedByUnknown, como hoje; SE não há filtro ENTÃO ele aparece com desconhecido no selo neutro e sem score quando a cobertura é insuficiente, como hoje
    violation: o teste de busca com filtro e campo unknown reprova
    source: FR7.6, NFR8, AC2.1.7
  - id: BR1.8
    statement: O tenant continua vindo do contexto de autenticação e a busca não lê dado de cliente; a rota continua isolada entre contas.
    category: authorization
    applies_to: ScannerController, a rota no tenancy/route-registry.yml
    trigger: qualquer pedido da lista
    logic: SE um tenantId vem no pedido ENTÃO é ignorado, como hoje; a resposta com busca é a mesma para duas contas no mesmo instante
    violation: o teste de isolamento da rota com search reprova
    source: FR7.1, NFR8, AC2.1.11
  - id: BR1.9
    statement: O contrato e as listas fechadas mudam juntos; o schema de search não leva pattern nem maxLength.
    category: policy
    applies_to: openapi-guest.yaml, GuestOpenApiContractTest, U7ContractsTest, RouteRegistryTest, tipos gerados do apps/web, check:api
    trigger: o commit que acrescenta search
    logic: SE search entra na rota ENTÃO entra no openapi-guest.yaml, os tipos do web são gerados de novo e os testes de lista fechada passam no mesmo commit; ListingRequest e ScannerQuery mantêm o construtor secundário com a assinatura de hoje
    violation: a CI reprova
    source: FR7.1, NFR8, AC2.1.11
  - id: BR1.10
    statement: A busca não cria índice, tabela nem migração e não muda o limite de 60 leituras por minuto do ScannerRateLimitFilter.
    category: constraint
    applies_to: apps/api, ScannerRateLimitFilter
    trigger: o desenho e o código da U2
    logic: SE a meta do NFR5 não passa ENTÃO nada de índice entra; a decisão volta ao fundador com os números
    violation: a contagem de changesets dos Migration00xxIT e o teste do limitador reprovam
    source: NFR5.2, NFR6, AC2.5.3, AC2.1.8

  # BR2 — Busca na tela do scanner
  - id: BR2.1
    statement: O campo "Buscar token" é um input type=search nativo, o primeiro do formulário, com rótulo visível e o texto de ajuda "Símbolo ou endereço".
    category: constraint
    applies_to: ScannerFiltersForm
    trigger: carga do scanner
    logic: SE a tela carrega ENTÃO o campo aparece com rótulo pelo htmlFor, ajuda pelo aria-describedby e data-testid scanner-filter-search; o placeholder nunca é o nome
    violation: o teste Jest do formulário reprova
    source: FR10.2, desvio nº 21, AC2.3.3
  - id: BR2.2
    statement: A busca só sai ao clicar em "Aplicar" ou apertar Enter, uma leitura da lista por envio; digitar não lê nada.
    category: policy
    applies_to: ScannerFiltersForm, ScannerScreen
    trigger: digitação e envio do formulário
    logic: SE a pessoa digita ENTÃO nada é pedido; SE envia ENTÃO sai uma única leitura da lista
    violation: o teste Jest que conta as leituras reprova
    source: FR8.1, NFR6, AC2.1.8
  - id: BR2.3
    statement: O app apara o termo; vazio não envia search, e termo longo demais ou fora do formato mostra o erro junto do campo e não envia nada.
    category: validation
    applies_to: filters.ts (validação), ScannerFiltersForm
    trigger: envio do formulário
    logic: SE o termo aparado é vazio ENTÃO o endereço e o pedido vão sem search; SE passa de 44 caracteres ou tem caractere fora de ^[A-Za-z0-9$._-]+$ ENTÃO o erro do catálogo aparece abaixo do campo (aria-invalid, aria-describedby, data-testid scanner-filter-search-error) e nenhum pedido sai
    violation: os testes Jest de filters.ts e do formulário reprovam
    source: FR7.7, AC2.1.5
  - id: BR2.4
    statement: A busca fica no endereço da página como os filtros; mudar a busca volta à primeira página, e a paginação mantém a busca.
    category: constraint
    applies_to: filters.ts (fromSearchParams, toSearchParams), ScannerScreen
    trigger: envio, carga com endereço e troca de página
    logic: SE o endereço tem search ENTÃO o campo e o pedido o usam; SE a busca muda ENTÃO o cursor é descartado; a página seguinte leva o mesmo search
    violation: os testes Jest de filters.ts e da paginação reprovam
    source: FR7.5, AC2.1.4
  - id: BR2.5
    statement: Durante a carga, a tabela fica no lugar com "Carregando a lista…" em aria-live="polite" e o detalhe mostra o último token escolhido.
    category: constraint
    applies_to: ScannerScreen
    trigger: envio de busca ou de filtros
    logic: SE a lista está carregando ENTÃO a região da tabela mantém a altura e mostra o texto de carga, e o detalhe não muda
    violation: o teste Jest do estado de carga reprova
    source: FR8.2, AC2.1.9
  - id: BR2.6
    statement: Uma busca sem resultado mostra "Nenhum token encontrado para "<termo>"." e "Limpar busca"; o detalhe mostra "Escolha um token na lista."; "Limpar busca" esvazia o campo, volta a lista sem search e põe o foco no campo.
    category: policy
    applies_to: ScannerScreen, AssessmentPanel
    trigger: resposta vazia com search
    logic: SE a resposta tem 0 tokens e há busca ENTÃO o estado sem resultado da busca aparece (data-testid scanner-search-empty, botão scanner-search-clear); SE a pessoa ativa Limpar busca ENTÃO o endereço perde search, sai uma leitura e o foco vai ao campo
    violation: o teste Jest do estado sem resultado reprova
    source: FR8.3, AC2.1.10
  - id: BR2.7
    statement: Um 400 da busca não é repetido e mostra abaixo do campo a mensagem de formato do catálogo, nunca o texto do servidor; 429 e 503 seguem os estados de hoje.
    category: policy
    applies_to: ScannerScreen
    trigger: resposta 400, 429 ou 503
    logic: SE 400 com search na lista de campos ENTÃO mostra o erro do campo; SE 429 ENTÃO respeita Retry-After; SE 503 ENTÃO mostra fonte indisponível, como hoje
    violation: o teste Jest de erros reprova
    source: FR7.8, C1, AC2.1.6

  # BR3 — Layout do scanner (Scanner, ScannerEscuro)
  - id: BR3.1
    statement: A tabela fica na região "Tabela de tokens" sob o h2 "Tokens", com as 7 colunas Token, Preço, 24h, Tendência, Volume 24h, Liquidez e Cobertura, nessa ordem, e a nota sobre "desconhecido" abaixo dela.
    category: constraint
    applies_to: ScannerScreen, ScannerTable, catálogo do scanner
    trigger: carga da lista
    logic: SE a lista carrega ENTÃO a tabela tem só essas 7 colunas (columnheader, tbody, tr, td de hoje); Holders, Idade e Risco vão ao detalhe (desvio nº 9)
    violation: os testes Jest da tabela e o smoke.spec.ts reprovam
    source: FR10.1, AC2.3.2
  - id: BR3.2
    statement: À vista ficam "Buscar token", "Liquidez mínima (US$)", "Ordenar por", "Mais filtros" e "Aplicar"; "Mais filtros" é um botão nativo com aria-expanded e aria-controls que mostra os outros 6 campos no mesmo formulário.
    category: constraint
    applies_to: ScannerFiltersForm
    trigger: carga e clique em Mais filtros
    logic: SE nenhum dos 6 campos (Idade máxima, Volume 24h mínimo, Holders mínimo, Risco máximo, Fonte, Ordem) tem valor no endereço ENTÃO o bloco começa fechado (hidden); SENÃO começa aberto; abrir e fechar mantém o foco no botão
    violation: o teste Jest do bloco reprova
    source: FR10.2, AC2.3.3
  - id: BR3.3
    statement: "Ordenar por" mostra só as 5 ordens da API, com os rótulos do catálogo, sem "Variação 24h".
    category: constraint
    applies_to: ScannerFiltersForm, SORT_FIELDS
    trigger: carga do formulário
    logic: SE o select abre ENTÃO mostra AGE, LIQUIDITY, VOLUME_24H, HOLDERS e RISK_SCORE
    violation: o teste Jest das opções reprova
    source: FR10.3, AC2.3.4
  - id: BR3.4
    statement: Os campos que specs e testes dirigem continuam nativos e com os data-testid de hoje.
    category: constraint
    applies_to: ScannerFiltersForm
    trigger: qualquer mudança do formulário
    logic: SE um campo é dirigido por selectOption, fill ou selectOptions ENTÃO continua select ou input nativo com scanner-filter-<nome>, scanner-filter-age, scanner-filter-source, scanner-sort, scanner-order e scanner-filters-apply
    violation: os specs e os testes Jest reprovam
    source: AC1.6.8, team.md "Controles que os testes dirigem"
  - id: BR3.5
    statement: Toda célula com dado ausente mostra "desconhecido" no selo neutro e mantém data-status="UNKNOWN"; nunca um zero.
    category: policy
    applies_to: ScannerTable, MarketValueCell, Change24hCell, TrendCell, o detalhe
    trigger: campo ausente
    logic: SE o valor é unknown ENTÃO o texto é desconhecido e o data-status é UNKNOWN; a dica própria das células (role=tooltip, hidden) continua
    violation: o smoke.spec.ts e os testes Jest das células reprovam
    source: FR5, AC1.6.3, AC2.2.5
  - id: BR3.6
    statement: Em 360 px a página não rola para o lado; a tabela rola dentro do TableScroll e o detalhe fica embaixo da tabela.
    category: constraint
    applies_to: ScannerScreen
    trigger: largura menor que 1280 px
    logic: SE a largura é menor que 1280 px ENTÃO o detalhe vai para baixo da tabela, na largura toda, sem sticky; a partir de 1280 px fica ao lado, com base de 20rem e xl:sticky
    violation: os specs de 320 px e 360 px reprovam
    source: AC1.6.9

  # BR4 — Detalhe fixo e o botão (C6)
  - id: BR4.1
    statement: O detalhe é um aside sempre presente, sem role="dialog" e sem botão "Fechar", ligado ao h2 do token por aria-labelledby; sem token escolhido, mostra "Escolha um token na lista.".
    category: constraint
    applies_to: AssessmentPanel (data-testid assessment-panel, id assessment-title)
    trigger: carga do scanner e escolha de linha
    logic: SE não há token escolhido ENTÃO o aside mostra o texto de escolha (data-testid assessment-empty); SE há ENTÃO o h2 é o símbolo e a linha abaixo traz fonte e horário; o aside não é região viva
    violation: o teste Jest do detalhe reprova
    source: FR8.3, FR10.4, Q1, AC2.3.5
  - id: BR4.2
    statement: O detalhe mostra Liquidez, Volume 24h, Holders, Idade e Risco, cada um com data-testid e data-status próprios, e o seletor do gráfico com 1h, 4h e 1D, sem 5 min.
    category: constraint
    applies_to: AssessmentPanel, TokenDetailPriceChart
    trigger: token escolhido
    logic: SE um campo falta ENTÃO mostra desconhecido com data-status UNKNOWN (assessment-liquidity, assessment-volume, assessment-holders, assessment-age, assessment-risk); o Risco segue as regras de hoje (sem score com cobertura insuficiente); o seletor é um grupo de botões com aria-pressed
    violation: os testes Jest do detalhe e o u4-discovery reprovam
    source: FR10.4, desvios nº 6 e nº 9, AC2.3.5
  - id: BR4.3
    statement: Escolher uma linha marca a linha com aria-selected e o fundo de linha escolhida e troca o detalhe, sem mover o foco nem rolar a página.
    category: policy
    applies_to: ScannerTable, ScannerScreen
    trigger: clique ou Enter na linha
    logic: SE a pessoa escolhe uma linha ENTÃO só o detalhe muda; o foco fica na linha
    violation: o teste Jest de escolha reprova
    source: FR10.4, AC1.6.8
  - id: BR4.4
    statement: O detalhe termina com o link "Criar bot PAPER com este token", para /bots/new?chain=<chain>&mint=<mint>, para qualquer token mostrado, inclusive com campos desconhecido, sem classificar o token.
    category: policy
    applies_to: AssessmentPanel (data-testid assessment-create-bot)
    trigger: token escolhido
    logic: SE há token no detalhe ENTÃO aparece o Link do Next com chain e mint codificados na query; nenhuma regra de score ou cobertura esconde o link
    violation: o teste Jest do link reprova
    source: FR9.1, FR9.5, C6, AC2.2.1, AC2.2.5
  - id: BR4.5
    statement: A entrada /bots/new guarda a query na origem quando a sessão falta ou expirou; o safeOrigin não muda.
    category: authorization
    applies_to: BotCreate, useRequireSession
    trigger: abrir /bots/new?chain=&mint= sem sessão ou com sessão expirada
    logic: SE a sessão falta ENTÃO a origem enviada à entrada é /bots/new mais a query atual; depois do login, o safeOrigin de hoje aceita só caminhos da lista de rotas e manda o resto ao painel
    violation: os testes Jest de useRequireSession e de origin.ts reprovam
    source: FR9.1, C6, AC2.2.1
  - id: BR4.6
    statement: O assistente aberto pelo link começa novo, na etapa 1 com Simulado e Escolher tokens marcados; nada é criado antes de "Criar rascunho"; depois dele, o token aparece uma vez só na seleção e os rascunhos que já existem não mudam.
    category: policy
    applies_to: BotCreate, BotWizard (comportamento de hoje, conferido por testes)
    trigger: ativar o link
    logic: SE a pessoa sai da etapa 1 sem Criar rascunho ENTÃO nenhum bot existe; SE cria ENTÃO o mint entra na seleção sem repetir; o REAL desligado deixa o modo Real indisponível, como hoje; a etapa 2 mostra desconhecido onde faltar dado
    violation: os testes Jest de BotCreate e do assistente reprovam
    source: FR9.1 a FR9.5, AC2.2.1 a AC2.2.5

  # BR5 — Painel (Main, PainelEscuro)
  - id: BR5.1
    statement: Com a fonte simulada, o painel mostra "Fonte simulada ativa. Os dados de mercado não são reais.".
    category: policy
    applies_to: DataNoticesBanner
    trigger: carga do painel com a fonte simulada
    logic: SE a fonte em uso é simulada ENTÃO o aviso do catálogo aparece no topo do conteúdo; os avisos de dados desatualizados de hoje continuam
    violation: o teste Jest do aviso reprova
    source: FR11.1, AC2.4.2
  - id: BR5.2
    statement: Os cartões "Simulado · PAPER" e "Real · carteira do bot" mostram o resultado desde o início, cada um só do próprio modo e na própria unidade, com os bots ativos do modo, e nada soma os dois.
    category: policy
    applies_to: DashboardModeCards (data-testid dashboard-mode-cards)
    trigger: carga do painel
    logic: SE o painel carrega ENTÃO cada cartão lê só o seu modo, PAPER em US$ e REAL em SOL (formatado só por features/real/money.ts), com "desde o início" no lugar de "P&L do período" (desvio nº 3) e os textos "Simulado: não é dinheiro real." e "Os dois modos nunca são somados."; o comportamento com o REAL desligado é o de hoje
    violation: os testes Jest dos cartões e os testes de separação entre modos reprovam
    source: FR11.2, AC2.4.3
  - id: BR5.3
    statement: O cartão "Do scanner" mostra os 4 primeiros tokens da lista na ordem padrão, da mesma leitura que o painel já faz, com a variação de 24 h da leitura da tendência; as linhas são texto, sem link.
    category: policy
    applies_to: o cartão novo do painel (data-testid dashboard-scanner-card), dashboard-loader
    trigger: carga do painel
    logic: SE o painel carrega ENTÃO a leitura da lista passa de limit=1 a limit=4, sem filtro nem busca, e uma leitura da tendência traz a variação dos 4; um campo ausente mostra desconhecido no selo neutro; lista vazia mostra o texto de vazio do catálogo e erro mostra o CardError de hoje
    violation: os testes Jest do cartão reprovam
    source: FR11.3, Q3, AC2.4.4
  - id: BR5.4
    statement: "Seus bots" é uma tabela com Nome, Modo, Estado, P&L e Última ordem e o link "Novo bot"; cada P&L fica na unidade do próprio modo, sem total. A coluna "Ações" com "Pausar" e a linha de contagem dependem da Q4, com o fundador.
    category: policy
    applies_to: BotsCard, BotRow (data-testid dashboard-bots-card, dashboard-bot-row-<id>, dashboard-bot-state-<id>)
    trigger: carga do painel
    logic: SE o painel carrega ENTÃO a tabela lista os bots que o cartão de hoje lista, com os dados que o painel já lê (bots, última ordem e P&L por bot do modo); o link Novo bot vai a /bots/new; o estado continua com o texto do catálogo e o motivo da pausa
    violation: os testes Jest do cartão e o u9-dashboard reprovam
    source: FR11.3, AC2.4.4
  - id: BR5.5
    statement: O ajuste do spec u9-dashboard e dos testes Jest do cartão de bots segue a resposta da Q4 e entra na lista do resumo da Unit, sem apagar caso.
    category: policy
    applies_to: e2e/u9-dashboard/smoke.spec.ts, BotsCard e BotRow nos testes Jest
    trigger: a decisão da Q4
    logic: SE Q4 = A ENTÃO o spec não muda e o desvio nº 22 entra na lista; SE Q4 = B ENTÃO o caso pausa e confere pelo detalhe do bot e lê a contagem nos cartões por modo
    violation: a contagem de casos do verify.sh fica abaixo de 111
    source: AC1.6.2, AC1.6.4
  - id: BR5.6
    statement: O gráfico do P&L PAPER do painel abre em 7D.
    category: policy
    applies_to: PnlChartCard
    trigger: carga do painel
    logic: SE o painel carrega ENTÃO o período inicial é 7D com aria-pressed; 1D e 30D continuam a um clique
    violation: os testes Jest do gráfico e o zz-pnl-chart reprovam
    source: FR11.3, Q5, AC2.4.4
  - id: BR5.7
    statement: O painel segue a ordem e a grade da prancheta, com um só h1 na moldura; o foco ao abrir vai ao título do primeiro cartão na ordem de leitura.
    category: constraint
    applies_to: DashboardScreen, layout.ts
    trigger: carga do painel
    logic: SE a largura é de 1280 px ou mais ENTÃO aviso, os dois cartões por modo, gráfico ao lado de Do scanner e Seus bots, como a prancheta; abaixo disso, uma coluna; o foco vai ao h2 "Simulado · PAPER"
    violation: os testes Jest do painel e os specs de largura reprovam
    source: FR11, AC2.4.1, AC1.6.8, AC1.6.9

  # BR6 — Provas e testes da parte (US1.6 aplicada à B2)
  - id: BR6.1
    statement: Os ajustes de spec e de Jest desta parte seguem a política do canvas aprovado e entram na lista do resumo da Unit; nenhum caso é apagado e os casos do verify.sh ficam em 111 ou mais.
    category: policy
    applies_to: smoke.spec.ts e keyboard.spec.ts (U1 do MVP), u4-discovery, zz-pnl-chart, canvas-fidelity-slice, u9-dashboard e os testes Jest do scanner e do painel
    trigger: o fim da parte
    logic: SE um spec ou teste lia texto, coluna ou ordem do Tab que mudou ENTÃO confere o mesmo comportamento pelo texto ou lugar novo (Price vira Preço; holders unknown no detalhe, pela Q2; 7D e depois 1D, pela Q5); data-testid, data-status, data-state, ids, papéis e estrutura continuam, exceto o papel dialog do detalhe (Q1), que nenhum spec lê
    violation: a contagem com playwright test --list fica abaixo da referência
    source: AC1.6.1, AC1.6.4, NFR1
  - id: BR6.2
    statement: O spec da fatia ganha, só de leitura, a busca de um símbolo, o estado sem resultado com "Limpar busca" e o endereço do link "Criar bot PAPER com este token", sem criar bot.
    category: policy
    applies_to: e2e/canvas-fidelity-slice/slice.spec.ts
    trigger: a parte B2
    logic: SE a fatia roda ENTÃO busca o começo de um símbolo da primeira página e confere que todas as linhas começam por ele, busca um termo sem resultado, limpa, escolhe uma linha e confere o href do link; nenhuma violação de CSP
    violation: o job smoke e o job e2e reprovam
    source: AC2.1.1, AC2.1.10, AC2.2.1, AC1.6.10
  - id: BR6.3
    statement: A suíte de capturas ganha o detalhe do token, que espera o detalhe pronto por data-testid antes da foto; o run do captures nos dois temas fica para o fim do intent.
    category: policy
    applies_to: apps/web/e2e-captures/captures.spec.ts
    trigger: a parte B2
    logic: SE a captura do scanner roda ENTÃO escolhe a primeira linha e espera assessment-detail antes da foto; o run único nos dois temas acontece depois da U5 (decisão do fundador de 2026-12-14)
    violation: a revisão visual do fim do intent não tem a foto do detalhe
    source: AC1.6.6
  - id: BR6.4
    statement: Textos só nos catálogos, sem style, sem pacote novo, com a CSP de hoje, e o piso de 80% em Jest e JaCoCo.
    category: constraint
    applies_to: features/scanner/*, features/dashboard/*, lib/i18n/messages.ts, apps/api
    trigger: qualquer código da U2
    logic: SE um texto de interface é novo, inclusive aria-label ENTÃO vem do catálogo e entra na varredura de termos proibidos; nenhum componente gera o atributo style; real-lint.test.ts, lint-rules.test.ts e guest-bundle-test.mjs não mudam
    violation: os testes de guarda e o piso da CI reprovam
    source: AC1.6.5, AC1.6.10, AC1.6.11, AC1.6.12, AC1.6.13
  - id: BR6.5
    statement: Antes do push, rodam os testes de lista fechada que o parâmetro alcança e os testes de paridade entre os apps.
    category: policy
    applies_to: U7ContractsTest, RouteRegistryTest, GuestOpenApiContractTest, check:api, lib/theme/parity.test.ts
    trigger: o push da U2
    logic: SE o commit muda a rota ou o contrato ENTÃO esses testes rodam antes do push
    violation: a CI fica vermelha
    source: AC2.1.11, project.md (Testing Posture)
  - id: BR6.6
    statement: A comparação lado a lado de Scanner, ScannerEscuro, Main e PainelEscuro só termina com os desvios nº 3, 6, 9, 10 e 21 (e o nº 22, se a Q4 for A); uma diferença nova volta ao fundador antes do código.
    category: policy
    applies_to: o fim da parte
    trigger: a comparação
    logic: SE um item reprova fora da lista ENTÃO vira linha da lista de diferenças e pergunta ao fundador
    violation: a parte não fecha
    source: AC1.6.1, AC1.6.2, AC2.3.1, AC2.4.1
  - id: BR6.7
    statement: Contraste, teclado, foco visível, rótulos e fieldset continuam valendo nos estados novos (busca, Mais filtros, sem resultado, detalhe vazio, Do scanner), nos dois temas.
    category: constraint
    applies_to: as telas do scanner e do painel
    trigger: qualquer estado novo
    logic: SE um estado é novo ENTÃO usa só as cores do tema e os componentes do kit; o bloco Mais filtros é um fieldset com legend; tudo funciona pelo teclado
    violation: os testes de contraste e os testes Jest de acessibilidade reprovam
    source: AC1.6.7, AC1.6.8

  # BR7 — Carga (ScannerLoadScenario)
  - id: BR7.1
    statement: A parte do scanner do cenário charts mistura leituras sem busca (metade), com começo de símbolo (um quarto) e com mint exato (um quarto), metade das com busca também com minLiquidity, por 20 pessoas.
    category: policy
    applies_to: scripts/load/charts.mjs
    trigger: run do cenário charts
    logic: SE o cenário roda ENTÃO tira os termos da primeira página lida (2 caracteres de um símbolo e um mint inteiro) e mede o p95 da lista com busca separado do sem busca
    violation: o load-test-charts.test.mjs reprova
    source: NFR5, AC2.5.1
  - id: BR7.2
    statement: As metas são p95 de até 1 s para a lista com busca e sem busca e cada contêiner abaixo de 900 MB; o relatório registra as pausas do GC e o heap usado, sem portão.
    category: calculation
    applies_to: scripts/load/charts.mjs
    trigger: fim do run
    logic: SE um p95 passa de 1 s ou um contêiner passa de 900 MB ENTÃO o run falha e o relatório diz qual medida; SE a meta da busca não passa ENTÃO nenhum índice entra e a decisão vai ao fundador com os números
    violation: o run do load-test fica vermelho
    source: NFR5, NFR5.2, AC2.5.1, AC2.5.3
  - id: BR7.3
    statement: O código fica em scripts/load/, com o teste node:test verde na CI, e a U2 entrega o texto pronto do load-test.yml; o run verde no SHA final é pré-condição da publicação, fora deste intent.
    category: policy
    applies_to: scripts/load/charts.mjs, scripts/load/load-test-charts.test.mjs, o resumo da Unit
    trigger: o fim da parte
    logic: SE a parte fecha ENTÃO o texto pronto acrescenta charts às opções do load-test.yml (se faltar) e o fundador o aplica; nenhum workflow muda pelas mãos do AI-DLC
    violation: a publicação não sai
    source: NFR5.1, NFR7, AC2.5.2, AC2.5.4
```

## Resumo

| Grupo | Regras | Do que trata |
|---|---|---|
| BR1 | BR1.1 a BR1.10 | busca no servidor: parâmetro, validação, prefixo, mint, literais, cursor, `unknown`, tenant, contrato, sem índice |
| BR2 | BR2.1 a BR2.7 | busca na tela: campo, envio, validação, endereço, carga, sem resultado, erros |
| BR3 | BR3.1 a BR3.6 | layout do scanner: 7 colunas, "Mais filtros", ordens, campos nativos, "desconhecido", 360 px |
| BR4 | BR4.1 a BR4.6 | detalhe fixo, campos, escolha de linha, link "Criar bot PAPER com este token", origem e assistente |
| BR5 | BR5.1 a BR5.7 | painel: aviso, cartões por modo, "Do scanner", "Seus bots" (Q4 pendente), 7D, grade e foco |
| BR6 | BR6.1 a BR6.7 | provas da parte: ajustes de teste, fatia, captura, guardas, listas fechadas, comparação, acessibilidade |
| BR7 | BR7.1 a BR7.3 | cenário de carga com a busca e o texto pronto do `load-test.yml` |

## Assumptions & Open Questions

- A Q4 espera o fundador; BR5.4 e BR5.5 ficam abertas só na coluna "Ações" e na linha de contagem.
