# Resumo dos contratos — Fidelidade ao canvas

Respostas Q1 a Q3 com A e resumo confirmado em 2026-12-14 [Q1] [Q2] [Q3].

Base: `contract-design-questions.md` desta pasta, `inception/units-generation/unit-of-work.md` e `unit-of-work-dependency.md` (U1 a U5; U2 a U5 dependem só da U1), `inception/domain-design/components.md` e `decisions.md` (ADR-001 a ADR-007) e `inception/requirements-analysis/requirements.md` (FR4, FR7 a FR9, FR20; NFR5, NFR14), conferidos em `apps/api/openapi/openapi-guest.yaml`, `ScannerQueryParser.java`, `AppShell.tsx` e `AdminShell.tsx` [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q3]: as perguntas de `contract-design-questions.md`, nesta pasta.

## Contratos

| # | Provider Unit | Consumer | Mechanism | Owner |
|---|---|---|---|---|
| C1 | U2 `u2-scanner-painel` (API, módulo `scanner`) | External: public web (`apps/web`, telas do scanner) | REST síncrono, OpenAPI (`openapi-guest.yaml`) | U2 |
| C2 | U2 (módulo `marketdata`) | U2 (módulo `scanner`), dentro da API | esquema compartilhado: interface Java pública `MarketListingQuery` | U2 |
| C3 | U1 `u1-base-comum` | U2, U3, U4 (`apps/web`) | esquema compartilhado: propriedades TypeScript da moldura e do kit | U1 |
| C4 | U1 | U5 `u5-admin` (`apps/admin`) | esquema compartilhado: propriedades TypeScript da moldura e do kit | U1 |
| C5 | U1 | U2, U3, U4, U5 | esquema compartilhado: variáveis do tema e catálogos de texto com a lista fechada da varredura | U1 |
| C6 | U2 (botão do detalhe) | `apps/web`, assistente de bot de hoje | URL: `/bots/new?chain=<chain>&mint=<mint>` | U2 |

C1 é o contrato externo que o escopo exige; C2 é contrato porque, neste monólito, as interfaces Java públicas entre módulos são contratos de esquema compartilhado (`project.md`, Corrections) [Q1]. C3 a C5 são as arestas U1 → U2..U5 do grafo [Q3]. C6 não muda o servidor: o link abre o formulário `BotCreate` (`/bots/new`), que repassa `chain` e `mint` ao assistente depois de "Criar rascunho", e o assistente começa o rascunho em "Escolher tokens" com o token (revisão das Units e dos contratos). A U2 também faz o `useRequireSession` guardar a query na origem, para o link não perder `chain` e `mint` quando a sessão expirou. A suíte de capturas (aresta U1 → U2..U5) é só infraestrutura de teste e não leva contrato: cada Unit acrescenta as próprias capturas à suíte da U1.

## C1 — Busca na lista do scanner (REST)

Mudança aditiva na `v1`, sem rota nem versão nova [Q1]. Sem `search`, a resposta e o cursor são os de hoje. O termo inválido volta no `400 VALIDATION_FAILED` de hoje, com `search` na lista de campos inválidos [Q2].

```yaml
openapi: 3.1.0
paths:
  /api/v1/scanner/tokens:
    get:
      operationId: listScannerTokens
      parameters:
        # parâmetros de hoje sem mudança: cursor, limit, sort, order,
        # minLiquidity, maxAgeMinutes, minVolume24h, minHolders, maxRiskScore, sourceId
        - in: query
          name: search
          required: false
          description: >-
            Termo da busca de token (FR7). O servidor apara o termo nas pontas e só então
            valida: de 1 a 44 caracteres, só ^[A-Za-z0-9$._-]+$ (FR7.2). Por isso o schema
            não leva pattern nem maxLength: eles valeriam para o valor cru, e " bonk " é
            válido. Casa com o começo do símbolo, sem diferenciar
            maiúsculas e minúsculas; quando o termo tem de 32 a 44 caracteres Base58, casa
            também com o mint exato. Os sinais $ . _ - casam só como eles mesmos. O símbolo
            unknown nunca casa. Sem o parâmetro, não há busca. O termo entra no cursor:
            um cursor de outra busca é recusado como os cursores de hoje.
          schema:
            type: string
      responses:
        "200":
          description: Página da foto da lista, só com os tokens que casam com a busca
          content:
            application/json:
              schema:
                $ref: "#/components/schemas/ScannerPage"   # sem mudança
        "400":
          description: >-
            VALIDATION_FAILED com a lista de campos (BR2.7); search entra na lista quando,
            depois de aparado, é vazio, longo demais ou tem caractere fora do formato, ou
            quando vem repetido
          content:
            application/problem+json:
              schema:
                $ref: "#/components/schemas/Problem"       # sem mudança
        "429":
          description: RATE_LIMITED, com Retry-After (sem mudança)
        "503":
          description: SOURCE_UNAVAILABLE (sem mudança)
      security:
        - accessToken: []
```

