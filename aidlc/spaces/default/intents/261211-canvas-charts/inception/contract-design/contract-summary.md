# Resumo dos contratos — Gráficos do canvas

Base:
- `inception/units-generation/unit-of-work.md` e `unit-of-work-dependency.md` (U1 → U2 → U3);
- `inception/domain-design/components.md` e `decisions.md`;
- `inception/requirements-analysis/requirements.md` (FR1 a FR5, NFR1 a NFR13);
- `contract-design-questions.md` (Q1, Q2);
- o contrato de hoje `apps/api/openapi/openapi-guest.yaml`.

As mudanças no contrato público são só aditivas na `v1`: três rotas novas e um campo novo na linha do scanner. Os esquemas novos seguem as convenções de hoje:
- decimal exato em texto;
- união discriminada por `status` para o dado ausente;
- `additionalProperties: false`;
- erros em `problem+json`.

Os tipos do `apps/web` são gerados desse contrato. As rotas novas são de convidado autenticado (`accessToken`) e seguem as regras de hoje: novo aceite dos termos (`403 TERMS_REACCEPTANCE_REQUIRED`), o registro em `tenancy/route-registry.yml` e o teste negativo de isolamento.

## Contracts

| # | Provider Unit | Consumer | Mechanism | Owner |
|---|---|---|---|---|
| C1 | U1 `u1-pnl-chart` (`PaperPnlHistory`, `pnl/web`) | External: public web (`apps/web`, cartão do painel) | REST/HTTP (OpenAPI guest) | U1 |
| C2 | U2 `u2-scanner-trend` (`ScannerApi`) | External: public web (`apps/web`, tabela do scanner) | REST/HTTP, campo novo na rota de hoje | U2 |
| C3 | U2 `u2-scanner-trend` (`ScannerApi`) | External: public web (`apps/web`, coluna "Tendência") | REST/HTTP (OpenAPI guest) | U2 |
| C4 | U3 `u3-token-price-chart` (`ScannerApi`) | External: public web (`apps/web`, detalhe do token) | REST/HTTP (OpenAPI guest) | U3 |
| C5 | U1 `u1-pnl-chart` (`ChartSeriesScheduler`) | U3 `u3-token-price-chart` (passada do preço horário) | interface Java pública (esquema compartilhado) | U1 |
| C6 | U2 `u2-scanner-trend` (`marketdata.api`) | U3 `u3-token-price-chart` (estende) e o `ScannerApi` de U2 e U3 | interface Java pública (esquema compartilhado) | U2 |
| C7 | U1 `u1-pnl-chart` (`ChartKit`) | U2 e U3 (`Sparkline`, `LineChart`, `PeriodToggle`) | props TypeScript (esquema compartilhado) | U1 |
| C8 | U1 `u1-pnl-chart` (`bots`, `BotDirectory`) | U1 (`PnlTotals`, tarefa de fundo) | interface Java pública, entre módulos dentro da U1 | U1 |

## C1 — Série do P&L PAPER

