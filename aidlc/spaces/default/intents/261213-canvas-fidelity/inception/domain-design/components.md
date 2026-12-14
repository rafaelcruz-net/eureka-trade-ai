# Componentes — Fidelidade ao canvas

Respostas Q1 a Q6 com A e resumo confirmado em 2026-12-13, com os achados da revisão 1 aplicados [Q1] [Q6].

Base: a descrição inicial do intent [desc], o escopo `mvp` [scope], as respostas Q1 a Q6 de `domain-design-questions.md`, todas com a opção A e o resumo confirmado [Q1] [Q2] [Q3] [Q4] [Q5] [Q6], `inception/requirements-analysis/requirements.md` (FR1 a FR23, NFR1 a NFR15), `inception/user-stories/stories.md` (US1.1 a US5.4), `inception/refined-mockups/` (`mockups.md`, `interaction-spec.md`, `design-system-mapping.md`), `inception/practices-discovery/team-practices.md` e a base de conhecimento do código (`aidlc/spaces/default/codekb/eureka-trader-ai/`, `component-inventory.md`, `architecture.md`), conferidos no código de hoje. O modelo de formato é a etapa de desenho do domínio do intent `261210-restyle-v2`.

Estes são os blocos de código que este intent escreve ou muda. Quase todos estão nos dois apps Next.js. No servidor, mudam só os módulos `scanner` e `marketdata` da API, para a busca de token (FR7). O worker, o TxSigner, o banco e as demais rotas não mudam, e não entram tabela, migração nem índice (NFR5.2). Blocos que existem e não mudam (o `ThemeRuntime` do intent `261210-restyle-v2`, o `LoadtestTokens`, os gráficos em SVG do intent `261211-canvas-charts`) não aparecem no catálogo. Quando um bloco listado os usa, isso está escrito no comportamento dele. A topologia, ou seja, quais blocos vão em qual Unit, é decidida na geração de Units. Cada componente diz a parte do backlog (B1 a B5) em que muda.

O tema, o kit, as funções de varredura de termos e as peças novas `PageHeading` e `NavItem` existem como uma cópia em cada app, com o mesmo código e teste de paridade (`team-practices.md`, "Paridade do tema e do kit") [Q5] [Q6]. Cada componente abaixo é a unidade lógica, e as duas cópias são o mesmo componente.

