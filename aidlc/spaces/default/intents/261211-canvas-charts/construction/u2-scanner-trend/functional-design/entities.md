# Entidades — U2 `u2-scanner-trend`

Base:
- `inception/domain-design/components.md` (`MarketObservations`, `MarketPriceHistory`, `ScannerApi`);
- `inception/contract-design/contract-summary.md` (C2, C3, C6 e C7);
- `inception/requirements-analysis/requirements.md` (FR2.1 a FR2.8, NFR2);
- `functional-design-questions.md` (Q1, Q2).

A U2 não cria tabela nem passada no agendador (limite da Unit). Ela lê as amostras de 5 min que já existem e as entrega como valores calculados no instante da leitura. As entidades abaixo são, portanto, uma entidade existente lida (`ObservationSample`) e valores de leitura que nunca são gravados.

```yaml
entities:
  - name: ObservationSample
    owner: MarketObservations (existe, módulo marketdata)
    description: Amostra de 5 min de um campo de mercado de um token, por fonte. A U2 só lê as amostras do campo PRICE; não grava nem muda nenhuma.
    attributes:
      - name: token
        type: TokenId (chain e mint)
        required: true
        references: Token
      - name: sourceId
        type: identifier
        required: true
        constraints: só fontes habilitadas agora contam; o estado de falha de agora não apaga amostras KNOWN passadas (BR1.1)
      - name: field
        type: enum
        required: true
        allowed: [PRICE, LIQUIDITY, VOLUME_24H, HOLDERS]
        constraints: a U2 lê só PRICE
      - name: status
        type: enum
        required: true
        allowed: [KNOWN, UNKNOWN]
      - name: value
        type: decimal exato
        required: só quando status é KNOWN
        min: 0
        constraints: ausente quando UNKNOWN; nunca zero no lugar de UNKNOWN
      - name: observedAt
        type: instant (UTC)
        required: true
      - name: bucketStart
        type: instant (UTC)
        required: true
        constraints: início do balde de 5 min que contém observedAt; uma amostra por token, fonte, campo e balde
    constraints:
      - a retenção de hoje apaga só as amostras com mais de 24 h (comparação estrita), de hora em hora; a janela da referência (23 h 50 min a 24 h) fica sempre dentro dela
    relationships:
      - Token 1 — N ObservationSample

  - name: PriceChange
    owner: MarketPriceHistory (novo, módulo marketdata)
    description: Variação de 24 h de um token, calculada no instante da leitura. Nunca gravada.
    attributes:
      - name: status
        type: enum
        required: true
        allowed: [KNOWN, UNKNOWN]
      - name: ratio
        type: decimal exato
        required: só quando KNOWN
        constraints: (atual − referência) / referência, com 8 casas decimais e arredondamento meio para o par (BR1.5); 0.1 é +10%
      - name: referenceObservedAt
        type: instant (UTC)
        required: só quando KNOWN
      - name: reason
        type: enum
        required: só quando UNKNOWN
        allowed: [NO_CURRENT_PRICE, NO_REFERENCE, NON_POSITIVE_REFERENCE]
    constraints:
      - tipo selado Known | Unknown; nunca null, Optional vazio nem zero no lugar do Unknown
    relationships:
      - Token 1 — 1 PriceChange por leitura

  - name: TokenTrend
    owner: MarketPriceHistory
    description: Tendência das últimas 24 h de um token, calculada no instante da leitura. Nunca gravada.
    attributes:
      - name: token
        type: TokenId
        required: true
      - name: direction
        type: enum
        required: true
        allowed: [UP, DOWN, FLAT, INSUFFICIENT]
      - name: points
        type: lista de TrendPoint
        required: true
        min: 0
        max: 24
        constraints: em ordem crescente de hora; só as horas com amostra válida; lista vazia para token sem amostra ou desconhecido
    relationships:
      - TokenTrend 1 — 0..24 TrendPoint

  - name: TrendPoint
    owner: MarketPriceHistory
    description: Um ponto da tendência, a última amostra válida de uma hora UTC.
    attributes:
      - name: at
        type: instant (UTC)
        required: true
        constraints: observedAt da amostra escolhida (não o início da hora)
      - name: price
        type: decimal exato
        required: true
        min: 0
```

## Resumo

| Entidade | Dono | Gravada? | Uso na U2 |
|---|---|---|---|
| `ObservationSample` | `MarketObservations` | sim, pela coleta de hoje | lida para a referência de 24 h e para os pontos da tendência |
| `PriceChange` | `MarketPriceHistory` | não | campo `change24h` de cada linha da lista do scanner (C2) |
| `TokenTrend` | `MarketPriceHistory` | não | item da leitura da tendência (C3) |
| `TrendPoint` | `MarketPriceHistory` | não | ponto da `Sparkline` |

## Assumptions & Open Questions

- [assumption] A escala de 8 casas da razão (BR1.5) é escolha deste desenho: a divisão entre dois decimais pode não terminar, e o contrato C2 só fixa um decimal em texto. Oito casas sobram para a tela, que mostra duas casas do percentual.
