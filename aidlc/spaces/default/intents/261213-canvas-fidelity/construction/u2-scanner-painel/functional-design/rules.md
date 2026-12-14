# Regras — U2 `u2-scanner-painel`

Base: `functional-design-questions.md` desta pasta (Q1 a Q3, Q5 e Q6 com A; Q4 e Q7 com A por decisão do fundador; Q1 e Q3 com a premissa corrigida na revisão 1) [Q1] [Q2] [Q3] [Q4] [Q5] [Q6] [Q7], `inception/requirements-analysis/requirements.md` (FR7 a FR11; NFR5 a NFR8, e os NFR1, NFR2, NFR4, NFR9 a NFR14 que a US1.6 aplica a toda parte), `inception/user-stories/stories.md` (US2.1 a US2.5 e US1.6), `inception/contract-design/contract-summary.md` (C1, C2, C6), `inception/refined-mockups/interaction-spec.md` e `team.md` ("Busca de token: testes obrigatórios por risco", "Portão de carga da busca de token", "Troca de visual que segue um canvas aprovado", "Controles que os testes dirigem") [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q7]: as perguntas de `functional-design-questions.md`, nesta pasta.
- Decisões levadas dos requisitos não funcionais desta Unit (`construction/u2-scanner-painel/nfr-requirements/`): a Q3 (B, decisão do fundador de 2026-12-14, "Tirar search da URL") muda a BR2.4, a BR2.3, a BR2.6 e a BR6.2; a revisão 1 dos NFR (R-01, R-03, R-04) muda a BR7.1 e a BR7.3.
- Código de hoje conferido na revisão 1: `apps/web/src/features/auth/origin.ts` e `origin.test.ts`, `apps/web/e2e/u4-discovery/smoke.spec.ts`, `AssessmentPanel.tsx` e `AssessmentPanel.test.tsx`, `ScannerScreen.tsx` e `ScannerScreen.test.tsx`, `dashboard-loader.ts`, `DashboardProvider.tsx`, `DashboardScreen.test.tsx`, `dashboard-state.test.ts`, `ScannerRateLimitFilter.java`, `ScannerProperties.java`, `application.yml`, `application-loadtest.yml`, `schema.d.ts` (`ScannerRow.change24h`) e `scripts/load/charts.mjs`.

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
    logic: SE há busca ENTÃO os contadores total, excludedByUnknown e pendingNewTokens contam só os tokens que casam; o filtersDigest acrescenta |search=<prefixo em minúsculas>|mint=<mint ou vazio>; SE o cursor veio de outra busca ou de nenhuma ENTÃO é recusado como os cursores de hoje. Testes do digest, com resultado conhecido - (a) sem busca, o digest é o de hoje, byte a byte; (b) bonk e BONK (termos curtos, sem mint) geram o mesmo digest, porque o prefixo vai em minúsculas; (c) um mint de 44 caracteres Base58 e o mesmo texto com caixa trocada (MINT e mint, os dois Base58 válidos) geram digests diferentes, porque o mint vai com a caixa original, e o cursor de um é recusado no pedido do outro; (d) a mesma busca com e sem minLiquidity gera digests diferentes
    violation: o teste do digest (casos a a d) e o teste da página seguinte reprovam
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
    statement: A busca não cria índice, tabela nem migração e não muda o limite do ScannerRateLimitFilter - 60 leituras por pessoa em 60 s no grupo scanner (SCANNER_RATE_LIMIT_PER_MINUTE, padrão 60 no application.yml), um só balde para a lista, a tendência e a série de preço do detalhe.
    category: constraint
    applies_to: apps/api, ScannerRateLimitFilter, ScannerProperties
    trigger: o desenho e o código da U2
    logic: SE a meta do NFR5 não passa ENTÃO nada de índice entra; a decisão volta ao fundador com os números; a leitura do cartão "Do scanner" (BR5.8) cai no mesmo grupo scanner e também não muda o limite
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
    logic: SE o termo aparado é vazio ENTÃO o pedido vai sem search (o endereço nunca leva search, BR2.4); SE passa de 44 caracteres ou tem caractere fora de ^[A-Za-z0-9$._-]+$ ENTÃO o erro do catálogo aparece abaixo do campo (aria-invalid, aria-describedby, data-testid scanner-filter-search-error) e nenhum pedido sai
    violation: os testes Jest de filters.ts e do formulário reprovam
    source: FR7.7, AC2.1.5
  - id: BR2.4
    statement: A busca vive só no estado da tela do scanner, nunca no endereço da página nem no histórico do navegador; os demais filtros, a ordem e o sentido continuam no endereço, como hoje; mudar a busca volta à primeira página, e a paginação mantém a busca. Desvio do FR7.5 e da AC2.1.4 ("fica no endereço da página") decidido pelo fundador na Q3 dos NFR (B, 2026-12-14, "Tirar search da URL").
    category: constraint
    applies_to: filters.ts (fromSearchParams, toSearchParams), ScannerScreen (estado da busca, apply, router.replace)
    trigger: envio, carga com endereço, troca de página e recarga
    logic: SE a pessoa envia um termo válido ENTÃO o termo aparado vai ao estado da tela e ao pedido (listTokens com search), e o router.replace leva só os demais filtros, a ordem e o sentido - o toSearchParams nunca escreve search; SE o endereço traz search (link antigo ou digitado) ENTÃO o fromSearchParams o ignora - o campo começa vazio, o pedido vai sem search e o router.replace seguinte o tira do endereço; SE a busca muda ENTÃO o cursor é descartado; a página seguinte leva o mesmo search do estado; SE a página é recarregada ou aberta por link ENTÃO a busca se perde e a lista volta sem busca, com os filtros do endereço. Por que - um texto colado por engano no campo (uma chave secreta de 32 bytes em Base58 tem 43 ou 44 caracteres e é indistinguível de um mint) não fica no endereço, no histórico nem num link compartilhado; o pedido à API continua com ?search= (C1 sem mudança), e o rastro no log de acesso do balanceador é o risco aceito pelo fundador (security-requirements.md, tabela de ameaças). Testes - filters.test.ts (toSearchParams com termo não escreve search; fromSearchParams com search não o lê); ScannerScreen.test.tsx (depois de Aplicar com termo válido, router.replace sem search e listTokens com search; a página seguinte com o mesmo search; montar a tela de novo começa com o campo vazio e o pedido sem search; um endereço com search não preenche o campo)
    violation: os testes Jest de filters.ts, da ScannerScreen e da paginação reprovam, ou o spec da fatia acha search= no endereço
    source: FR7.5 (desvio decidido pelo fundador, Q3 dos NFR), AC2.1.4, NFR8.14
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
    logic: SE a resposta tem 0 tokens e há busca ENTÃO o estado sem resultado da busca aparece (data-testid scanner-search-empty, botão scanner-search-clear), com o mesmo texto para qualquer termo - começo de símbolo ou mint de 32 a 44 caracteres Base58 (inclusive um mint colado com caixa errada, que não casa pelo mint e quase nunca pelo prefixo); não há texto próprio para mint; o termo mostrado é o termo aparado, como texto (nunca HTML); SE a pessoa ativa Limpar busca ENTÃO o termo sai do estado da tela (o endereço já não o tinha, BR2.4), sai uma leitura sem search e o foco vai ao campo
    violation: o teste Jest do estado sem resultado reprova (um caso com termo curto e um com mint de 44 caracteres, os dois com o mesmo texto)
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
    statement: '"Ordenar por" mostra só as 5 ordens da API, com os rótulos do catálogo, sem "Variação 24h".'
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
    statement: O detalhe é um aside sempre presente (papel complementary), sem role="dialog" e sem botão "Fechar", ligado ao h2 do token por aria-labelledby e logo depois da tabela na ordem do DOM; sem token escolhido, mostra "Escolha um token na lista." e não chama nada; com token, chama a avaliação (GET /api/v1/tokens/{chain}/{mint}/assessment) como hoje.
    category: constraint
    applies_to: AssessmentPanel (data-testid assessment-panel, id assessment-title, data-testid assessment-empty novo), ScannerScreen
    trigger: carga do scanner e escolha de linha
    logic: SE não há token escolhido ENTÃO o aside mostra só o texto de escolha (data-testid assessment-empty), sem h2 visível (o interaction-spec.md não desenha título no estado sem escolha), e leva o nome acessível "Detalhe do token" por aria-label do catálogo, que não muda nada na tela; nenhum campo do detalhe (assessment-detail, assessment-liquidity e os demais, token-price-summary, token-price-chart, assessment-create-bot) existe no DOM e nenhuma chamada sai (nem a avaliação nem a série de preço); SE há ENTÃO o h2 é o símbolo e a linha abaixo traz fonte e horário, sai uma chamada da avaliação por token escolhido (a mesma de hoje, no grupo assessment do limitador) e a série de preço do gráfico, como hoje; trocar de token cancela a resposta da avaliação antiga (key por token, como hoje); o aside não é região viva, e a região de carga da avaliação continua com aria-live como hoje; vir depois da tabela no DOM mantém a ordem do Tab de hoje (linha, depois as células de valor, depois o detalhe)
    violation: os testes Jest do detalhe reprovam (sem token não há chamada nem campo; com token há uma chamada)
    source: FR8.3, FR10.4, Q1, AC2.3.5
  - id: BR4.2
    statement: Com token escolhido, o detalhe mostra, nesta ordem, o topo com preço e variação de 24 h, o gráfico com o seletor 1h, 4h e 1D (sem 5 min), os campos Liquidez, Volume 24h, Holders, Idade e Risco, cada um com data-testid e data-status próprios, o bloco do Indicador da avaliação de hoje, sem mudança de conteúdo nem de data-testid, e por fim o link de BR4.4.
    category: constraint
    applies_to: AssessmentPanel, TokenPriceSummary, TokenDetailPriceChart
    trigger: token escolhido
    logic: 'SE um campo falta ENTÃO mostra desconhecido com data-status UNKNOWN (assessment-liquidity, assessment-volume, assessment-holders, assessment-age, assessment-risk); o Risco segue as regras de hoje (sem score com cobertura insuficiente); o seletor é um grupo de botões com aria-pressed. O bloco do Indicador continua o de hoje, dentro do mesmo detalhe e com os mesmos data-testid - assessment-loading ("Carregando avaliação", sem número provisório, na região aria-live), assessment-detail, assessment-in-validation ("Indicador em validação"), assessment-score ("Indicador: N de 100 — Risco ..."), assessment-scale, assessment-raised, assessment-unavailable e assessment-unavailable-reason (indicador indisponível com o motivo e sem score), assessment-decision ("Avaliação: ELIGIBLE" ou "Avaliação: NO_TRADE"), assessment-version, assessment-coverage, assessment-computed-at, a nota de fonte e a tabela assessment-factors com assessment-factor-<id>, -stale e -contribution; os estados assessment-error e assessment-not-found continuam; nada do Indicador sai, porque é ele que mostra NO_TRADE e o motivo de um score indisponível (regra NEVER de score com cobertura insuficiente); a prancheta não desenha o bloco, e ele fica como já está no produto (dentro da lista fechada, sem desvio novo: o desvio nº 9 já leva os dados da avaliação ao detalhe)'
    violation: os testes Jest do detalhe (AssessmentPanel.test.tsx) e o u4-discovery reprovam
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
    statement: A entrada /bots/new guarda a query na origem quando a sessão falta ou expirou, e, pela Q7 (A, decisão do fundador de 2026-12-14, "Acrescentar /bots/new"), o caminho exato /bots/new entra em GUEST_ROUTES de apps/web/src/features/auth/origin.ts, para que o safeOrigin devolva a pessoa a /bots/new?chain=..&mint=.. depois do login.
    category: authorization
    applies_to: BotCreate, useRequireSession, origin.ts (GUEST_ROUTES, safeOrigin), origin.test.ts, LoginScreen
    trigger: abrir /bots/new?chain=&mint= sem sessão ou com sessão expirada
    logic: SE a sessão falta ou expirou ENTÃO o BotCreate passa ao useRequireSession a origem /bots/new mais a query atual (só chain e mint, codificados pelo URLSearchParams), e a entrada recebe /entrar?origem=<origem codificada>; depois do login, o safeOrigin continua igual em tudo menos a lista - recusa caracteres de controle, barra invertida, o que não começa por exatamente uma "/", decodifica uma vez e repete as conferências, e só então compara o caminho sem query nem fragmento com GUEST_ROUTES pela igualdade exata. GUEST_ROUTES passa a ser ['/', '/scanner', '/conta', '/bots', '/pnl', '/bots/new'] - só o caminho exato, sem prefixo; /bots/new/<botId> (o assistente) e /bots/<botId> continuam indo ao painel, como hoje. A query só passa quando o caminho é da lista (regra de hoje), e o valor devolvido é o recebido, sem montagem. Os valores chain e mint que voltam continuam dados não confiáveis - o BotCreate só os repassa na query ao assistente, e a API valida o mint ao entrar na seleção, como hoje. Mudança num teste de segurança (origin.test.ts, BR4.2 e NFR6.11 do MVP), por decisão registrada do fundador (Q7) - (a) o caso da lista passa a esperar a lista com /bots/new; (b) /bots/new e /bots/new?chain=solana&mint=<mint de teste> são aceitos e devolvidos sem mudança; (c) //exemplo.com, /\exemplo.com, /%2F%2Fexemplo.com, /%2f%2fexemplo.com, /bots/new/../admin e /bots/newx continuam indo ao painel; nenhum caso de hoje é apagado. Testes Jest novos - useRequireSession (ou BotCreate) envia origem com a query de /bots/new?chain=..&mint=.. quando a sessão falta e quando expirou; e a LoginScreen, com origem=/bots/new?chain=..&mint=.. (codificada), leva a pessoa a /bots/new?chain=..&mint=.. depois do login, com chain e mint intactos
    violation: os testes Jest de origin.ts, de useRequireSession ou BotCreate e da LoginScreen reprovam
    source: FR9.1, C6, Q7, AC2.2.1
  - id: BR4.6
    statement: O assistente aberto pelo link começa novo, na etapa 1 com Simulado e Escolher tokens marcados; nada é criado antes de "Criar rascunho"; depois dele, o token aparece uma vez só na seleção e os rascunhos que já existem não mudam.
    category: policy
    applies_to: BotCreate, BotWizard (comportamento de hoje, conferido por testes)
    trigger: ativar o link
    logic: SE a pessoa sai da etapa 1 sem Criar rascunho ENTÃO nenhum bot existe; SE cria ENTÃO o mint entra na seleção sem repetir; o REAL desligado deixa o modo Real indisponível, como hoje; a etapa 2 mostra desconhecido onde faltar dado
    violation: os testes Jest de BotCreate e do assistente reprovam
    source: FR9.1 a FR9.5, AC2.2.1 a AC2.2.5
  - id: BR4.7
    statement: Com um token escolhido, Esc limpa a escolha - o detalhe volta a "Escolha um token na lista.", os campos do detalhe somem, a linha perde aria-selected e o foco volta ao botão da linha que estava escolhida.
    category: policy
    applies_to: AssessmentPanel (ouvinte de teclado de hoje), ScannerScreen (select, focusAfterClose), ScannerTable
    trigger: tecla Escape com um token escolhido
    logic: SE há token escolhido e a pessoa aperta Esc ENTÃO a TokenSelection fica vazia (selected e o token do detalhe), o aside mostra assessment-empty e nenhum campo do detalhe fica no DOM, e o foco vai a scanner-row-select-<mint> (o mecanismo focusAfterClose de hoje); SE não há token escolhido ENTÃO Esc não faz nada. O ouvinte continua no document, como hoje, mas só existe com token escolhido e ignora o Esc quando o evento já foi tratado (defaultPrevented), quando o foco está num input, select ou textarea (o Esc nativo do campo type=search limpa o texto e não a escolha) ou dentro de um elemento com role="dialog" (o diálogo de Feedback e o menu em painel lateral fecham sozinhos, sem limpar a escolha). Por que esta opção - mantém com sentido todos os casos que leem o Esc (o u4-discovery espera o detalhe escondido e o foco de volta na linha; o Jest espera onClose e o foco na linha), dá ao teclado um jeito de sair do detalhe sem o botão "Fechar" e devolve o mesmo estado da carga e da busca sem resultado (SemEscolha). A outra opção, Esc só devolver o foco à linha sem esconder nada, deixaria o toBeHidden do u4-discovery sem conferência equivalente
    violation: o u4-discovery e os testes Jest do detalhe e da tela reprovam
    source: FR10.4, Q1, AC2.3.5, AC1.6.4, AC1.6.8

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
    logic: 'SE o painel carrega ENTÃO cada cartão lê só o seu modo, PAPER em US$ e REAL em SOL (formatado só por features/real/money.ts), com "desde o início" no lugar de "P&L do período" (desvio nº 3) e os textos "Simulado: não é dinheiro real." e "Os dois modos nunca são somados."; o comportamento com o REAL desligado é o de hoje'
    violation: os testes Jest dos cartões e os testes de separação entre modos reprovam
    source: FR11.2, AC2.4.3
  - id: BR5.3
    statement: O cartão "Do scanner" mostra os 4 primeiros tokens da lista na ordem padrão, cada um com símbolo, fonte, preço e variação de 24 h, todos vindos da mesma resposta da lista (ScannerRow.price e ScannerRow.change24h); as linhas são texto, sem link; o cartão não lê a rota de tendência.
    category: policy
    applies_to: o cartão novo do painel (data-testid dashboard-scanner-card, dashboard-scanner-row-<mint>, dashboard-scanner-price-<mint>, dashboard-scanner-change-<mint>), dashboard-loader, DashboardProvider
    trigger: carga do painel
    logic: SE o painel carrega ENTÃO sai a leitura de BR5.8 (lista com limit=4, sem filtro, sem busca e na ordem padrão) e o cartão mostra os itens na ordem da resposta; a fonte da linha é o nome da fonte do preço (price.source.name quando KNOWN; desconhecido quando o preço é UNKNOWN); a variação de 24 h é o campo change24h da linha, o mesmo valor da coluna "24h" do scanner (Change24hCell), porque a prancheta Main mostra só preço e variação, sem a linha de tendência; por isso o cartão não chama /api/v1/scanner/trends e não existe falha parcial entre lista e tendência. Falha parcial por campo - preço com status UNKNOWN ou change24h com status UNKNOWN mostra desconhecido no selo neutro com data-status UNKNOWN naquela célula, e o resto da linha e do cartão continua; nunca zero. Lista vazia (200 sem itens) mostra o texto de vazio do catálogo (data-testid dashboard-scanner-empty); falha da leitura mostra o CardError de hoje com "Tentar de novo", que repete só a leitura do cartão; 401 segue o fluxo de sessão expirada de hoje. Correção da revisão 1 - a premissa da Q3 de que o painel "já lê" a lista com limit=1 em toda carga era falsa (ver BR5.8)
    violation: os testes Jest do cartão reprovam (4 linhas na ordem da resposta, preço e variação desconhecido sem derrubar o cartão, vazio, erro e "Tentar de novo", nenhuma chamada de getScannerTrends)
    source: FR11.3, Q3, AC2.4.4
  - id: BR5.4
    statement: '"Seus bots" é uma tabela com Nome, Modo, Estado, P&L e Última ordem e o link "Novo bot"; cada P&L fica na unidade do próprio modo, sem total. Pela Q4 (A, decisão do fundador), a tabela ganha a coluna "Ações" com "Pausar" nos bots ativos (`dashboard-bot-pause-button-<id>`), e a linha de contagem (`dashboard-bots-counts`) fica logo abaixo da tabela, como desvio nº 22.'
    category: policy
    applies_to: BotsCard, BotRow (data-testid dashboard-bots-card, dashboard-bot-row-<id>, dashboard-bot-state-<id>)
    trigger: carga do painel
    logic: SE o painel carrega ENTÃO a tabela lista os bots que o cartão de hoje lista, com os dados que o painel já lê (bots, última ordem e P&L por bot do modo); o link Novo bot vai a /bots/new; o estado continua com o texto do catálogo e o motivo da pausa
    violation: os testes Jest do cartão e o u9-dashboard reprovam
    source: FR11.3, AC2.4.4
  - id: BR5.5
    statement: Pela Q4 (A), o spec u9-dashboard não muda; os testes Jest do cartão de bots seguem conferindo "Pausar" e a contagem, e o desvio nº 22 entra na lista fechada e no resumo da Unit, sem apagar caso.
    category: policy
    applies_to: e2e/u9-dashboard/smoke.spec.ts, BotsCard e BotRow nos testes Jest
    trigger: a decisão da Q4 (A)
    logic: 'SE o painel carrega ENTÃO "Pausar" aparece em cada bot ativo e a linha "Ativos: … · Pausados: …" aparece abaixo da tabela; o desvio nº 22 fica registrado'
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
  - id: BR5.8
    statement: O painel faz, em toda carga autenticada, uma leitura incondicional da lista para o cartão "Do scanner" (GET /api/v1/scanner/tokens?limit=4); o fallback das fontes de hoje passa a reaproveitar essa resposta em vez de ler de novo, e nada mais no painel lê o grupo scanner.
    category: constraint
    applies_to: dashboard-loader (loadScannerCard novo, loadSources), DashboardProvider (efeito de carga e o temporizador SOURCES_FALLBACK_MS), ScannerRateLimitFilter
    trigger: o painel abre com a sessão autenticada, ou "Tentar de novo" do cartão
    logic: Premissa corrigida - hoje o painel só lê a lista (listTokens com limit=1) no fallback, quando nenhum data.status chega em 5 s (DashboardProvider, loadSources), e não em toda carga; o cartão é tráfego novo. Leitura - SE o painel abre autenticado ENTÃO, junto com bots e reconciliação, sai uma única leitura listTokens({cursor null, limit 4}), em voo único (singleFlight), sem repetição periódica - o canal ao vivo não atualiza o cartão e o cartão não tem relógio; "Tentar de novo" do cartão repete só essa leitura. Relação com o fallback - o temporizador de 5 s continua; SE nenhum data.status chegou ENTÃO loadSources usa a resposta da leitura do cartão quando ela já terminou; SE ela ainda está em voo aos 5 s ENTÃO loadSources não espera e faz a própria leitura com limit=1 na hora, como hoje, e o resultado do cartão que chega depois não despacha as fontes (correção da revisão 1 do desenho NFR, R-05 - a versão anterior aguardava até 5 s a mais e levava o aviso das fontes a até 10 s; o prazo continua de 5 s no total e SOURCES_FALLBACK_MS não muda) - 200 dá SOURCES_LOADED com page.sources; 503 SOURCE_UNAVAILABLE dá SOURCES_LOADED com as fontes do erro, como hoje; SE a leitura do cartão falhou com 429 ENTÃO loadSources não faz uma segunda leitura imediata no mesmo balde e dá SOURCES_FAILED (o cartão e o aviso das fontes mostram o CardError com "Tentar de novo"), coberto por um caso novo no dashboard-state.test.ts; SE falhou por outro motivo (500, rede) ENTÃO loadSources faz a sua própria leitura com limit=1, como hoje, e uma falha dela dá SOURCES_FAILED; SE o loader é usado sem a leitura do cartão (testes do loader sozinho) ENTÃO loadSources lê limit=1 como hoje. Resultado - uma leitura da lista por abertura do painel no caso normal (antes eram zero ou uma) e no máximo duas quando a do cartão falha por motivo que não é 503. Limite - a leitura cai no grupo scanner do ScannerRateLimitFilter, 60 leituras por pessoa em 60 s (SCANNER_RATE_LIMIT_PER_MINUTE), o mesmo balde da lista, da tendência e da série de preço do scanner; a tela do scanner com o detalhe aberto gasta hoje até 11 leituras por minuto (4 da lista, 1 da tendência e 6 da série de preço, pelas contas de charts.mjs), então uma abertura do painel por minuto leva a 12 de 60; um 429 no cartão mostra o CardError e não derruba o resto do painel; o limite não muda (BR1.10). A leitura do painel entra na mistura do cenário charts (BR7.1)
    violation: os testes Jest do loader e do painel reprovam - (a) DashboardScreen - "without data.status in 5 s, the sources come from the scanner list" passa a conferir uma única chamada listTokens com {cursor null, limit 4} na abertura e o aviso "Fonte A sem atualização" só aos 5 s, sem segunda chamada (mesmo comportamento conferido - as fontes chegam pelo fallback de 5 s); (b) dashboard-state - "reads the sources from the scanner list of one row" não muda (loader sozinho, limit=1) e ganha um caso novo de reaproveitamento (cartão 200 então loadSources sem requisição nova; cartão 500 então loadSources lê limit=1; cartão ainda pendente aos 5 s então loadSources lê limit=1 na hora); (c) um caso novo confere que data.status antes de 5 s não usa a resposta do cartão para as fontes
    source: FR11.3, Q3, NFR6, AC2.4.4

  # BR6 — Provas e testes da parte (US1.6 aplicada à B2)
  - id: BR6.1
    statement: Os ajustes de spec e de Jest desta parte seguem a política do canvas aprovado e entram na lista do resumo da Unit; nenhum caso é apagado e os casos do verify.sh ficam em 111 ou mais.
    category: policy
    applies_to: smoke.spec.ts e keyboard.spec.ts (U1 do MVP), u4-discovery, zz-pnl-chart, canvas-fidelity-slice, u9-dashboard e os testes Jest do scanner e do painel
    trigger: o fim da parte
    logic: SE um spec ou teste lia texto, coluna, ordem do Tab ou comportamento que mudou ENTÃO confere o mesmo comportamento pelo texto ou lugar novo (Price vira Preço; holders unknown no detalhe, pela Q2; 7D e depois 1D, pela Q5; Esc limpa a escolha, por BR4.7); data-testid, data-status, data-state, ids e estrutura continuam; os únicos papéis que mudam são o dialog do detalhe, que vira complementary (Q1), e o botão assessment-close, que sai - os casos que os liam estão na tabela "Casos afetados (BR6.1)" abaixo, cada um com o comportamento equivalente conferido; nenhum caso é apagado e nenhum arquivo de spec sai do verify.sh, então a contagem com playwright test --list fica em 111 ou mais (a referência de 110 do commit 0367a99 mais o caso do canvas-fidelity-slice da U1)
    violation: a contagem com playwright test --list fica abaixo de 111, ou um caso da tabela fica sem a conferência equivalente
    source: AC1.6.1, AC1.6.4, NFR1
  - id: BR6.2
    statement: O spec da fatia ganha, só de leitura, a busca de um símbolo, o estado sem resultado com "Limpar busca" e o endereço do link "Criar bot PAPER com este token", sem criar bot.
    category: policy
    applies_to: e2e/canvas-fidelity-slice/slice.spec.ts
    trigger: a parte B2
    logic: SE a fatia roda ENTÃO busca o começo de um símbolo da primeira página e confere que todas as linhas começam por ele e que o endereço da página (page.url()) não tem search=, busca um termo sem resultado, limpa, escolhe uma linha e confere o href do link; nenhuma violação de CSP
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
    statement: A comparação lado a lado de Scanner, ScannerEscuro, Main e PainelEscuro só termina com os desvios nº 3, 6, 9, 10, 21 e 22 (Q4); uma diferença nova volta ao fundador antes do código.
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
    statement: A parte do scanner do cenário charts mistura leituras sem busca (metade), com começo de símbolo (um quarto) e com mint exato (um quarto), metade das com busca também com minLiquidity, alternando dentro de cada tipo, por 20 pessoas; lê o prefixo de controle CH e o prefixo largo PR (o pior caso da busca) duas vezes cada por pessoa, sobre um universo conferido antes da medida; e acrescenta a leitura do painel (lista com limit=4, BR5.8).
    category: policy
    applies_to: scripts/load/charts.mjs (scannerTraffic, scannerReadStats, scannerMarkdown), scripts/load/load-test-charts.test.mjs
    trigger: run do cenário charts
    logic: Mistura da lista (a cada 15 s por pessoa, SCANNER_LIST_PACE_MS) - pelo contador n de leituras da pessoa, n mod 4 igual a 0 ou 2 sem busca, 1 com prefixo e 3 com mint; nas leituras com busca, minLiquidity alterna dentro de cada tipo pela paridade de floor(n / 4) - par sem, ímpar com - então o prefixo sai sem minLiquidity em n = 1, 9, … e com ele em n = 5, 13, …, e o mint sai sem em n = 3, 11, … e com em n = 7, 15, … (tabela de n de 0 a 15 no NFR5.5 de performance-requirements.md); o relatório traz quantas leituras medidas caíram em cada um dos quatro cruzamentos, e um cruzamento sem leitura medida deixa o run vermelho. Correção da revisão 1 dos NFR (R-01) - a regra anterior, pela paridade de floor(n / 2), dava prefixo sempre sem e mint sempre com minLiquidity. Leitura do painel - cada pessoa lê GET /api/v1/scanner/tokens?limit=4, sem filtro nem busca, a cada 60 s (uma abertura do painel por minuto, mais do que o uso esperado, porque o cartão não se atualiza sozinho), com tempo, contagem e p95 próprios. Somando a tendência (a cada 60 s) e a série de preço do detalhe (priceTraffic, a cada 10 s) de hoje, cada pessoa passa de 11 para 12 leituras por minuto no grupo scanner (4 da lista, 1 do painel, 1 da tendência e 6 da série de preço), abaixo das 60 de produção (o perfil loadtest sobe o limite para 100000, então nenhum 429 vem do limitador no run). Termos - antes da medida, o cenário lê a primeira página (SCANNER_LIST_ROUTE, limit=100) de uma das pessoas; o prefixo são os 2 primeiros caracteres do símbolo da primeira linha cujo símbolo não é unknown (em qualquer caixa), tem 2 caracteres ou mais e cujos 2 primeiros caracteres casam com ^[A-Za-z0-9$._-]+$; SE nenhuma linha serve (símbolos unknown ou com menos de 2 caracteres) ENTÃO o prefixo é CH, o começo do símbolo CHRT semeado por chartsSamplesSql; o mint é o da primeira linha com mint de 32 a 44 caracteres Base58, e SE nenhuma serve ENTÃO chartsMint(0), também semeado. Universo do run e pior caso (correção da revisão 1 do desenho NFR, R-01) - a premissa anterior ("CH casando todos é o pior caso") estava errada duas vezes - os 100 CHRT só tinham token e observation_sample, sem linha em market_observation, e por isso não passavam por ListingMembership.observedRecently e CH casava 0 linhas; e o custo da consulta é proporcional aos candidatos que casam, então o pior caso de custo da rota é a lista sem busca sobre todo o universo, e o pior caso da busca é um prefixo largo. O universo do run não é o do beta (cerca de 400) - o cenário roda antes da medida as sementes dos 100 CHRT e dos 5 000 PRCE (chartsPriceSeedSql), mais os tokens das fontes simuladas, ou seja, mais de 5 100. Semente da busca - SE o cenário charts roda ENTÃO, logo depois de chartsSamplesSql, ele grava em market_observation uma observação de PRICE KNOWN, recente, para cada CHRT, sem nenhum campo de liquidez, volume, holders ou criação, para que os CHRT estejam na lista e, com minLiquidity, sigam o caminho unknowns. Termos fixos - a 1ª e a 2ª leituras com prefixo medidas de cada pessoa (depois do aquecimento) usam CH, a 3ª e a 4ª usam PR, e as seguintes o termo tirado; cada termo fixo sai uma vez sem e uma vez com minLiquidity. CH é o prefixo de controle (casa os 100 CHRT, um total conhecido); PR é o prefixo largo (casa os 5 000 PRCE, quase todo o universo) e é o pior caso da busca. Medida inválida - o total casado é total + excludedByUnknown + pendingNewTokens da resposta; antes da medida, uma sonda lê o da lista sem busca (universo), o de CH e o de PR; SE o universo fica abaixo de 5 100, CH abaixo de 100 (inclusive 0) ou PR abaixo de 5 000 ENTÃO o run é medida inválida, vermelho, sem tráfego; SE uma leitura medida de CH ou de PR casa menos que esse piso ENTÃO o run também é medida inválida. Duração mínima (revisão 1 do desenho NFR, R-04) - os quatro cruzamentos e as quatro leituras de prefixo fixo pedem 16 leituras da lista medidas por pessoa; SE DURATION_S é menor que 270 s ENTÃO o cenário recusa o run antes de qualquer semente, com mensagem clara, em vez de reprovar um cruzamento. O relatório registra o universo do run, os termos tirados com o total que casaram, o menor total casado de CH e de PR, e dá o p95 da lista com busca (com CH e PR dentro), da lista sem busca, das leituras com CH, das leituras com PR e da leitura do painel separados; cada p95 fica em até 1 s, e passar disso ou não ter leitura medida de um deles deixa o run vermelho
    violation: o load-test-charts.test.mjs reprova (a mistura por n de 0 a 15; os quatro cruzamentos - n = 1 prefixo sem, n = 5 prefixo com, n = 3 mint sem e n = 7 mint com minLiquidity; o run vermelho com um cruzamento sem leitura medida; a leitura do painel a cada 60 s; o termo nos casos símbolo válido, unknown, com 1 caractere e sem linha que sirva; a ordem por pessoa CH, CH, PR, PR e depois o termo tirado, com os p95 de CH e de PR à parte; a semente dos CHRT em market_observation só com PRICE; a medida inválida com universo, CH ou PR abaixo do piso, inclusive CH com 0; a recusa de DURATION_S abaixo de 270 s; e os três p95 separados)
    source: NFR5, AC2.5.1
  - id: BR7.2
    statement: As metas são p95 de até 1 s para a lista com busca, a lista sem busca e a leitura do painel, e cada contêiner abaixo de 900 MB; o relatório registra as pausas do GC e o heap usado, sem portão.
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
    logic: SE a parte fecha ENTÃO o texto pronto acrescenta charts às opções do load-test.yml (se faltar) e o fundador o aplica; nenhum workflow muda pelas mãos do AI-DLC. Pela Q4 dos NFR (A) e pelo NFR5.1 da Unit, nenhum job do ci.yml roda hoje os testes de scripts/load/; o "verde na CI" fica relaxado para node --test antes do push, registrado no resumo da Unit, que vale só como prova local até o fundador aplicar o passo proposto do ci.yml
    violation: a publicação não sai
    source: NFR5.1, NFR7, AC2.5.2, AC2.5.4
