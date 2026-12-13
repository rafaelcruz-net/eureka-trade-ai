# Entidades — U3 `u3-token-price-chart`

Base:
- `inception/domain-design/components.md` (`MarketPriceHistory` com a entidade `HourlyTokenPrice`, `MarketObservations`, `ChartSeriesScheduler`, `ScannerApi`);
- `inception/contract-design/contract-summary.md` (C4, C5, C6 e C7);
- `inception/requirements-analysis/requirements.md` (FR3.1 a FR3.5, FR4.1 a FR4.3, NFR2, NFR5, NFR7);
- `functional-design-questions.md` ("Já decidido", Q1 a Q4);
- o desenho da U2 (`ObservationSample`, regra da amostra válida BR1.1) e o da U1 (`PassOutcome`).

A U3 cria uma só entidade gravada, o ponto horário de preço (`HourlyTokenPrice`), escrito pela passada `HourlyPricePass` do `marketdata`. A série do detalhe (`PriceSeriesView` e `PriceSeriesPoint`) é um valor de leitura, montado no instante do pedido e nunca gravado. As amostras de 5 min (`ObservationSample`) e o registro de tokens (`Token`) já existem e só são lidos.

```yaml
entities:
  - name: HourlyTokenPrice
    owner: MarketPriceHistory (módulo marketdata)
    description: Preço de fechamento de um token numa hora UTC, derivado das amostras de 5 min. Gravado uma vez pela passada do preço horário e nunca mudado; só a limpeza de 7 dias apaga.
    attributes:
      - name: token
        type: TokenId (chain e mint)
        required: true
        references: Token
      - name: hourStart
        type: instant (UTC)
        required: true
        constraints: início de uma hora cheia UTC (minuto, segundo e fração iguais a zero)
      - name: status
        type: enum
        required: true
        allowed: [KNOWN, UNKNOWN]
        constraints: UNKNOWN quer dizer sempre "a hora não teve amostra válida" e é lido com o motivo NO_SAMPLE (BR1.3); não há coluna de motivo
      - name: price
        type: decimal exato
        required: só quando status é KNOWN
        min: 0
        constraints: o valor da amostra escolhida, sem arredondar e sem ponto flutuante; ausente quando UNKNOWN; nunca zero no lugar de UNKNOWN
      - name: recordedAt
        type: instant (UTC)
        required: true
        constraints: instante da passada que gravou a hora, pelo relógio injetável; sempre a partir de hourStart + 1 h 5 min
    constraints:
      - unique: [token, hourStart]
      - status KNOWN exige price; status UNKNOWN proíbe price
      - imutável depois de gravado (sem atualização); repetir a gravação não faz nada (BR1.6)
      - todos os tokens de uma mesma hora são gravados numa só transação, então uma hora existe na tabela para todos os tokens da passada ou para nenhum (BR1.5)
      - a limpeza apaga as linhas com hourStart anterior a agora − 7 dias (BR2.1); no máximo 168 linhas por token (BR2.2)
      - nenhum dado de conta nem dado pessoal (BR2.3)
    relationships:
      - to: Token
        cardinality: muitos pontos horários para um token (no máximo 168)
        direction: HourlyTokenPrice -> Token

  - name: ObservationSample
    owner: MarketObservations (existe, módulo marketdata)
    description: Amostra de 5 min de um campo de mercado de um token, por fonte. A U3 só lê as amostras do campo PRICE, para o ponto horário e para os baldes de 5 min do 1h e do 4h; não grava nem muda nenhuma.
    attributes:
      - name: token
        type: TokenId
        required: true
        references: Token
      - name: sourceId
        type: identifier
        required: true
        constraints: só fontes habilitadas contam, no instante da passada para o ponto horário gravado e no instante da leitura para os baldes de 5 min (BR1.1); no empate de instante vale a de menor identificador
      - name: field
        type: enum
        required: true
        allowed: [PRICE, LIQUIDITY, VOLUME_24H, HOLDERS]
        constraints: a U3 lê só PRICE
      - name: status
        type: enum
        required: true
        allowed: [KNOWN, UNKNOWN]
      - name: value
        type: decimal exato
        required: só quando status é KNOWN
        min: 0
      - name: observedAt
        type: instant (UTC)
        required: true
      - name: bucketStart
        type: instant (UTC)
        required: true
        constraints: início do balde de 5 min que contém observedAt
    constraints:
      - a retenção de hoje apaga só as amostras com mais de 24 h (comparação estrita); a hora mais antiga que a passada recupera (hora corrente − 23 h) e as 48 janelas de 5 min do 4h ficam sempre dentro dela
    relationships:
      - Token 1 — N ObservationSample

  - name: Token
    owner: MarketObservations (existe)
    description: Registro de um token que alguma coleta já trouxe. A U3 só confere se ele existe (404 TOKEN_NOT_FOUND quando não existe, BR4.2).
    attributes:
      - name: chain
        type: identifier
        required: true
      - name: mint
        type: identifier
        required: true
    constraints:
      - unique: [chain, mint]

  - name: PriceSeriesView
    owner: MarketPriceHistory
    description: Série de preço de um token numa janela, montada no instante da leitura (C4, C6). Nunca gravada.
    attributes:
      - name: window
        type: enum
        required: true
        allowed: [1h, 4h, 1D]
        constraints: no Java, PriceWindow H1 | H4 | D1
      - name: bucket
        type: enum
        required: true
        allowed: [PT5M, PT1H]
        constraints: PT5M no 1h e no 4h; PT1H no 1D
      - name: firstPointAt
        type: instant (UTC)
        required: false
        constraints: o `at` do primeiro ponto KNOWN da janela; ausente quando a janela não tem ponto KNOWN (BR3.5)
      - name: direction
        type: enum
        required: true
        allowed: [UP, DOWN, FLAT, INSUFFICIENT]
        constraints: a mesma função TrendDirections da U2, sobre o primeiro e o último ponto KNOWN (BR3.6)
      - name: points
        type: lista ordenada de PriceSeriesPoint
        required: true
        constraints: exatamente 12 (1h), 48 (4h) ou 24 (1D) pontos, em ordem crescente de `at`, sem buraco entre baldes
    relationships:
      - PriceSeriesView 1 — 12, 48 ou 24 PriceSeriesPoint
      - Token 1 — 0..1 PriceSeriesView por leitura (vazio quando o token não tem registro)

  - name: PriceSeriesPoint
    owner: MarketPriceHistory
    description: Um balde da série.
    attributes:
      - name: at
        type: instant (UTC)
        required: true
        constraints: início do balde de 5 min (1h e 4h) ou da hora (1D)
      - name: status
        type: enum
        required: true
        allowed: [KNOWN, UNKNOWN]
      - name: price
        type: decimal exato
        required: só quando KNOWN
        min: 0
        constraints: trafega como texto decimal no contrato C4
      - name: reason
        type: enum
        required: só quando UNKNOWN
        allowed: [NO_SAMPLE, NOT_RECORDED, BEFORE_HISTORY]
        constraints: NOT_RECORDED só no 1D
    constraints:
      - tipo selado Known(price) | Unknown(reason); nunca null, Optional vazio nem zero no lugar do Unknown

  - name: PassOutcome
    owner: ChartSeriesScheduler (shared.scheduling, existe desde a U1)
    description: Resultado de uma passada (C5). A U3 o devolve com o nome da passada do preço horário; a forma não muda.
    attributes:
      - name: passName
        type: text
        required: true
        constraints: o nome da passada do preço horário, fixado no desenho não funcional
      - name: startedAt
        type: instant (UTC)
        required: true
      - name: durationMillis
        type: integer
        required: true
        min: 0
      - name: knownWritten
        type: integer
        required: true
        min: 0
        constraints: pontos horários KNOWN gravados na passada, somando todas as horas recuperadas
      - name: unknownWritten
        type: integer
        required: true
        min: 0
      - name: purgedRows
        type: integer
        required: true
        min: 0
      - name: failed
        type: boolean
        required: true
```