```yaml
components:
  - name: ThemeTokens
    summary: (B1) O arquivo de tema de cada app ganha a tipografia do canvas, as seis cores novas e o arquivo da JetBrains Mono 500.
    behaviour: >
      O @theme do src/app/theme.css dos dois apps ganha --text-base de 15 px com altura de linha 1,5 e
      --tracking-title de -0,02em. A regra de base do h1 passa a peso 700 com esse espaçamento. As seis cores
      novas do design-system-mapping.md entram nas duas paletas com os mesmos nomes. A JetBrains Mono 500
      entra como arquivo WOFF2 em src/app/fonts/ de cada app, carregado por next/font/local, com a licença
      OFL.txt. A lista fechada do font-guard.test.ts e os pesos do layout.test.tsx mudam junto. Todo par de
      texto passa de 4,5:1 e toda borda de controle e anel de foco passam de 3:1, nas duas paletas. A única
      diferença entre os dois apps continua sendo a cor grafite do admin.
    responsibilities:
      - tamanhos e espaçamento da tipografia do canvas nos dois apps
      - as seis cores novas nas duas paletas
      - arquivo da JetBrains Mono 500 e a sua licença
      - base dos testes de contraste, de paridade e de fontes
    depends_on: []
    dependents:
      - component: UiKit
        interaction: os componentes leem as variáveis de tipografia e de cor
    external_dependencies:
      - name: Tailwind CSS v4 (@theme)
        kind: other
        purpose: gerar as classes a partir das variáveis do tema
      - name: next/font/local
        kind: other
        purpose: servir os arquivos WOFF2 pelo próprio site, sob a CSP
    entities:
      - name: Palette
        identifier: name
        attributes: [name, colorRoles, colorScheme, brandColor]
      - name: TypeScale
        identifier: name
        attributes: [name, textBase, lineHeight, trackingTitle, titleWeight]
      - name: FontFace
        identifier: fileName
        attributes: [fileName, family, weight, license]

  - name: UiKit
    summary: (B1) O kit de src/components/ui ganha PageHeading e NavItem, iguais nos dois apps e com paridade.
    behaviour: >
      PageHeading desenha o único h1 da tela, com o id e o data-testid que recebe, peso 700, espaçamento
      -0,02em e um espaço para o selo do modo ao lado. O selo passa para baixo do h1 quando não cabe na
      linha. Quando a moldura pede, o h1 recebe tabIndex=-1 e o foco ao abrir. NavItem desenha um item de
      menu: ícone do lucide-react com aria-hidden, size-5 e strokeWidth 1.8 como atributo do SVG, o texto,
      aria-current no item atual e um espaço opcional para um selo à direita. Os dois não têm texto próprio
      nem regra de app: o texto chega por propriedade, vindo do catálogo. O lib/theme/parity.test.ts compara
      as duas cópias. Nenhum componente usa style= nem gera <style> sem nonce. As demais peças do kit não
      mudam de contrato, e o selo neutral mostra "desconhecido" quando a tela passa esse texto.
    responsibilities:
      - PageHeading, o h1 com o espaço do selo
      - NavItem, o item de menu com ícone
      - paridade das peças novas entre os apps
    depends_on:
      - component: ThemeTokens
        interaction: lê as variáveis de tipografia e de cor
        style: sync
    dependents:
      - component: WebShell
        interaction: desenha o h1 do topo e os itens do menu
      - component: AdminShell
        interaction: desenha o h1 do topo e os itens do menu
      - component: WebEntryScreen
        interaction: monta a entrada com o kit
      - component: WebScannerScreen
        interaction: monta o scanner com o kit
      - component: WebDashboardScreen
        interaction: monta o painel com o kit
      - component: WebPaperScreens
        interaction: monta as telas do PAPER com o kit
      - component: WebRealScreens
        interaction: monta as telas do REAL com o kit
      - component: AdminScreens
        interaction: monta as telas do admin com o kit
    external_dependencies:
      - name: lucide-react, Radix UI, class-variance-authority, clsx, tailwind-merge
        kind: other
        purpose: ícones, primitivas e variantes, já na lista fechada do real-lint.test.ts
    entities:
      - name: ShellTitle
        identifier: titleId
        attributes: [titleId, title, titleTag, testId, focusOnOpen]
      - name: NavItemSpec
        identifier: href
        attributes: [href, icon, label, current, trailingBadge]

  - name: TextCatalog
    summary: (B1 a B5) Os catálogos de texto em português do Brasil dos dois apps, donos de todo texto de interface.
    behaviour: >
      Todo texto de interface, inclusive aria-label, vem do catálogo do app. Os textos novos entram nos
      catálogos que já existem, na seção do dono, e nenhum catálogo novo é criado. No web: a busca, "Mais
      filtros", os estados da busca, o erro do campo e "Criar bot PAPER com este token" vão para
      messages.scanner; o painel "Sobre o MemeTrade" vai para messages.login; aria-label="Paginação" vai para
      messages.scanner e aria-label="Carteiras disponíveis" para messages.login. No admin, os textos novos vão
      para o catálogo do admin. O texto da tela para o dado ausente passa a ser "desconhecido", e o código
      mantém o tipo unknown. Os textos lidos por specs e testes Jest mudam junto com os testes, porque seguem
      um canvas aprovado. Dados de exemplo e marcadores entre colchetes do canvas nunca viram texto real.
      Nenhum texto promete lucro.
    responsibilities:
      - textos de interface dos dois apps, inclusive aria-label
      - o texto "desconhecido" para o dado ausente
      - textos novos da busca, do botão do detalhe, do painel da entrada e das molduras
    depends_on: []
    dependents:
      - component: ProhibitedTermsScan
        interaction: a varredura lê todos os catálogos
      - component: WebShell
        interaction: textos do menu, do topo e do rodapé
      - component: AdminShell
        interaction: textos do menu, do topo, da nota e do rodapé
      - component: WebEntryScreen
        interaction: textos da entrada e do painel de apresentação
      - component: WebScannerScreen
        interaction: textos do scanner e da busca
      - component: WebDashboardScreen
        interaction: textos do painel
      - component: WebPaperScreens
        interaction: textos das telas do PAPER
      - component: WebRealScreens
        interaction: textos das telas do REAL (features/real/messages.ts)
      - component: AdminScreens
        interaction: textos das telas do admin
    external_dependencies: []
    entities:
      - name: CatalogSection
        identifier: path
        attributes: [app, path, texts]

  - name: ProhibitedTermsScan
    summary: (B1) A varredura de termos proibidos nos dois apps, com lista fechada de catálogos e guarda contra catálogo esquecido.
    behaviour: >
      Em cada app, o prohibited-terms.test.ts lê uma lista fechada de catálogos (CatalogRegistry). No web, a
      lista passa a ter o catálogo principal e todos os catálogos de feature, inclusive os sete que hoje
      ficam fora. Um teste de guarda procura todo arquivo *messages.ts em src/ e falha se algum estiver fora
      da lista. O admin ganha o mesmo teste, com a lista dos três catálogos dele. O admin lê a lista de termos
      do web por caminho (apps/web/src/content/prohibited-terms.json), como o teste do web já lê os termos
      da API, e as funções de varredura (prohibited-terms.ts) são copiadas iguais, com teste de paridade.
      Nos dois apps, o teste continua falhando com um termo plantado. real-lint.test.ts, lint-rules.test.ts
      e guest-bundle-test.mjs não mudam.
    responsibilities:
      - varrer todos os catálogos de cada app contra a mesma lista de termos
      - falhar quando um catálogo fica fora da lista fechada
      - paridade das funções de varredura entre os apps
    depends_on:
      - component: TextCatalog
        interaction: lê todos os catálogos de texto do app
        style: sync
    dependents: []
    external_dependencies:
      - name: apps/web/src/content/prohibited-terms.json
        kind: other
        purpose: lista única de termos, versionada e com revisor, lida pelos dois apps
    entities:
      - name: ProhibitedTermList
        identifier: version
        attributes: [version, reviewedBy, terms]
      - name: CatalogRegistry
        identifier: app
        attributes: [app, catalogPaths]
        references:
          - entity: CatalogSection
            owned_by: TextCatalog
            relationship: cada registro lista os catálogos de um app, e todo catálogo do app está nele

  - name: WebShell
    summary: (B1) A moldura com sessão do apps/web desenha o único h1 no topo, com o menu de ícones, a marca "MemeTrade" e o topo em duas linhas abaixo de 1280 px.
    behaviour: >
      O AppShell recebe title, titleTag (o selo) e titleId, e pode pedir o foco no h1 ao abrir (usado pelo
      BotsShell). O TopBar desenha o único h1 da tela com PageHeading, com o id e o data-testid de hoje, e o
      main continua aria-labelledby nele. Nenhuma tela dentro da moldura escreve h1. Um título dinâmico é só
      um valor novo da propriedade. O selo segue a regra de hoje: sem carteira do bot ativa, "MODO PAPER
      (simulado)"; com carteira ativa, "PAPER" ao lado de "REAL". A partir de 1280 px, o topo tem uma linha e
      fica sticky. Abaixo de 1280 px, a linha 1 tem o botão de menu, o h1 e o selo, e a linha 2 tem "Tema
      escuro", "Enviar feedback", a carteira abreviada na JetBrains Mono e "Sair". Cada controle existe uma
      vez só no DOM, na ordem do Tab da interaction-spec.md, e o topo deixa de ser sticky. O PrimaryNav
      desenha os itens com NavItem e os ícones House, Search, Bot, ChartLine, Wallet e User. "Carteira do
      bot" e o selo "REAL" só aparecem com o REAL ligado no servidor. A marca é "MemeTrade". O rodapé legal
      fica no fim do conteúdo, dentro de <footer>. O ThemeRuntime de hoje continua no <head>. "Pular para o
      conteúdo" é a primeira parada do Tab. Nada rola para o lado em 360 px. Um teste de guarda varre os
      arquivos .tsx de src/features e src/components e falha se algum escrever <h1 fora do PageHeading e de
      uma lista fechada das páginas sem moldura com sessão (entrada, convite, novo aceite, termos e
      privacidade).
    responsibilities:
      - h1 da tela no topo, com o selo do modo, por propriedade
      - menu com ícones e o REAL condicional
      - topo em duas linhas abaixo de 1280 px, sem controle duplicado
      - rodapé legal das telas logadas
    depends_on:
      - component: UiKit
        interaction: PageHeading para o h1 e NavItem para o menu
        style: sync
      - component: TextCatalog
        interaction: textos do menu, do topo e do rodapé
        style: sync
    dependents:
      - component: WebScannerScreen
        interaction: o scanner roda dentro da moldura e entrega o título
      - component: WebDashboardScreen
        interaction: o painel roda dentro da moldura e entrega o título
      - component: WebPaperScreens
        interaction: as telas do PAPER rodam dentro da moldura e entregam o título
      - component: WebRealScreens
        interaction: as telas do REAL rodam dentro da moldura e entregam o título
    external_dependencies:
      - name: middleware.ts (CSP com nonce)
        kind: other
        purpose: entregar o nonce da requisição em x-nonce
    entities:
      - name: WebNavSection
        identifier: section
        attributes: [section, href, icon, labelKey, realOnly]
        references:
          - entity: NavItemSpec
            owned_by: UiKit
            relationship: cada item do menu do web é desenhado por um NavItem

  - name: AdminShell
    summary: (B5) A moldura do apps/admin desenha o único h1 no topo, com a nota ligada ao h1, o menu com NavItem e o topo em duas linhas abaixo de 1280 px.
    behaviour: >
      O AdminShell e o AdminLayout recebem title e titleTag. Cada tela passa a montar a própria moldura
      (AdminShell title=...), e a rota só entrega a tela. O topo desenha o único h1 com PageHeading. Nas
      telas do REAL, o selo é "REAL" sem símbolo. A nota fixa "Sem acesso a ledger, operações ou carteira
      completa dos convidados..." fica junto do h1, ligada por aria-describedby. A entrada, os termos, a
      privacidade e "Acesso restrito" continuam fora da moldura com sessão e mantêm o h1 no conteúdo, abaixo
      do cabeçalho de marca. O topo segue a mesma regra de duas linhas do web abaixo de 1280 px e continua
      sticky só a partir de 1280 px. O AdminNav desenha os itens com NavItem, com os ícones de hoje e traço
      1,8. O aviso do kill switch e o rodapé legal no fim do conteúdo continuam. O admin tem o mesmo teste
      de guarda do web: falha se algum arquivo .tsx de src/features ou src/components escrever <h1 fora do
      PageHeading e de uma lista fechada das páginas sem moldura (entrada, "Acesso restrito",
      termos e privacidade).
    responsibilities:
      - h1 da tela no topo por propriedade, com a nota ligada a ele
      - menu do admin com NavItem
      - topo em duas linhas abaixo de 1280 px
      - escolha entre entrada, acesso restrito e moldura com sessão
    depends_on:
      - component: UiKit
        interaction: PageHeading para o h1 e NavItem para o menu
        style: sync
      - component: TextCatalog
        interaction: textos do menu, do topo, da nota e do rodapé
        style: sync
    dependents:
      - component: AdminScreens
        interaction: cada tela monta a moldura e entrega o título
    external_dependencies:
      - name: middleware.ts do admin (CSP)
        kind: other
        purpose: entregar o nonce da requisição em x-nonce
    entities:
      - name: AdminNavSection
        identifier: href
        attributes: [href, icon, labelKey]
        references:
          - entity: NavItemSpec
            owned_by: UiKit
            relationship: cada item do menu do admin é desenhado por um NavItem

  - name: WebEntryScreen
    summary: (B1) A entrada do apps/web (/entrar) com o painel "Sobre o MemeTrade" e os dois links públicos.
    behaviour: >
      Segue a prancheta Entrar. O painel de apresentação vem com as frases, as pílulas e a marca
      "MemeTrade", e o cartão "Entrar" mantém "Conectar Phantom" sempre à vista. Os links "Termos de uso" e
      "Política de privacidade" abrem as páginas públicas, sem sessão. A frase "Ao entrar, você aceita..." sai,
      e o aceite explícito continua no convite e no novo aceite. Lado a lado quando cabem (flex-wrap, base de
      30rem, min-w-0); empilhados abaixo disso, com o painel em cima, na ordem do HTML. Abaixo de 768 px o
      painel fica compacto. Fica fora da moldura com sessão e mantém o próprio h1. Nada usa style=.
    responsibilities:
      - painel de apresentação e cartão "Entrar"
      - links públicos de termos e privacidade
    depends_on:
      - component: UiKit
        interaction: monta a entrada com o kit
        style: sync
      - component: TextCatalog
        interaction: textos de messages.login
        style: sync
    dependents: []
    external_dependencies: []
    entities: []

  - name: ScannerListing
    summary: (B2) O módulo scanner da API aceita o parâmetro search, valida o termo e o leva ao cursor, à parte dos filtros.
    behaviour: >
      search entra na lista fechada ScannerQueryParser.ACCEPTED e como @RequestParam em
      ScannerController.list, e daí no openapi-guest.yaml. Quando o parâmetro existe, o termo é aparado e
      tem de ter de 1 a 44 caracteres, só letras e dígitos ASCII e $ . _ -. Vazio depois de aparar, longo
      demais ou fora do formato responde 400 no ProblemDetail de hoje. Sem o parâmetro, a lista é a de hoje.
      O parser monta um TokenSearch (prefixo do símbolo e, para 32 a 44 caracteres Base58, também o mint), e
      o ScannerQuery ganha Optional<TokenSearch> search, à parte do Filters. O ScannerQuery mantém um
      construtor secundário com a assinatura de hoje, que passa Optional.empty(), para os testes que já o
      constroem. O ScannerService passa a busca ao MarketListing pelo construtor canônico do ListingRequest.
      O filtersDigest() acrescenta |search=<prefixo>|mint=<mint> só quando há busca, então o cursor de um
      pedido sem busca não muda. O prefixo entra já aparado e em minúsculas, e o mint entra como veio: duas
      buscas que diferem só na caixa do símbolo compartilham o cursor, e o mint, que diferencia caixa, nunca
      é normalizado. O teste do cursor cobre os dois casos. O Filters, o anyActive() e a métrica de
      excluídos por unknown não mudam. O tenant vem do contexto
      de autenticação, e a rota continua no tenancy/route-registry.yml. O ScannerRateLimitFilter de 60
      leituras por minuto não muda.
    responsibilities:
      - aceitar e validar o parâmetro search
      - montar o TokenSearch e levá-lo ao pedido da lista
      - pôr o termo no resumo do cursor
      - publicar o parâmetro no contrato
    depends_on:
      - component: MarketListing
        interaction: pede a página da lista com o TokenSearch no ListingRequest
        style: sync
    dependents:
      - component: WebScannerScreen
        interaction: lê a lista com ou sem busca pela rota GET /api/v1/scanner/tokens
    external_dependencies:
      - name: openapi-guest.yaml
        kind: other
        purpose: contrato da rota, conferido pelo GuestOpenApiContractTest e pelo check:api
    entities:
      - name: ScannerQuery
        identifier: filtersDigest
        attributes: [filters, search, sort, order, cursor, limit]
        references:
          - entity: TokenSearch
            owned_by: MarketListing
            relationship: cada pedido da lista tem no máximo uma busca

  - name: MarketListing
    summary: (B2) A interface MarketListingQuery e a consulta JdbcMarketListingQuery do módulo marketdata aplicam a busca na lista.
    behaviour: >
      TokenSearch é um valor da interface pública MarketListingQuery e entra como Optional<TokenSearch>
      search no ListingRequest. O ListingRequest mantém um construtor secundário com a assinatura de hoje
      (seis argumentos), que passa Optional.empty(). Assim o ledger/loadtest/LoadtestTokens e os testes de
      integração ScannerIT, ScannerListQueryIT e MarketSelectionQueryIT continuam compilando sem mudança, e
      nenhum código fora do scanner e do marketdata muda por causa do campo novo. A consulta aplica a busca na CTE de candidatos (cand), antes da ordem, do
      cursor e do limite, com starts_with(lower(t.symbol), lower(:prefix)). Só quando o TokenSearch traz o
      mint, a condição ganha or t.mint = :mint (igual, diferenciando caixa). Símbolo unknown: não existe
      sentinela nem literal gravado para o símbolo ausente. A coluna token.symbol é NOT NULL
      (0003-marketdata.sql), o ObservationValidator.validToken recusa token com símbolo vazio ou só com
      espaços (validText com required), e o CoinGeckoAdapter.tokenInfo descarta o token sem símbolo antes da
      gravação. Por isso nenhuma linha da tabela token tem símbolo ausente, e a parte do FR7.6 sobre o
      símbolo vale por construção, sem condição a mais na consulta. Um teste de integração confere que um
      token sem símbolo nunca chega à lista. A Functional Design confirma essa leitura e decide se um token
      cujo símbolo real é o texto unknown tem algum tratamento. Sem LIKE, nenhum caractere do termo vira curinga. O termo vai
      sempre como parâmetro ligado do JdbcClient. A busca se soma aos filtros. Casar com a busca não faz de
      um token com campo unknown um achado. Sem índice, tabela nem migração; se a meta do NFR5 não passar, a
      decisão volta ao fundador com os números.
    responsibilities:
      - o valor TokenSearch na interface pública
      - a condição da busca na consulta da lista
      - a garantia, pela ingestão, de que nenhum símbolo ausente chega à busca
    depends_on: []
    dependents:
      - component: ScannerListing
        interaction: pede a página da lista com a busca
    external_dependencies:
      - name: PostgreSQL 17 (tabela token)
        kind: database
        purpose: ler os candidatos da lista; starts_with e lower sobre symbol, igualdade sobre mint
    entities:
      - name: TokenSearch
        identifier: symbolPrefix
        attributes: [symbolPrefix, mint]
      - name: Token
        identifier: chainAndMint
        attributes: [chain, mint, symbol, name, firstSeenAt]

  - name: WebScannerScreen
    summary: (B1, B2) O scanner do apps/web no layout do canvas, com a busca, "Mais filtros", o detalhe fixo e o botão "Criar bot PAPER com este token".
    behaviour: >
      Na B1, o texto do dado ausente passa a ser "desconhecido". Na B2: tabela de 7 colunas na região
      "Tabela de tokens", sob o h2 "Tokens". À vista ficam "Buscar token" (ajuda "Símbolo ou endereço"),
      "Liquidez mínima (US$)", "Ordenar por" com os cinco valores do sort de hoje, "Mais filtros" (botão
      nativo com aria-expanded, que abre sozinho quando um campo dele já tem valor) e "Aplicar". A busca roda
      só em "Aplicar" ou Enter, com uma leitura por envio. Campo vazio ou só com espaços não envia search.
      Termo inválido mostra o erro junto do campo e não envia. A busca fica no endereço como os filtros
      (FILTER_NAMES e toSearchParams em filters.ts), e os tipos da busca vêm do openapi-guest.yaml gerado de
      novo. "Carregando a lista..." usa aria-live="polite". Sem resultado, aparecem "Nenhum token encontrado
      para "<termo>"." e "Limpar busca", que esvazia o campo, volta à lista sem busca e devolve o foco ao
      campo. O detalhe fica ao lado da tabela, sticky, a partir de 1280 px, e abaixo da tabela em larguras
      menores. Mostra Liquidez, Volume 24h, Holders, Idade, Risco e o gráfico de 1h, 4h e 1D, sem 5 min.
      Termina no link "Criar bot PAPER com este token" para /bots/new?chain=&mint=, para qualquer token,
      inclusive com campos "desconhecido", sem classificar o token e sem mudar o servidor. O scanner entrega
      o título à moldura e não escreve h1.
    responsibilities:
      - campo de busca, validação no app e estados da busca
      - linha de filtros com "Mais filtros"
      - detalhe fixo com o botão para o assistente
      - o texto "desconhecido" na tela
    depends_on:
      - component: WebShell
        interaction: roda dentro da moldura e entrega o título
        style: sync
      - component: UiKit
        interaction: monta a tela com o kit
        style: sync
      - component: TextCatalog
        interaction: textos de messages.scanner
        style: sync
      - component: ScannerListing
        interaction: lê a lista pela rota GET /api/v1/scanner/tokens com o parâmetro search
        style: sync
    dependents: []
    external_dependencies: []
    entities:
      - name: ScannerUrlState
        identifier: queryString
        attributes: [search, minLiquidity, sort, order, maxAgeMinutes, minVolume24h, minHolders, maxRiskScore, source, selectedToken]

  - name: WebDashboardScreen
    summary: (B2) O painel do apps/web no layout de Main e PainelEscuro.
    behaviour: >
      Com a fonte simulada, aparece o aviso "Fonte simulada ativa. Os dados de mercado não são reais.". Os
      cartões "Simulado · PAPER" e "Real · carteira do bot" mostram o resultado desde o início, cada um só
      com o próprio modo e nunca somados. O painel tem "Do scanner", "Seus bots" com "Novo bot" e o gráfico
      do P&L PAPER, que abre em 7D. O painel entrega o título à moldura e não escreve h1.
    responsibilities:
      - layout do painel do canvas, com os modos separados
    depends_on:
      - component: WebShell
        interaction: roda dentro da moldura e entrega o título
        style: sync
      - component: UiKit
        interaction: monta a tela com o kit
        style: sync
      - component: TextCatalog
        interaction: textos do painel
        style: sync
    dependents: []
    external_dependencies:
      - name: API guest (rotas de hoje)
        kind: other
        purpose: os mesmos dados de hoje, sem rota nova
    entities: []

  - name: WebPaperScreens
    summary: (B3) O resto do PAPER no apps/web, no layout do canvas.
    behaviour: >
      As telas são: lista de bots ("Bots PAPER", coluna "Seleção"), assistente (etapas 1 a 5 de WebBotNovo,
      "Como o bot escolhe os tokens" na etapa 1, só no estado em memória até "Criar rascunho"), detalhe do
      bot (sem a coluna "Decisão"), P&L (PAPER e REAL em blocos próprios, nunca somados), conta, convite,
      novo aceite (as caixas de aceite de hoje) e termos e privacidade (WebTermos). O assistente aberto pelo
      botão do scanner abre um rascunho novo, não cria bot sem "Criar rascunho" e não repete mint na
      seleção. Cada tela com sessão entrega o título à moldura. No detalhe do bot, o título é "Bots PAPER"
      enquanto carrega e quando não encontra o bot (o "não encontrado" continua h2), e o nome do bot depois.
      Convite, novo aceite, termos e privacidade sem sessão mantêm o próprio h1. Os data-testid, os papéis
      e a estrutura que os specs leem não mudam.
    responsibilities:
      - telas W4 a W14 no layout do canvas
      - etapa 1 do assistente com a escolha dos tokens
    depends_on:
      - component: WebShell
        interaction: roda dentro da moldura e entrega o título
        style: sync
      - component: UiKit
        interaction: monta as telas com o kit
        style: sync
      - component: TextCatalog
        interaction: textos das telas do PAPER
        style: sync
    dependents: []
    external_dependencies:
      - name: API guest (rotas de hoje)
        kind: other
        purpose: os mesmos dados de hoje, sem rota nem contrato novo
    entities: []

  - name: WebRealScreens
    summary: (B4) As cinco telas do REAL do apps/web no layout do canvas.
    behaviour: >
      As telas são visão geral, ativação, depósito e saque, modo e ordens (WebReal, WebRealAtivacao,
      WebRealSaque, WebRealModo, WebRealOrdens), com os textos de features/real/messages.ts. O RealArea e o
      ActivationScreen entregam o título e o selo REAL à moldura e não escrevem h1. Os valores continuam
      formatados só pelo money.ts, em SOL, e nunca somados com o PAPER. O REAL continua desligado por
      padrão. O saque continua disponível com o kill switch acionado ou o REAL desligado. As regras do
      ESLint das pastas do REAL continuam.
    responsibilities:
      - telas W15 a W20 do REAL no layout do canvas
    depends_on:
      - component: WebShell
        interaction: roda dentro da moldura e entrega o título com o selo REAL
        style: sync
      - component: UiKit
        interaction: monta as telas com o kit
        style: sync
      - component: TextCatalog
        interaction: textos de features/real/messages.ts
        style: sync
    dependents: []
    external_dependencies:
      - name: API guest (rotas do REAL)
        kind: other
        purpose: os mesmos dados de hoje, sem rota nem contrato novo
    entities: []

  - name: AdminScreens
    summary: (B5) A entrada e as telas do apps/admin nas pranchetas Admin*, com as abas do REAL e os termos públicos.
    behaviour: >
      As telas são a entrada (AdminEntrar, "Conectar Phantom" e "Conectar Solflare" à vista) e as telas A01 a
      A15 pelas suas pranchetas. A liberação mostra "Vigente". O elemento data-state do SystemStatusPage fica
      fora do Radix. "Compensar" das divergências é por lançamento compensatório, e a mudança do filtro
      padrão continua auditada e só do papel ADMIN. Termos e privacidade são públicos, fora da moldura, com
      o cabeçalho "MemeTrade Admin" e as abas. Cada tela com sessão monta a moldura com o próprio título,
      inclusive os títulos dinâmicos (detalhe do pedido e telas do REAL). As telas sem sessão mantêm o
      próprio h1. Nada rola para o lado em 360 px.
    responsibilities:
      - entrada e telas A01 a A17 no layout do canvas
      - montar a moldura com o título em cada tela
    depends_on:
      - component: AdminShell
        interaction: cada tela monta a moldura e entrega o título
        style: sync
      - component: UiKit
        interaction: monta as telas com o kit
        style: sync
      - component: TextCatalog
        interaction: textos do admin
        style: sync
    dependents: []
    external_dependencies:
      - name: API admin (openapi-admin.yaml)
        kind: other
        purpose: os mesmos dados de hoje, sem rota nem contrato novo
    entities: []

  - name: SliceSpec
    summary: (B1) O spec de ponta a ponta da fatia, só de leitura e sem o prefixo zz-.
    behaviour: >
      Abre a entrada e confere o painel e que os dois links abrem as páginas públicas. Entra, confere o h1 no
      topo com o selo do modo e a marca "MemeTrade" e confere "desconhecido" no scanner, nos dois temas.
      Falha em qualquer violação de CSP. O fundador acrescenta a linha ao verify.sh. A prova do ponto de
      controle é o run verde do ci do commit.
    responsibilities:
      - provar a fatia B1 de ponta a ponta
    depends_on: []
    dependents: []
    external_dependencies:
      - name: os dois apps, a API e o banco rodando no Docker Compose (Playwright)
        kind: other
        purpose: atravessar a fatia como o navegador
    entities: []

  - name: CapturesSuite
    summary: (B1) A suíte apps/web/e2e-captures fotografa os dois apps nos dois temas, com o detalhe do token e a entrada do admin.
    behaviour: >
      Num só run, fotografa todas as telas dos dois apps nos dois temas, em 1280 e 360 px, no Chromium, no
      Firefox e no WebKit. O admin, que hoje sai só no claro, passa a sair nos dois temas. A captura nova do
      detalhe do token espera o detalhe pronto pelo data-testid dele, e há também a captura nova da entrada
      do admin. Em 360 px, confere que a página não rola para o lado. Fica fora do verify.sh. O tempo do
      primeiro run vai para o resumo da Unit.
    responsibilities:
      - prova visual de cada parte para a comparação lado a lado
    depends_on: []
    dependents: []
    external_dependencies:
      - name: os dois apps rodando (Playwright, workflow captures)
        kind: other
        purpose: fotografar as telas
    entities: []

  - name: ScannerLoadScenario
    summary: (B2) O cenário de carga do scanner em scripts/load/, ao lado do charts, ampliado com a busca.
    behaviour: >
      Mede 20 pessoas ao mesmo tempo, com uma mistura de começo de símbolo e mint exato, com e sem os demais
      filtros. A meta é p95 de até 1 s e contêiner abaixo de 900 MB. O relatório registra as pausas do GC e
      o heap usado, sem portão. Tem o próprio teste node:test. A B2 entrega o texto pronto que o fundador põe
      no load-test.yml.
    responsibilities:
      - medir o desempenho da lista com busca
    depends_on: []
    dependents: []
    external_dependencies:
      - name: API rodando (workflow load-test)
        kind: other
        purpose: chamar a rota da lista com e sem busca
    entities: []
```