```

## Casos afetados (BR6.1)

Cada caso abaixo continua existindo, com o mesmo título ou um título que diz o mesmo comportamento, e entra na lista do resumo da Unit. Os casos de ponta a ponta contam para a referência do `verify.sh` (111 ou mais); os de Jest contam para o piso de 80%.

| Arquivo e caso de hoje | O que muda na tela | Conferência equivalente depois da U2 | Regra |
|---|---|---|---|
| `e2e/u4-discovery/smoke.spec.ts` — "U4: filter, unknown counter, assessment panel and Esc back to the row" | o detalhe fica sempre presente; o h2 é o símbolo; Esc limpa a escolha | Enter na linha mostra `assessment-detail`; o Indicador continua conferido sem mudança (`assessment-in-validation`, `assessment-score` ou `assessment-unavailable-reason` com `assessment-decision` NO_TRADE, `assessment-factors`); o símbolo vem direto de `#assessment-title` (o `replace(/^Avaliação de /, '')` vira inofensivo e sai); o gráfico e a CSP continuam iguais; depois do Escape, o `toBeHidden` passa de `panel` para `panel.getByTestId('assessment-detail')`, mais `panel.getByTestId('assessment-empty')` visível e o foco de volta em `rowTestId`, como hoje | BR4.1, BR4.2, BR4.7 |
| `e2e/u1-walking-skeleton/smoke.spec.ts` — "F7: login, scanner list with source, time and unknown, and nonce replay refused" | Holders sai da tabela; "Price" vira "Preço" | escolhe linhas até o detalhe mostrar `assessment-holders` com `data-status="UNKNOWN"` e "desconhecido"; "24h" logo depois de "Preço" | BR3.1, BR4.2 (Q2) |
| `e2e/canvas-fidelity-slice/slice.spec.ts` — "the common base of the canvas, in both themes…" | Holders sai da tabela; a fatia ganha a busca e o link | o mesmo ajuste de Holders no detalhe, mais BR6.2 (só leitura, com o endereço sem `search=` depois da busca) | BR4.2, BR2.4, BR6.2 |
| `e2e/u1-walking-skeleton/keyboard.spec.ts` — "S1 and S3 work with the keyboard only" | o campo "Buscar token" entra antes dos filtros | nenhum ajuste: o laço de até 30 Tabs chega a `scanner-price-*`, que continua antes do detalhe no DOM; confere-se a margem do laço na geração de código | BR2.1, BR4.1 |
| `e2e/zz-pnl-chart/pnl-chart.spec.ts` — "the card opens on 1D with the line, the gap of the unknown hour and its legend" | o gráfico abre em 7D | abre em 7D com `aria-pressed`, ativa "1D" e confere a lacuna e a legenda | BR5.6 (Q5) |
| `e2e/u9-dashboard/smoke.spec.ts` — "U9: the dashboard shows a pause made in another tab without reloading" | nada (Q4, desvio nº 22) | sem mudança | BR5.5 |
| `AssessmentPanel.test.tsx` — "closes with "Fechar" and with Esc" | "Fechar" sai; Esc limpa a escolha | vira "Esc clears the choice and there is no "Fechar"": `assessment-close` não existe; Esc chama o retorno de limpar uma vez; Esc com o foco num `input` não chama | BR4.7 |
| `AssessmentPanel.test.tsx` — "is a labelled non-modal dialog next to the list" | o papel `dialog` vira `complementary` | vira "is a complementary region named by the token symbol, not a dialog": `getByRole('complementary', { name: 'PEPE' })` e `queryByRole('dialog')` nulo | BR4.1 |
| `AssessmentPanel.test.tsx` — os demais 7 casos (carga sem número, como o Indicador é feito, nível subido por `unknown`, indisponível com NO_TRADE, sem dado recente, falha técnica, sessão expirada) | nada além do título | sem mudança de conferência; o caso novo "without a token shows "Escolha um token na lista." and calls nothing" se soma | BR4.1, BR4.2 |
| `ScannerScreen.test.tsx` — "opens the panel without reloading the list and Esc gives the focus back to the same row" | "Fechar" sai; Esc limpa a escolha | o clique em `assessment-close` vira a escolha de outra linha, que troca o detalhe sem nova leitura da lista; depois o Esc: `assessment-detail` some, `assessment-empty` aparece, o foco volta à linha e ela perde `aria-selected`; a espera `queryByTestId('assessment-panel')` nulo passa a `assessment-detail` nulo | BR4.3, BR4.7 |
| `ScannerScreen.test.tsx` — "is operable by keyboard: tab reaches the filters, the row buttons and the value cells" | o primeiro campo é "Buscar token"; o aside sempre existe | o primeiro Tab do formulário espera `scanner-filter-search`; `findByTestId('assessment-panel')` (sempre presente) passa a `findByTestId('assessment-detail')`; o Tab seguinte continua em `scanner-price-*` | BR2.1, BR4.1 |
| `DashboardScreen.test.tsx` — "without data.status in 5 s, the sources come from the scanner list" | a lista é lida na abertura com `limit=4` | uma só chamada `listTokens({ cursor: null, limit: 4 })` na abertura; o aviso "Fonte A sem atualização" só aos 5 s, sem segunda chamada | BR5.8 |
| `dashboard-state.test.ts` — "reads the sources from the scanner list of one row, also when every source failed" | nada (loader sozinho) | sem mudança; um caso novo de reaproveitamento se soma | BR5.8 |
| `origin.test.ts` — "the home page is the dashboard and the guest routes are listed (U9)" e "keeps the guest route %s" | `/bots/new` entra na lista (Q7) | a lista esperada ganha `/bots/new`; `/bots/new` e `/bots/new?chain=solana&mint=<mint de teste>` entram nos aceitos; "turns %j into the home page" ganha `/bots/new/../admin` e `/bots/newx`; nenhum caso sai | BR4.5 |

