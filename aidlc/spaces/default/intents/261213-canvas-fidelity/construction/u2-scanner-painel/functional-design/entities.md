# Entidades — U2 `u2-scanner-painel`

Base: `functional-design-questions.md` desta pasta (Q1 a Q3, Q5 e Q6 com A; Q4 com o fundador) [Q1] [Q2] [Q3] [Q5] [Q6], `inception/contract-design/contract-summary.md` (C1, C2, C6), `inception/requirements-analysis/requirements.md` (FR7 a FR11; NFR5 a NFR8), `inception/domain-design/components.md` (`ScannerListing`, `MarketListing`, `WebScannerScreen`, `WebDashboardScreen`, `ScannerLoadScenario`) e o código de hoje (`ScannerQuery.java`, `MarketListingQuery.java`, `filters.ts`) [desc] [scope].

Nenhuma entidade nova é gravada: nenhuma tabela, migração ou índice (NFR5.2). As entidades abaixo são valores de pedido e estados de tela. A busca muda o pedido da lista, a chave do cursor e o estado do formulário do scanner, e o painel ganha a vista "Do scanner".

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q6]: as perguntas de `functional-design-questions.md`, nesta pasta.

## Modelo

```yaml
entities:
  - name: SearchTerm
    description: O valor cru do parâmetro search de GET /api/v1/scanner/tokens, antes de aparar (C1).
    attributes:
      - { name: raw, type: string, required: false, constraints: "presente no máximo uma vez; repetido é recusado (BR1.2)" }
    relationships:
      - { to: TokenSearch, cardinality: "0..1 -> 0..1", direction: "SearchTerm válido gera um TokenSearch" }

  - name: TokenSearch
    description: A busca já aparada e validada, passada do módulo scanner ao marketdata pela interface pública MarketListingQuery (C2).
    attributes:
      - { name: symbolPrefix, type: string, required: true, min: 1, max: 44, constraints: "só ^[A-Za-z0-9$._-]+$ depois de aparar; casa com o começo do símbolo sem diferenciar caixa" }
      - { name: mint, type: string, required: false, min: 32, max: 44, constraints: "presente só quando symbolPrefix inteiro é Base58 (sem 0, O, I, l) com 32 a 44 caracteres; casa com o mint exato, diferenciando caixa" }
    constraints:
      - "o símbolo unknown (em qualquer caixa) nunca casa pelo prefixo"
      - "os sinais $ . _ - são literais, nunca curinga"
    relationships:
      - { to: ListingRequest, cardinality: "0..1 -> 1", direction: "ListingRequest leva Optional<TokenSearch>" }

  - name: ListingRequest
    description: O pedido da página da lista na interface MarketListingQuery (de hoje), com o componente novo search.
    attributes:
      - { name: snapshotAt, type: instant, required: true }
      - { name: filters, type: Filters, required: true, constraints: "os seis filtros de hoje, sem mudança" }
      - { name: sort, type: enum, allowed: [AGE, LIQUIDITY, VOLUME_24H, HOLDERS, RISK_SCORE], required: true }
      - { name: order, type: enum, allowed: [ASC, DESC], required: true }
      - { name: after, type: Position, required: false }
      - { name: limit, type: integer, required: true, min: 1, max: 100 }
      - { name: search, type: TokenSearch, required: false, default: "vazio (Optional.empty())" }
    constraints:
      - "o construtor secundário com os 6 argumentos de hoje passa search vazio (C2)"

  - name: ScannerQuery
    description: O pedido validado do scanner (de hoje), com o componente novo search e a chave do cursor.
    attributes:
      - { name: filters, type: Filters, required: true }
      - { name: sort, type: enum, required: true }
      - { name: order, type: enum, required: true }
      - { name: cursor, type: string, required: false, max: 1024 }
      - { name: limit, type: integer, required: true, min: 1, max: 100, default: 50 }
      - { name: search, type: TokenSearch, required: false, default: "vazio" }
    constraints:
      - "filtersDigest acrescenta |search=<symbolPrefix em minúsculas>|mint=<mint ou vazio> só quando há busca; sem busca, o digest é o de hoje, byte a byte (BR1.6)"
      - "o construtor secundário com os 5 argumentos de hoje passa search vazio"

  - name: ScannerFormState
    description: O estado do formulário de filtros da tela do scanner (filters.ts), que vive no endereço da página.
    attributes:
      - { name: search, type: string, required: false, constraints: "o texto digitado; vai ao endereço como search só aparado e não vazio" }
      - { name: filters, type: ScannerFilters, required: true, constraints: "os seis campos de hoje" }
      - { name: sort, type: enum, required: true, default: AGE }
      - { name: order, type: enum, required: false }
      - { name: moreFiltersOpen, type: boolean, required: true, default: "true quando algum dos 6 campos de Mais filtros tem valor no endereço; senão false" }
      - { name: searchError, type: string, required: false, constraints: "texto do catálogo; presente quando o termo aparado passa de 44 caracteres ou tem caractere fora do formato" }

  - name: TokenSelection
    description: O token escolhido na tabela e mostrado no detalhe fixo.
    attributes:
      - { name: chain, type: string, required: false }
      - { name: mint, type: string, required: false }
    constraints:
      - "vazio na carga e depois de uma busca sem resultado; o detalhe mostra então Escolha um token na lista."
      - "durante a carga da lista, continua com o último token escolhido"

  - name: DashboardScannerTokens
    description: Os 4 tokens do cartão Do scanner do painel, da mesma leitura da lista que o painel já faz (Q3).
    attributes:
      - { name: tokens, type: "list of ListedToken", required: true, max: 4 }
      - { name: change24h, type: "map mint -> value | unknown", required: true, constraints: "da leitura da tendência de hoje" }
      - { name: state, type: enum, allowed: [LOADING, READY, EMPTY, ERROR], required: true }

  - name: LoadSearchMix
    description: A mistura de leituras da lista no cenário charts de scripts/load/ (Q6).
    attributes:
      - { name: plain, type: ratio, default: 0.5 }
      - { name: prefix, type: ratio, default: 0.25, constraints: "2 caracteres de um símbolo da primeira página lida" }
      - { name: mint, type: ratio, default: 0.25, constraints: "um mint exato da primeira página lida" }
    constraints:
      - "metade das leituras com busca leva também minLiquidity"
```

## Resumo

| Entidade | Onde vive | O que muda |
|---|---|---|
| `SearchTerm` | parâmetro `search` da rota | novo, opcional |
| `TokenSearch` | `MarketListingQuery` (marketdata) | novo record público |
| `ListingRequest` | `MarketListingQuery` | ganha `search`, com construtor secundário |
| `ScannerQuery` | módulo scanner | ganha `search`; o `filtersDigest` inclui a busca |
| `ScannerFormState` | `filters.ts` do web | ganha `search` e o bloco "Mais filtros" |
| `TokenSelection` | `ScannerScreen` | o detalhe fica sempre presente |
| `DashboardScannerTokens` | painel do web | novo, a partir da leitura de hoje |
| `LoadSearchMix` | `scripts/load/charts.mjs` | nova mistura de leituras |

## Assumptions & Open Questions

- A Q4 (coluna "Ações" e contagem de bots no painel) espera o fundador; ela não muda nenhuma entidade desta lista.