## Diagrama de componentes

```mermaid
graph LR
  UiKit -->|tipografia e cores| ThemeTokens
  ProhibitedTermsScan -->|lê catálogos| TextCatalog
  WebShell -->|PageHeading e NavItem| UiKit
  WebShell -->|textos| TextCatalog
  AdminShell -->|PageHeading e NavItem| UiKit
  AdminShell -->|textos| TextCatalog
  WebEntryScreen -->|kit| UiKit
  WebEntryScreen -->|textos| TextCatalog
  ScannerListing -->|TokenSearch| MarketListing
  WebScannerScreen -->|título| WebShell
  WebScannerScreen -->|kit| UiKit
  WebScannerScreen -->|textos| TextCatalog
  WebScannerScreen -->|GET scanner tokens com search| ScannerListing
  WebDashboardScreen -->|título| WebShell
  WebDashboardScreen -->|kit| UiKit
  WebDashboardScreen -->|textos| TextCatalog
  WebPaperScreens -->|título| WebShell
  WebPaperScreens -->|kit| UiKit
  WebPaperScreens -->|textos| TextCatalog
  WebRealScreens -->|título| WebShell
  WebRealScreens -->|kit| UiKit
  WebRealScreens -->|textos| TextCatalog
  AdminScreens -->|título| AdminShell
  AdminScreens -->|kit| UiKit
  AdminScreens -->|textos| TextCatalog
  SliceSpec
  CapturesSuite
  ScannerLoadScenario
```

