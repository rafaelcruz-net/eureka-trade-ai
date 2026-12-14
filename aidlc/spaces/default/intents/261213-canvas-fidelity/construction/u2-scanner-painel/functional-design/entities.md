# Entidades — U2 `u2-scanner-painel`

Base: `functional-design-questions.md` desta pasta (Q1 a Q3, Q5 e Q6 com A; Q4 e Q7 com A por decisão do fundador; Q1 e Q3 com a premissa corrigida na revisão 1) [Q1] [Q2] [Q3] [Q4] [Q5] [Q6] [Q7], `inception/contract-design/contract-summary.md` (C1, C2, C6), `inception/requirements-analysis/requirements.md` (FR7 a FR11; NFR5 a NFR8), `inception/domain-design/components.md` (`ScannerListing`, `MarketListing`, `WebScannerScreen`, `WebDashboardScreen`, `ScannerLoadScenario`) e o código de hoje (`ScannerQuery.java`, `MarketListingQuery.java`, `filters.ts`) [desc] [scope].

Nenhuma entidade nova é gravada: nenhuma tabela, migração ou índice (NFR5.2). As entidades abaixo são valores de pedido e estados de tela. A busca muda o pedido da lista, a chave do cursor e o estado do formulário do scanner, e o painel ganha a vista "Do scanner".

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- [Q1] a [Q7]: as perguntas de `functional-design-questions.md`, nesta pasta.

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
    description: O estado do formulário de filtros da tela do scanner (filters.ts); os filtros, a ordem e o sentido vivem no endereço da página, e a busca vive só no estado da tela (Q3 dos NFR, decisão do fundador).
    attributes:
      - { name: search, type: string, required: false, constraints: "o texto digitado; vai só ao pedido como search, aparado e não vazio; nunca ao endereço nem ao histórico; perde-se ao recarregar ou abrir por link; um search no endereço é ignorado (BR2.4, desvio do FR7.5)" }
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
      - "vazio na carga, depois de uma busca sem resultado e depois do Esc (BR4.7); o detalhe mostra então Escolha um token na lista., sem campo nenhum e sem chamada"
      - "com token, o detalhe chama a avaliação como hoje e mostra o bloco do Indicador com os data-testid de hoje (BR4.2)"
      - "durante a carga da lista, continua com o último token escolhido"

  - name: DashboardScannerTokens
    description: Os 4 tokens do cartão Do scanner do painel, de uma leitura incondicional da lista com limit=4 na abertura do painel, que o fallback das fontes reaproveita (Q3 com a premissa corrigida; BR5.3, BR5.8).
    attributes:
      - { name: tokens, type: "list of ScannerRow", required: true, max: 4, constraints: "na ordem da resposta (ordem padrão, sem filtro nem busca)" }
      - { name: price, type: "MarketValue por linha (KNOWN ou UNKNOWN)", required: true, constraints: "ScannerRow.price; UNKNOWN mostra desconhecido, nunca zero" }
      - { name: change24h, type: "PriceChange24h por linha (KNOWN ou UNKNOWN)", required: true, constraints: "ScannerRow.change24h, da mesma resposta; nenhuma leitura da tendência" }
      - { name: state, type: enum, allowed: [LOADING, READY, EMPTY, ERROR], required: true, constraints: "ERROR mostra o CardError com Tentar de novo, que repete só esta leitura" }
    constraints:
      - "uma leitura por abertura do painel, sem repetição periódica; conta no grupo scanner do limitador (60 por pessoa em 60 s)"

  - name: LoadSearchMix
    description: A mistura de leituras da lista no cenário charts de scripts/load/ (Q6).
    attributes:
      - { name: plain, type: ratio, default: 0.5 }
      - { name: prefix, type: ratio, default: 0.25, constraints: "os 2 primeiros caracteres do símbolo da primeira linha com símbolo conhecido, de 2 caracteres ou mais e no formato; sem linha que sirva, CH (do CHRT semeado)" }
      - { name: mint, type: ratio, default: 0.25, constraints: "o mint da primeira linha com mint Base58 de 32 a 44 caracteres; sem linha que sirva, chartsMint(0)" }
      - { name: dashboardPaceMs, type: integer, default: 60000, constraints: "uma leitura da lista do painel (limit=4, sem filtro) por pessoa a cada 60 s" }
    constraints:
      - "metade das leituras com busca leva também minLiquidity, alternando dentro de cada tipo pela paridade de floor(n / 4): prefixo sem em n = 1, 9 e com em n = 5, 13; mint sem em n = 3, 11 e com em n = 7, 15 (NFR5.5)"
      - "o prefixo CH é o controle: casa os 100 CHRT, que entram na lista por uma observação de preço recente em market_observation, sem liquidez (correção da revisão 1 do desenho NFR, R-01: sem essa semente CH casava 0 linhas, e CH nunca foi o pior caso)"
      - "o prefixo PR é o pior caso da busca: casa os 5 000 PRCE, quase todo o universo do run; o pior caso de custo da rota é a lista sem busca sobre todo o universo"
      - "a 1ª e a 2ª leituras com prefixo medidas de cada pessoa usam CH, a 3ª e a 4ª PR, as seguintes o termo tirado; p95 de CH e de PR à parte no relatório (NFR5.6)"
      - "o universo do run (mais de 5 100 tokens, não os cerca de 400 do beta) e os totais casados de CH e de PR são conferidos por uma sonda antes da medida; abaixo de 5 100, 100 e 5 000 é medida inválida e o run fica vermelho"
      - "DURATION_S abaixo de 270 s é recusado antes das sementes, com mensagem clara (revisão 1 do desenho NFR, R-04)"
```

## Resumo

| Entidade | Onde vive | O que muda |
|---|---|---|
| `SearchTerm` | parâmetro `search` da rota | novo, opcional |
| `TokenSearch` | `MarketListingQuery` (marketdata) | novo record público |
| `ListingRequest` | `MarketListingQuery` | ganha `search`, com construtor secundário |
| `ScannerQuery` | módulo scanner | ganha `search`; o `filtersDigest` inclui a busca |
| `ScannerFormState` | `filters.ts` do web | ganha `search` (só no estado da tela, fora do endereço) e o bloco "Mais filtros" |
| `TokenSelection` | `ScannerScreen` | o detalhe fica sempre presente |
| `DashboardScannerTokens` | painel do web | novo, de uma leitura com `limit=4` na abertura, reaproveitada pelo fallback das fontes |
| `LoadSearchMix` | `scripts/load/charts.mjs` | nova mistura de leituras |

## Assumptions & Open Questions

- A Q4 (coluna "Ações" e contagem de bots no painel) foi respondida com A pelo fundador; ela não muda nenhuma entidade desta lista.
- A Q3 dos NFR (B, decisão do fundador de 2026-12-14, "Tirar search da URL") muda o `ScannerFormState`: a busca sai do endereço da página, como desvio do FR7.5.