**Comportamento na fronteira:**
- o tenant continua vindo do contexto de autenticação; a busca não lê nenhum dado de cliente;
- o `ScannerQueryParser` acrescenta `search` à lista fechada `ACCEPTED` (que hoje recusa qualquer parâmetro novo), apara o termo e o valida; o app também apara e não envia o parâmetro com o campo vazio ou só com espaços (FR7.7); o servidor recusa `search` vazio depois de aparar com 400 (FR7.8);
- o app mostra a mensagem do catálogo abaixo do campo (o formato aceito), sem repetir o texto do servidor [Q2];
- tempo e repetição: os de hoje (o app não repete um 400; um 429 respeita o `Retry-After`; um 503 mostra o estado de fonte indisponível de hoje);
- a lista aceita sem a busca continua com a meta do NFR5, e o cenário de carga do scanner ganha a busca.

**Testes que mudam junto:** `GuestOpenApiContractTest`, `U7ContractsTest`, `RouteRegistryTest`, os tipos do `apps/web` gerados de novo e o `check:api`.

## C2 — `MarketListingQuery` com a busca (interface Java)

```yaml
shared-schema: java-interface
module: com.memetrade.marketdata
type: MarketListingQuery            # interface pública do módulo marketdata
changes:
  - add: record TokenSearch(String symbolPrefix, Optional<String> mint)
    rules:
      - symbolPrefix já aparado e validado pelo ScannerQueryParser (1 a 44 caracteres do formato de C1)
      - mint presente só quando o termo tem de 32 a 44 caracteres Base58
  - change: record ListingRequest
    add_component: Optional<TokenSearch> search
    keep: construtor secundário com a assinatura de hoje (6 argumentos), que passa Optional.empty()
    reason: LoadtestTokens, o ScannerService e os três testes que constroem o record continuam compilando
unchanged:
  - Filters (seis campos) e anyActive()
  - a métrica dos tokens excluídos por unknown
query_rule: >-
  (starts_with(lower(t.symbol), lower(:prefix)) and lower(t.symbol) <> 'unknown')
  or t.mint = :mint (só com mint), com a exclusão explícita do símbolo unknown (FR7.6)
  e com parâmetros ligados do JdbcClient, aplicada na CTE de candidatos antes da ordem,
  do cursor e do limite; sem LIKE, sem índice, sem migração
consumer_side:
  - ScannerQuery ganha Optional<TokenSearch> search, com construtor secundário
  - filtersDigest() acrescenta "|search=<prefixo em minúsculas>|mint=<mint ou vazio>" só quando há busca
```

## C3 e C4 — Moldura e kit (TypeScript)