Em texto: o tema (ThemeTokens), os catálogos (TextCatalog) e a consulta da lista (MarketListing) não dependem de nenhum outro bloco. O UiKit lê o tema, e a varredura de termos lê os catálogos. As duas molduras usam o UiKit e os catálogos. As telas usam a moldura do próprio app, o UiKit e os catálogos. A entrada do web fica fora da moldura com sessão. O scanner do web chama o ScannerListing pela rota da lista, e o ScannerListing chama o MarketListing. O spec da fatia, as capturas e o cenário de carga são código de prova: usam o sistema rodando, sem chamar um bloco diretamente. O grafo não tem ciclo.

## Resumo dos componentes

| Componente | Parte | Propósito | Depende de | Dependentes | Entidades |
|---|---|---|---|---|---|
| ThemeTokens | B1 | tipografia, cores novas e JetBrains Mono 500 | — | UiKit | Palette, TypeScale, FontFace |
| UiKit | B1 | `PageHeading` e `NavItem` com paridade | ThemeTokens | WebShell, AdminShell, WebEntryScreen, WebScannerScreen, WebDashboardScreen, WebPaperScreens, WebRealScreens, AdminScreens | ShellTitle, NavItemSpec |
| TextCatalog | B1 a B5 | todo texto de interface, "desconhecido" | — | ProhibitedTermsScan, WebShell, AdminShell, WebEntryScreen, WebScannerScreen, WebDashboardScreen, WebPaperScreens, WebRealScreens, AdminScreens | CatalogSection |
| ProhibitedTermsScan | B1 | varredura com lista fechada e guarda | TextCatalog | — | ProhibitedTermList, CatalogRegistry |
| WebShell | B1 | h1 no topo, menu com ícones, topo em duas linhas | UiKit, TextCatalog | WebScannerScreen, WebDashboardScreen, WebPaperScreens, WebRealScreens | WebNavSection |
| AdminShell | B5 | h1 no topo, nota, menu, topo em duas linhas | UiKit, TextCatalog | AdminScreens | AdminNavSection |
| WebEntryScreen | B1 | entrada com o painel de apresentação | UiKit, TextCatalog | — | — |
| ScannerListing | B2 | parâmetro `search`, validação e cursor | MarketListing | WebScannerScreen | ScannerQuery |
| MarketListing | B2 | `TokenSearch` e a condição na consulta | — | ScannerListing | TokenSearch, Token |
| WebScannerScreen | B1, B2 | busca, filtros, detalhe e botão | WebShell, UiKit, TextCatalog, ScannerListing | — | ScannerUrlState |
| WebDashboardScreen | B2 | painel do canvas | WebShell, UiKit, TextCatalog | — | — |
| WebPaperScreens | B3 | telas W4 a W14 | WebShell, UiKit, TextCatalog | — | — |
| WebRealScreens | B4 | telas W15 a W20 | WebShell, UiKit, TextCatalog | — | — |
| AdminScreens | B5 | entrada e telas A01 a A17 | AdminShell, UiKit, TextCatalog | — | — |
| SliceSpec | B1 | spec da fatia | — | — | — |
| CapturesSuite | B1 | capturas dos dois apps nos dois temas | — | — | — |
| ScannerLoadScenario | B2 | carga da lista com busca | — | — | — |