```yaml
openapi: 3.0.3
paths:
  /api/v1/pnl/paper/history:
    get:
      operationId: getPaperPnlHistory
      summary: Série horária do P&L PAPER da conta autenticada (FR1.7). Só PAPER; nunca soma o REAL (C-01).
      parameters:
        - in: query
          name: period
          required: true
          schema:
            type: string
            enum: [1D, 7D, 30D]
      responses:
        "200":
          description: Série do período, só com horas fechadas (a hora hh a partir de hh:20 UTC, ADR-007)
          content:
            application/json:
              schema:
                $ref: "#/components/schemas/PaperPnlHistory"
        "400":
          description: "VALIDATION_FAILED: período ausente ou fora de 1D, 7D e 30D"
          content:
            application/problem+json:
              schema: { $ref: "#/components/schemas/Problem" }
        "403":
          description: "TERMS_REACCEPTANCE_REQUIRED: versão nova dos termos sem aceite"
          content:
            application/problem+json:
              schema: { $ref: "#/components/schemas/Problem" }
        "429":
          description: "RATE_LIMITED: o limite de leitura por pessoa das rotas do painel (Retry-After diz quando tentar de novo)"
          content:
            application/problem+json:
              schema: { $ref: "#/components/schemas/Problem" }
        "503":
          description: "SERVICE_UNAVAILABLE: não foi possível ler a série agora"
          content:
            application/problem+json:
              schema: { $ref: "#/components/schemas/Problem" }
      security:
        - accessToken: []
components:
  schemas:
    PaperPnlHistory:
      type: object
      additionalProperties: false
      description: Sem parâmetro de conta; a conta vem do token de acesso (NFR4). Moeda sempre USD.
      properties:
        period: { type: string, enum: [1D, 7D, 30D] }
        bucket: { type: string, enum: [PT1H, PT4H], description: "PT1H no 1D e no 7D; PT4H no 30D" }
        currency: { type: string, enum: [USD] }
        firstSnapshotAt:
          type: string
          format: date-time
          description: Primeiro retrato da conta (histórico desde). Ausente, nunca null, quando ainda não há retrato.
        hasPaperBot:
          type: boolean
          description: false quando a conta nunca teve bot PAPER (AC1.3.4)
        points:
          type: array
          description: "24 (1D), 168 (7D) ou 180 (30D) pontos, em ordem crescente, início do balde em UTC"
          items: { $ref: "#/components/schemas/PnlSeriesPoint" }
      required: [period, bucket, currency, hasPaperBot, points]
    PnlSeriesPoint:
      type: object
      additionalProperties: false
      properties:
        at: { type: string, format: date-time }
        value: { $ref: "#/components/schemas/PnlSeriesValue" }
      required: [at, value]
    PnlSeriesValue:
      discriminator:
        propertyName: status
        mapping:
          KNOWN: "#/components/schemas/PnlKnown"
          UNKNOWN: "#/components/schemas/PnlSeriesUnknown"
      oneOf:
        - $ref: "#/components/schemas/PnlKnown"
        - $ref: "#/components/schemas/PnlSeriesUnknown"
    PnlSeriesUnknown:
      type: object
      additionalProperties: false
      properties:
        status: { type: string, enum: [UNKNOWN] }
        reason:
          type: string
          enum: [PRICE_UNKNOWN, NOT_RECORDED, BEFORE_HISTORY]
          description: "PRICE_UNKNOWN: retrato gravado como UNKNOWN; NOT_RECORDED: hora sem retrato (FR1.8); BEFORE_HISTORY: antes do primeiro retrato (FR1.10)"
      required: [status, reason]
```

- `PnlKnown` (`status: KNOWN`, `value` decimal em texto) é o esquema de hoje, reaproveitado.
- Um bloco de 4 h `UNKNOWN` leva o motivo da primeira hora `UNKNOWN` do bloco.
- Os tipos entram nas listas fechadas do `NeverSumModesArchitectureTest` como só PAPER.

## C2 — Variação de 24 h na lista do scanner

```yaml
components:
  schemas:
    ScannerRow:
      properties:
        change24h:
          $ref: "#/components/schemas/PriceChange24h"
      required: [change24h]   # campo novo; os demais campos de hoje não mudam
    PriceChange24h:
      discriminator:
        propertyName: status
        mapping:
          KNOWN: "#/components/schemas/PriceChangeKnown"
          UNKNOWN: "#/components/schemas/PriceChangeUnknown"
      oneOf:
        - $ref: "#/components/schemas/PriceChangeKnown"
        - $ref: "#/components/schemas/PriceChangeUnknown"
    PriceChangeKnown:
      type: object
      additionalProperties: false
      properties:
        status: { type: string, enum: [KNOWN] }
        ratio:
          type: string
          pattern: ^-?\d+(\.\d+)?$
          description: "(atual − referência) / referência, exato; 0.1 é +10%. A tela formata com duas casas."
        referenceObservedAt: { type: string, format: date-time }
      required: [status, ratio, referenceObservedAt]
    PriceChangeUnknown:
      type: object
      additionalProperties: false
      properties:
        status: { type: string, enum: [UNKNOWN] }
        reason:
          type: string
          enum: [NO_REFERENCE, NO_CURRENT_PRICE, NON_POSITIVE_REFERENCE]
      required: [status, reason]
```

- A referência é a amostra válida mais antiga com idade entre 23 h 50 min e 24 h, medida do instante da leitura (FR2.3).
- O limite de leitura de hoje do scanner (`ScannerRateLimitFilter`) continua igual.

## C3 — Tendência dos tokens da página