## Resumo

| Entidade | Dono | Gravada? | Uso na U3 |
|---|---|---|---|
| `HourlyTokenPrice` | `MarketPriceHistory` | sim, pela passada `HourlyPricePass` | um ponto por token e hora, base do 1D; limpo depois de 7 dias |
| `ObservationSample` | `MarketObservations` | sim, pela coleta de hoje | lida para o ponto horário e para os baldes de 5 min do 1h e do 4h |
| `Token` | `MarketObservations` | sim, pela coleta de hoje | conferência de existência (404) |
| `PriceSeriesView` | `MarketPriceHistory` | não | resposta da rota da série de preço (C4) |
| `PriceSeriesPoint` | `MarketPriceHistory` | não | ponto do `LineChart` do detalhe |
| `PassOutcome` | `ChartSeriesScheduler` | não | métricas e log da passada |

## Assumptions & Open Questions

- [assumption] O ponto horário não guarda coluna de motivo nem a fonte da amostra escolhida: a única causa de um ponto `UNKNOWN` gravado é a hora sem amostra válida, lida como `NO_SAMPLE`; a lista de atributos segue a de `components.md` (`tokenId, hourStart, status, price, recordedAt`).
- [assumption] O `at` de cada ponto da série é o início do balde (5 min ou 1 h), não o instante da amostra escolhida, para a série ter sempre 12, 48 ou 24 pontos em passo fixo; a tendência da U2 usa o instante da amostra porque não tem passo fixo.
- [assumption] O `firstPointAt` é o primeiro ponto `KNOWN` da janela devolvida, não o primeiro ponto já gravado do token, porque "histórico desde" mostra onde a linha começa (M3) e as amostras só ficam 24 h.