## Donos das entidades

| Entidade | Componente dono | Identificador | Atributos | Referências |
|---|---|---|---|---|
| Palette | ThemeTokens | name | name, colorRoles, colorScheme, brandColor | — |
| TypeScale | ThemeTokens | name | name, textBase, lineHeight, trackingTitle, titleWeight | — |
| FontFace | ThemeTokens | fileName | fileName, family, weight, license | — |
| ShellTitle | UiKit | titleId | titleId, title, titleTag, testId, focusOnOpen | — |
| NavItemSpec | UiKit | href | href, icon, label, current, trailingBadge | — |
| CatalogSection | TextCatalog | path | app, path, texts | — |
| ProhibitedTermList | ProhibitedTermsScan | version | version, reviewedBy, terms | — |
| CatalogRegistry | ProhibitedTermsScan | app | app, catalogPaths | CatalogSection (TextCatalog): todo catálogo do app está no registro |
| WebNavSection | WebShell | section | section, href, icon, labelKey, realOnly | NavItemSpec (UiKit): cada item é desenhado por um NavItem |
| AdminNavSection | AdminShell | href | href, icon, labelKey | NavItemSpec (UiKit): cada item é desenhado por um NavItem |
| ScannerQuery | ScannerListing | filtersDigest | filters, search, sort, order, cursor, limit | TokenSearch (MarketListing): no máximo uma busca por pedido |
| TokenSearch | MarketListing | symbolPrefix | symbolPrefix, mint | — |
| Token | MarketListing | chainAndMint | chain, mint, symbol, name, firstSeenAt | — |
| ScannerUrlState | WebScannerScreen | queryString | search, minLiquidity, sort, order, maxAgeMinutes, minVolume24h, minHolders, maxRiskScore, source, selectedToken | — |