```yaml
shared-schema: typescript-props
owner: u1-base-comum
apps/web:
  AppShell:
    current: ShellSection          # de hoje
    titleId: string                # de hoje; id do único h1
    title: ReactNode               # novo; texto do h1, desenhado pelo TopBar
    titleTag?: ReactNode | null    # novo; selo DENTRO do h1: undefined = selo de modo da conta, null = sem selo, elemento = selo da tela
    focusTitleKey?: string         # novo; tabIndex=-1 e foco no h1 ao montar e a cada troca (AccountScreen, BotsShell)
    titleFocusable?: boolean       # novo; só tabIndex=-1 no h1 (PnlScreen)
    className?: string             # de hoje
    children: ReactNode            # de hoje
apps/admin:
  AdminShell:
    title: ReactNode               # novo; cada tela monta a própria moldura
    titleId?: string               # novo; id do único h1
    titleTag?: ReactNode | null    # novo; selo DENTRO do h1 (RealLabel nas telas do REAL); o admin não tem selo de modo da conta
    focusTitleKey?: string         # novo; AdminDataRequestDetail (foco quando o pedido carrega)
    children: ReactNode            # de hoje
both_apps (src/components/ui, código igual, paridade em lib/theme/parity.test.ts):
  PageHeading:
    id: string
    children: ReactNode            # texto do h1
    tag?: ReactNode                # o único selo, desenhado DENTRO do h1
    testId?: string                # mantém os data-testid de hoje
    focusKey?: string              # tabIndex=-1 e foco ao montar e a cada troca
    focusable?: boolean            # só tabIndex=-1
  NavItem:
    href: string
    icon: LucideIcon               # size-5, strokeWidth 1.8, aria-hidden
    label: ReactNode               # nome acessível do link, vindo do catálogo
    current: boolean               # aria-current="page"
    badge?: ReactNode
rules:
  - title é obrigatório desde a U1, sem fase de transição: a U1 passa o h1 de hoje (o mesmo texto,
    id e data-testid) como title em toda tela com sessão dos dois apps e tira o h1 do conteúdo,
    e no admin muda as rotas para cada tela montar o próprio AdminShell; as U2 a U5 só mudam o
    texto e o layout das telas delas
  - só a moldura desenha o h1; um teste Jest por moldura confere um único h1 em cada estado
  - páginas sem moldura com sessão (entrada, termos, privacidade, Acesso restrito) mantêm o h1 no conteúdo
  - nenhum texto próprio nos componentes; tudo vem do catálogo
  - nenhum atributo style
```

## C5 — Tema e catálogos

```yaml
shared-schema: theme-and-catalogs
owner: u1-base-comum
theme.css (os dois apps, as duas paletas, mesmos nomes):
  new_variables: [--hero, --hero-border, --row-selected, --segment-active, --option-selected, --trend-flat]
  typography: h1 700 com −0,02em; texto-base 15 px; JetBrains Mono 500 por next/font/local
catalogs:
  apps/web: lib/i18n/messages.ts e todos os features/*/messages.ts e *-messages.ts
  apps/admin: lib/i18n/messages.ts, features/real/messages.ts, features/legal/messages.ts
  sections_added_by_units:
    U1: login (painel "Sobre o MemeTrade", "Carteiras disponíveis"), app (menu), e "desconhecido" em todo texto de tela dos dois apps no lugar de unknown (FR5 e US1.3 valem para os dois apps; desenho funcional da U1, Q1)
    U2: scanner (busca, Mais filtros, estados da busca, Criar bot PAPER com este token, Paginação), dashboard
    U3: seções das telas do PAPER
    U4: features/real/messages.ts (sem textos novos além dos do canvas)
    U5: catálogo do admin
prohibited_terms_scan:
  list: apps/web/src/content/prohibited-terms.json (o admin lê pelo caminho)
  closed_catalog_list: cada app; um teste de guarda falha se um *messages.ts de src/ ficar fora
```

## Regras de dono e de mudança

- **C1 e C2:** dono U2. Acrescentar um campo opcional ou um parâmetro opcional é livre, e o app ignora campo desconhecido. Tirar ou mudar o sentido de um campo é quebra: exige decisão registrada do responsável, e o `GuestOpenApiContractTest` e o `check:api` falham antes do merge [Q1].
- **C3 a C5:** dono U1. Qualquer Unit pode alterar esses contratos, sempre no próprio commit e com os testes de paridade verdes. Acrescentar uma propriedade opcional, uma variável do tema ou uma seção de catálogo é livre. Mudar ou tirar algo é decidido no ponto de controle da Unit que muda, e os testes de paridade, de um h1 por tela e da varredura pegam a quebra [Q3].
- **C6:** dono U2. A U3 muda o layout do formulário e do assistente, mas mantém a entrada por `/bots/new?chain=&mint=`, o repasse ao assistente e o começo em "Escolher tokens".
- Os tipos do frontend são sempre gerados do contrato, nunca escritos à mão (`team.md`, Code Style).

## Perguntas em aberto

| Contract | Question | Blocks |
|---|---|---|
| — | Nenhuma | — |

## Assumptions & Open Questions

None.