## Resumo

| Grupo | Regras | Do que trata |
|---|---|---|
| BR1 | BR1.1 a BR1.10 | busca no servidor: parâmetro, validação, prefixo, mint, literais, cursor, `unknown`, tenant, contrato, sem índice |
| BR2 | BR2.1 a BR2.7 | busca na tela: campo, envio, validação, busca só no estado (fora do endereço, Q3 dos NFR), carga, sem resultado, erros |
| BR3 | BR3.1 a BR3.6 | layout do scanner: 7 colunas, "Mais filtros", ordens, campos nativos, "desconhecido", 360 px |
| BR4 | BR4.1 a BR4.7 | detalhe fixo com o Indicador de hoje, campos, escolha de linha, link "Criar bot PAPER com este token", origem com `/bots/new` em `GUEST_ROUTES` (Q7), assistente e Esc que limpa a escolha |
| BR5 | BR5.1 a BR5.8 | painel: aviso, cartões por modo, "Do scanner" com preço e variação da própria linha, "Seus bots" com "Pausar" e contagem (Q4, desvio nº 22), 7D, grade e foco, e a leitura incondicional com `limit=4` que o fallback das fontes reaproveita |
| BR6 | BR6.1 a BR6.7 | provas da parte: ajustes de teste, fatia, captura, guardas, listas fechadas, comparação, acessibilidade |
| BR7 | BR7.1 a BR7.3 | cenário de carga com a busca (`minLiquidity` alternando dentro de cada tipo), a leitura do painel, o controle `CH` (agora na lista pela semente da busca) e o pior caso da busca `PR` lidos por cada pessoa, a medida inválida pela sonda do universo, a duração mínima de 270 s e o texto pronto do `load-test.yml` |

## Assumptions & Open Questions

- A Q4 foi respondida pelo fundador (A): "Pausar" e a contagem ficam no painel como desvio nº 22.
- A Q7 foi respondida pelo fundador (A, 2026-12-14, "Acrescentar /bots/new"): o caminho exato `/bots/new` entra em `GUEST_ROUTES`, e o `origin.test.ts` muda por essa decisão registrada.
- A Q3 dos NFR foi respondida pelo fundador (B, 2026-12-14, "Tirar search da URL"): a busca sai do endereço da página e do histórico (BR2.4), como desvio do FR7.5 e da AC2.1.4; os demais filtros continuam no endereço.
- Correções da revisão 1, conferidas no código: a premissa da Q1 ("nenhum spec lê o papel `dialog` nem o Esc") e a da Q3 ("o painel já lê a lista com `limit=1`") eram falsas; as respostas continuam A, com BR4.7, BR5.3 e BR5.8 desenhando o que faltava. O cartão "Do scanner" não lê a tendência, porque `ScannerRow.change24h` já traz a variação de 24 h.