## Dependências externas

| Componente | Dependência | Tipo | Propósito |
|---|---|---|---|
| ThemeTokens | Tailwind CSS v4 (`@theme`) | other | gerar as classes a partir das variáveis |
| ThemeTokens | `next/font/local` | other | servir os WOFF2 pelo próprio site |
| UiKit | `lucide-react`, Radix UI, `cva`, `clsx`, `tailwind-merge` | other | ícones, primitivas e variantes, já na lista fechada |
| ProhibitedTermsScan | `apps/web/src/content/prohibited-terms.json` | other | lista única de termos, lida pelos dois apps |
| WebShell | `middleware.ts` (CSP com nonce) | other | entregar o nonce em `x-nonce` |
| AdminShell | `middleware.ts` do admin | other | entregar o nonce em `x-nonce` |
| ScannerListing | `openapi-guest.yaml` | other | contrato da rota, conferido na CI |
| MarketListing | PostgreSQL 17 (tabela `token`) | database | ler os candidatos da lista |
| WebDashboardScreen, WebPaperScreens, WebRealScreens | API guest | other | os mesmos dados de hoje |
| AdminScreens | API admin | other | os mesmos dados de hoje |
| SliceSpec | os dois apps, a API e o banco (Playwright) | other | atravessar a fatia |
| CapturesSuite | os dois apps (Playwright, workflow `captures`) | other | fotografar as telas |
| ScannerLoadScenario | API (workflow `load-test`) | other | medir a lista com busca |

