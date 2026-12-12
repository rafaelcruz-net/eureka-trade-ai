# Entidades — U1 `u1-pnl-chart`

Base:
- `inception/domain-design/components.md` (PnlSnapshot, Bot, Account, LedgerEntry);
- `inception/contract-design/contract-summary.md` (C1, C5, C8);
- `inception/requirements-analysis/requirements.md` (FR1, NFR2, NFR13);
- `functional-design-questions.md`.

```yaml
entities:
  - name: PnlSnapshot
    owner: PaperPnlHistory
    description: Retrato do P&L PAPER de uma conta numa hora cheia UTC. Gravado uma vez e nunca mudado.
    attributes:
      - name: tenantId
        type: identifier
        required: true
        references: Account.tenantId
      - name: userId
        type: identifier
        required: true
        references: Account.accountId
        constraints: só o identificador interno; nenhum dado pessoal no retrato (NFR13)
      - name: hourStart
        type: instant (UTC)
        required: true
        constraints: início de uma hora cheia (minuto, segundo e fração iguais a zero)
      - name: status
        type: enum
        required: true
        allowed: [KNOWN, UNKNOWN]
      - name: amount
        type: decimal exato (US$)
        required: só quando status é KNOWN
        constraints: ausente quando status é UNKNOWN; nunca zero no lugar de UNKNOWN; sem ponto flutuante
      - name: unknownReason
        type: enum
        required: só quando status é UNKNOWN
        allowed: [PRICE_UNKNOWN]
      - name: recordedAt
        type: instant (UTC)
        required: true
        constraints: entre hourStart e hourStart + 15 min, pelo relógio injetável
    constraints:
      - unique: [tenantId, userId, hourStart]
      - status KNOWN exige amount e proíbe unknownReason; status UNKNOWN exige unknownReason e proíbe amount
      - imutável depois de gravado (sem atualização); só a limpeza de 31 dias apaga
    relationships:
      - to: Account
        cardinality: muitos retratos para uma conta
        direction: PnlSnapshot -> Account

  - name: PnlSeries
    owner: PaperPnlHistory
    description: Visão de leitura (não guardada) da série de um período, montada a partir dos retratos.
    attributes:
      - name: period
        type: enum
        required: true
        allowed: [1D, 7D, 30D]
      - name: bucket
        type: enum
        required: true
        allowed: [PT1H, PT4H]
      - name: currency
        type: enum
        required: true
        allowed: [USD]
      - name: firstSnapshotAt
        type: instant (UTC)
        required: false
        constraints: ausente quando a conta não tem retrato
      - name: hasPaperBot
        type: boolean
        required: true
      - name: points
        type: lista ordenada de SeriesPoint
        required: true
        constraints: 24 (1D), 168 (7D) ou 180 (30D) pontos, em ordem crescente de início
    relationships:
      - to: PnlSnapshot
        cardinality: uma série lê até 744 retratos de uma conta
        direction: PnlSeries -> PnlSnapshot

  - name: SeriesPoint
    owner: PaperPnlHistory
    description: Um balde da série.
    attributes:
      - name: at
        type: instant (UTC)
        required: true
      - name: status
        type: enum
        required: true
        allowed: [KNOWN, UNKNOWN]
      - name: amount
        type: decimal exato (US$)
        required: só quando KNOWN
      - name: unknownReason
        type: enum
        required: só quando UNKNOWN
        allowed: [PRICE_UNKNOWN, NOT_RECORDED, BEFORE_HISTORY]

  - name: AccountRef
    owner: Bots (via BotDirectory do pnl)
    description: Par de identificadores de uma conta com bot PAPER, devolvido pela consulta da tarefa de fundo (C8).
    attributes:
      - name: tenantId
        type: identifier
        required: true
      - name: userId
        type: identifier
        required: true
    constraints:
      - nunca traz dados do bot nem da pessoa

  - name: PassOutcome
    owner: ChartSeriesScheduler (shared.scheduling)
    description: Resultado de uma passada (C5), usado para métricas e log.
    attributes:
      - name: passName
        type: text
        required: true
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

- **`PnlSnapshot`** é a única entidade guardada que a U1 cria. Tem um retrato por conta e hora, imutável, sem dado pessoal, com `KNOWN` e valor exato ou `UNKNOWN` e motivo.
- **`PnlSeries` e `SeriesPoint`** são visões de leitura que a rota C1 entrega. Os motivos `NOT_RECORDED` e `BEFORE_HISTORY` nascem só na leitura.
- **`AccountRef`** é o que a consulta nova do `bots` devolve: só identificadores.
- **`PassOutcome`** é o resultado de cada passada, para as métricas.
- **Entidades de que a U1 depende, sem mudança de forma:** `Account` (identity), `Bot` (bots) e `LedgerEntry` (ledger).