```yaml
openapi: 3.0.3
paths:
  /api/v1/scanner/trends:
    get:
      operationId: getScannerTrends
      summary: Tendência das últimas 24 h dos tokens pedidos (FR2.4 a FR2.6)
      parameters:
        - in: query
          name: tokens
          required: true
          description: "Lista separada por vírgula de chain:mint, de 1 a 100 itens. chain é o identificador da rede como em ScannerRow.chain (hoje só solana); mint é o endereço Base58 como em ScannerRow.mint. Itens repetidos são aceitos e respondidos uma vez só"
          schema: { type: string, maxLength: 8000 }
      responses:
        "200":
          description: Uma entrada por token distinto pedido, na ordem da primeira ocorrência
          content:
            application/json:
              schema: { $ref: "#/components/schemas/ScannerTrends" }
        "400":
          description: "VALIDATION_FAILED: lista vazia, acima de 100 itens distintos ou item mal formado"
          content:
            application/problem+json:
              schema: { $ref: "#/components/schemas/Problem" }
        "403":
          description: "TERMS_REACCEPTANCE_REQUIRED"
          content:
            application/problem+json:
              schema: { $ref: "#/components/schemas/Problem" }
        "429":
          description: "RATE_LIMITED: o mesmo limite de leitura do scanner"
          content:
            application/problem+json:
              schema: { $ref: "#/components/schemas/Problem" }
        "503":
          description: "SERVICE_UNAVAILABLE"
          content:
            application/problem+json:
              schema: { $ref: "#/components/schemas/Problem" }
      security:
        - accessToken: []
components:
  schemas:
    ScannerTrends:
      type: object
      additionalProperties: false
      properties:
        asOf: { type: string, format: date-time }
        items:
          type: array
          maxItems: 100
          items: { $ref: "#/components/schemas/TokenTrend" }
      required: [asOf, items]
    TokenTrend:
      type: object
      additionalProperties: false
      description: Um token desconhecido vem com points vazio e direction INSUFFICIENT, nunca com erro
      properties:
        chain: { type: string }
        mint: { type: string }
        direction: { type: string, enum: [UP, DOWN, FLAT, INSUFFICIENT] }
        points:
          type: array
          maxItems: 24
          description: Só as horas com amostra (23 fechadas mais a corrente); uma hora sem amostra não aparece
          items: { $ref: "#/components/schemas/PricePoint" }
      required: [chain, mint, direction, points]
    PricePoint:
      type: object
      additionalProperties: false
      properties:
        at: { type: string, format: date-time }
        price: { type: string, pattern: ^-?\d+(\.\d+)?$ }
      required: [at, price]
```

## C4 — Série de preço do detalhe

```yaml
openapi: 3.0.3
paths:
  /api/v1/tokens/{chain}/{mint}/price-history:
    get:
      operationId: getTokenPriceHistory
      summary: Série de preço do token por janela (FR3.4)
      parameters:
        - { in: path, name: chain, required: true, schema: { type: string } }
        - { in: path, name: mint, required: true, schema: { type: string } }
        - in: query
          name: window
          required: true
          schema: { type: string, enum: [1h, 4h, 1D] }
      responses:
        "200":
          description: "1h: 12 baldes de 5 min; 4h: 48 baldes de 5 min; 1D: 24 horas. Token conhecido fora da lista: 200 com lacunas"
          content:
            application/json:
              schema: { $ref: "#/components/schemas/TokenPriceHistory" }
        "400":
          description: "VALIDATION_FAILED: janela fora de 1h, 4h e 1D"
          content:
            application/problem+json:
              schema: { $ref: "#/components/schemas/Problem" }
        "403":
          description: "TERMS_REACCEPTANCE_REQUIRED"
          content:
            application/problem+json:
              schema: { $ref: "#/components/schemas/Problem" }
        "404":
          description: "TOKEN_NOT_FOUND: nenhuma coleta trouxe este token"
          content:
            application/problem+json:
              schema: { $ref: "#/components/schemas/Problem" }
        "429":
          description: "RATE_LIMITED: o mesmo limite de leitura do scanner"
          content:
            application/problem+json:
              schema: { $ref: "#/components/schemas/Problem" }
        "503":
          description: "SERVICE_UNAVAILABLE"
          content:
            application/problem+json:
              schema: { $ref: "#/components/schemas/Problem" }
      security:
        - accessToken: []
components:
  schemas:
    TokenPriceHistory:
      type: object
      additionalProperties: false
      properties:
        window: { type: string, enum: [1h, 4h, 1D] }
        bucket: { type: string, enum: [PT5M, PT1H] }
        firstPointAt: { type: string, format: date-time, description: "Ausente quando não há ponto" }
        direction: { type: string, enum: [UP, DOWN, FLAT, INSUFFICIENT] }
        points:
          type: array
          items: { $ref: "#/components/schemas/PriceSeriesPoint" }
      required: [window, bucket, direction, points]
    PriceSeriesPoint:
      type: object
      additionalProperties: false
      properties:
        at: { type: string, format: date-time }
        value: { $ref: "#/components/schemas/PriceSeriesValue" }
      required: [at, value]
    PriceSeriesValue:
      discriminator:
        propertyName: status
        mapping:
          KNOWN: "#/components/schemas/PriceSeriesKnown"
          UNKNOWN: "#/components/schemas/PriceSeriesUnknown"
      oneOf:
        - $ref: "#/components/schemas/PriceSeriesKnown"
        - $ref: "#/components/schemas/PriceSeriesUnknown"
    PriceSeriesKnown:
      type: object
      additionalProperties: false
      properties:
        status: { type: string, enum: [KNOWN] }
        price: { type: string, pattern: ^-?\d+(\.\d+)?$ }
      required: [status, price]
    PriceSeriesUnknown:
      type: object
      additionalProperties: false
      properties:
        status: { type: string, enum: [UNKNOWN] }
        reason: { type: string, enum: [NO_SAMPLE, NOT_RECORDED, BEFORE_HISTORY] }
      required: [status, reason]
```