## Justificativa

| Componente | Por que é um bloco separado |
|---|---|
| ThemeTokens | dono único da tipografia, das cores e das fontes; base dos testes de contraste, de paridade e de fontes |
| UiKit | `PageHeading` e `NavItem` são o que as pranchetas desenham igual nos dois apps; ficam iguais por construção, com paridade [Q6] |
| TextCatalog | dono único de todo texto de interface, que muda a cada parte; os textos novos entram na seção do dono [Q5] |
| ProhibitedTermsScan | regra de conformidade (nenhum texto promete lucro) com ciclo próprio; a lista fechada e a guarda impedem catálogo esquecido [Q5] |
| WebShell e AdminShell | cada app tem moldura, regras e partes próprias (REAL condicional e canal ao vivo no web; nota e kill switch no admin); só a moldura desenha o h1 [Q3] [Q4] |
| WebEntryScreen | fica fora da moldura com sessão e é a porta da fatia B1 |
| ScannerListing | o módulo `scanner` é dono do contrato da rota, da validação e do cursor; a busca não vira filtro [Q1] |
| MarketListing | o módulo `marketdata` é dono da consulta e da tabela `token`; a condição da busca fica onde está a consulta [Q2] |
| WebScannerScreen | concentra a única função nova de produto (busca e botão) e muda em duas partes, B1 e B2 |
| WebDashboardScreen, WebPaperScreens, WebRealScreens, AdminScreens | uma por parte do backlog (B2, B3, B4, B5), com fronteiras de regras diferentes (o ESLint das pastas do REAL, outro app no admin) |
| SliceSpec, CapturesSuite, ScannerLoadScenario | código de prova com ciclo próprio (`verify.sh`, `captures`, `load-test`), cada um com um dono de workflow diferente |

**Alternativas rejeitadas:** o termo como sétimo campo do `Filters` (Q1, opção B); `ILIKE` ou `lower() LIKE` com escape (Q2, opções B e C); o h1 por contexto ou por portal (Q3, opções B e C); os controles do topo no `Sheet` ou num menu suspenso (Q4, opções B e C); catálogos novos com descoberta por nome e cópia da lista de termos (Q5, opção B); nenhuma peça compartilhada (Q6, opção B). Os detalhes estão em `decisions.md` (ADR-001 a ADR-007).

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q6]: `domain-design-questions.md`, nesta pasta, todas com a opção A e o resumo confirmado ("Looks correct") [Q1] [Q2] [Q3] [Q4] [Q5] [Q6].
- Os FR, NFR e US citados vêm de `inception/requirements-analysis/requirements.md` e `inception/user-stories/stories.md`, e as decisões das etapas anteriores de `inception/refined-mockups/` e `inception/practices-discovery/team-practices.md`, todas aprovadas.

## Assumptions & Open Questions

None.