O `TOKEN_NOT_FOUND` é um código novo no catálogo de códigos de erro do convidado. O `NOT_FOUND` de hoje continua para recurso de outra conta ou que não existe na conta. O `TOKEN_NOT_FOUND` diz só que nenhuma coleta trouxe aquele token, um dado de mercado e não de conta. O cliente distingue os dois pelo campo `code` do `Problem`, e o detalhe mostra "Ainda não há histórico" para ele, nunca um erro.

## C5 — Passada do agendador (interface Java)

```yaml
# shared-schema: tipo neutro em com.memetrade.shared.scheduling (pacote compartilhado, sem regra de negócio),
# para nenhum módulo depender de outro por causa dele: pnl e marketdata dependem só de shared, como já fazem
# com shared.clock e shared.retention.
SeriesPass:
  package: com.memetrade.shared.scheduling (SeriesPass e PassOutcome)
  owner: U1 (cria o pacote e o tipo)
  implementers:
    - pnl, implementação no pacote infra do módulo: PaperPnlHistoryPass (U1)
    - marketdata, implementação no pacote infra do módulo: HourlyPricePass (U3)
  scheduler:
    - ChartSeriesScheduler fica em com.memetrade.shared.scheduling e conhece só a interface SeriesPass,
      nunca as classes dos módulos; uma regra ArchUnit nova confere que shared.scheduling não importa
      nenhum módulo de negócio
  method: run(Instant now) -> PassOutcome
  PassOutcome:
    fields: [passName, startedAt, durationMillis, knownWritten, unknownWritten, purgedRows, failed]
  rules:
    - cada passada pega o próprio ShedLock e devolve logo se outra instância tem o lock
    - a passada termina em menos de 5 min com 1 000 contas; ela não lança exceção para o agendador:
      uma falha vira failed=true com log e métrica, e a outra passada roda mesmo assim
    - now vem do relógio injetável; nenhuma passada chama now() no domínio
  extension:
    - o ChartSeriesScheduler recebe uma lista de SeriesPass injetada pelo Spring, em ordem fixa (P&L, depois preço);
      a U3 só registra a implementação dela, sem mudar o agendador
```

## C6 — Leituras de preço do `marketdata` (interface Java)

```yaml
# shared-schema: marketdata.api
PriceHistoryQuery:
  owner: U2 (cria); U3 acrescenta métodos de forma aditiva
  methods:
    change24h(List<TokenId> tokens, Instant now) -> Map<TokenId, PriceChange>   # U2
    trends(List<TokenId> tokens, Instant now) -> List<TokenTrendView>          # U2, no máximo 100 tokens
    series(TokenId token, PriceWindow window, Instant now) -> Optional<PriceSeriesView>   # U3; vazio = token sem registro (404)
  types:
    PriceChange: sealed Known(BigDecimal ratio, Instant referenceObservedAt) | Unknown(PriceChangeReason)
    TokenTrendView: [tokenId, direction: UP|DOWN|FLAT|INSUFFICIENT, points: List<(Instant at, BigDecimal price)>]
    PriceWindow: H1 | H4 | D1
    PriceSeriesView: [window, bucket, firstPointAt?, direction, points: List<(Instant at, SeriesValue)>]
    SeriesValue: sealed Known(BigDecimal price) | Unknown(NO_SAMPLE|NOT_RECORDED|BEFORE_HISTORY)
  rules:
    - tipos selados para o dado ausente, nunca null nem zero; BigDecimal, nunca double
    - a regra de direção de 1% vive aqui (U2) e é a mesma em trends e em series
    - o scanner só usa esta interface, nunca as tabelas do marketdata (ArchUnit)
```

## C7 — Kit de gráficos do `apps/web` (props TypeScript)

```yaml
# shared-schema: apps/web, fora de src/components/ui
LineChartProps:
  state: "ready | partial | gap | empty | loading | error"
  points: "Array<{ at: string; value: { status: 'KNOWN'; amount: string } | { status: 'UNKNOWN' } }>"
  historySince: "string | undefined"
  label: "string  # nome acessível pronto (período ou token e janela, e direção)"
  zeroLine: boolean
  tickFormat: "hour | weekday | date"
  emptyText: string
  errorSlot: ReactNode
PeriodToggleProps:
  groupLabel: string
  options: "readonly string[]"
  value: string
  onChange: "(value: string) => void"
SparklineProps:            # acrescentado pela U2
  state: "ready | none | loading | error"
  points: "Array<{ at: string; price: string }>"
  direction: "UP | DOWN | FLAT | INSUFFICIENT"
  directionText: "string  # do catálogo, para o sr-only"
rules:
  - nenhum texto próprio, nenhum style, nenhum pacote novo; cores só do tema
  - os decimais chegam como texto; só a posição no desenho vira número
  - props novas só de forma aditiva e opcional
```

## C8 — Contas com bot PAPER (interface Java, dentro da U1)

```yaml
# shared-schema: pnl.api.BotDirectory, implementado pelo módulo bots (inversão de dependência:
# a interface fica no pnl e o bots a implementa, então não há ciclo entre os módulos)
BotDirectory:
  added_method: accountsWithPaperBots(int limit, Optional<AccountRef> after) -> List<AccountRef>
  AccountRef: [tenantId, userId]
  rules:
    - consulta fora do tenant, só para a tarefa de fundo; devolve só identificadores, nunca dados do bot
    - inclui bots PAPER excluídos e exclui contas anonimizadas
    - paginação por cursor, para a passada percorrer 1 000 contas em lotes
    - restrita por ArchUnit ao PaperPnlHistory, como a exceção de hoje do ownedByAnotherTenant
  founder_decision:
    - segunda exceção à regra de que toda consulta de dados de cliente filtra pelo tenant, autorizada pelo
      fundador nesta etapa (2026-12-12), com as condições acima; a regra do team.md (Code Style) que chama o
      ownedByAnotherTenant de "exceção única" ganha esta segunda exceção pelo registro de aprendizados
```

## Contract ownership rules

- Cada contrato pertence à Unit provedora da tabela acima. A Unit dona altera o esquema no `openapi-guest.yaml` ou na interface Java, e os tipos do `apps/web` são regenerados (`check:api` e os testes de contrato da CI).
- **Mudança aditiva:**
  - é aceita sem acordo: campo novo opcional ou método novo na interface;
  - um valor novo num enum de motivo (`reason`) também é aditivo, mas o cliente gerado valida enums fechados. Por isso, o `apps/web` lê o `reason` como texto: só o `status` decide `KNOWN` ou `UNKNOWN`, e um motivo desconhecido nunca quebra a leitura. Um teste Jest confere isso;
  - os consumidores ignoram campos que não conhecem;
  - o `apps/web` trata valor de motivo desconhecido como `UNKNOWN` genérico.
- **Mudança que quebra:**
  - inclui remover campo, tornar campo obrigatório, renomear, mudar tipo ou mudar o sentido de um valor;
  - não entra na `v1` sem decisão registrada do fundador;
  - quebra a CI pelo teste de contrato.
- O campo novo `change24h` é obrigatório na resposta, o que só soma para o cliente. A U2 ajusta e lista no resumo da Unit:
  - `apps/web/src/features/scanner/fixtures.ts`;
  - os testes do scanner que montam linhas (`ScannerScreen.test.tsx`, `cells.test.tsx`);
  - os testes de contrato do OpenAPI do job `contract`;
  - os testes do `ScannerController` na API.
- Nenhum contrato soma PAPER e REAL, e nenhum devolve dado de outra conta.

## Open questions

| Contract | Question | Blocks |
|---|---|---|
| C3 | Conferir na carga que 100 tokens no endereço (cerca de 5 KB) passam pelo balanceador e pelo proxy do Next.js sem corte. Se não passarem, a página pede em dois lotes de 50, sem mudar o contrato. | U2 |
| C1 | O nome final das métricas da passada fica para o desenho não funcional; não muda o contrato. | — |

## Assumptions & Open Questions

- [assumption] O código `TOKEN_NOT_FOUND` e os motivos novos de `UNKNOWN` são acréscimos ao contrato de hoje e não mudam nenhuma rota existente.
