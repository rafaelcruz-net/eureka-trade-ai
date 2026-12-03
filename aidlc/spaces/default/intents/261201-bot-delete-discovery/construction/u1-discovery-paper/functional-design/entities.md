# Entidades — U1 u1-discovery-paper

Base: `inception/domain-design/components.md`, `inception/contract-design/contract-summary.md` (C1, C6, C7), `inception/requirements-analysis/requirements.md` (FR1 a FR4) e `functional-design-questions.md` (Q1 a Q5).

```yaml
entities:
  - name: DefaultFilterVersion
    owner: Discovery
    description: Versão imutável do filtro padrão da descoberta automática.
    attributes:
      - { name: version, type: integer, required: true, unique: true, min: 1 }
      - { name: liquidityMin, type: decimal, required: true, min: 0, constraints: "US$, decimal exato" }
      - { name: volume24hMin, type: decimal, required: true, min: 0, constraints: "US$, decimal exato" }
      - { name: holdersMin, type: integer, required: true, min: 0 }
      - { name: ageMinutesMin, type: integer, required: true, min: 0 }
      - { name: riskScoreMax, type: integer, required: true, min: 0, max: 100, constraints: "copiado do limite da faixa MÉDIA dos pesos vigentes na criação" }
      - { name: riskWeightSetVersion, type: integer, required: true }
      - { name: createdBy, type: text, required: true }
      - { name: createdAt, type: instant, required: true, constraints: "UTC" }
    constraints:
      - "a versão 1 nasce com liquidez 50000, volume 100000, holders 200, idade 60 e risco 69 (pesos versão 1)"
      - "uma versão nunca é alterada nem apagada"
    relationships: []

  - name: BotSelection
    owner: Bots
    description: Como o bot escolhe tokens; parte do bot.
    attributes:
      - { name: botId, type: uuid, required: true, references: Bot }
      - { name: kind, type: enum, required: true, allowed: [DISCOVERY, CUSTOM_RULES, TOKENS] }
      - { name: rules, type: list<SelectionRule>, required: false, max: 5, constraints: "com CUSTOM_RULES, ou com TOKENS como complemento (comportamento atual); uma regra por campo nas gravações novas" }
      - { name: mints, type: list<text>, required: false, max: 10, constraints: "só com TOKENS; sem repetição" }
    constraints:
      - "DISCOVERY não tem regras nem mints"
      - "TOKENS tem pelo menos um mint e pode ter regras de complemento; CUSTOM_RULES tem pelo menos uma regra e nenhum mint"
      - "bots existentes recebem kind derivado (BR4.4), sem descartar regras"
    relationships:
      - { to: Bot, cardinality: "1:1" }

  - name: SelectionRule
    owner: Decision
    description: Uma regra do filtro sobre um campo do scanner (existente).
    attributes:
      - { name: field, type: enum, required: true, allowed: [LIQUIDITY, VOLUME_24H, HOLDERS, AGE_MINUTES, RISK_SCORE] }
      - { name: operator, type: enum, required: true, allowed: [GTE, LTE] }
      - { name: value, type: decimal, required: true, min: 0 }
    relationships: []

  - name: BotCreationFact
    owner: Bots
    description: Modo de seleção do bot no momento da criação, para as metas do beta.
    attributes:
      - { name: botId, type: uuid, required: true, unique: true, references: Bot }
      - { name: tenantId, type: uuid, required: true }
      - { name: selectionKindAtCreation, type: enum, required: true, allowed: [DISCOVERY, CUSTOM_RULES, TOKENS] }
      - { name: createdAt, type: instant, required: true, constraints: "UTC; instante da criação do bot, não da validação" }
    constraints:
      - "vive enquanto a conta existir; apagado pela exclusão de conta"
    relationships:
      - { to: Bot, cardinality: "1:1" }

  - name: CycleSelectionRecord
    owner: Decision
    description: O que a seleção de um ciclo usou e escolheu.
    attributes:
      - { name: recordId, type: uuid, required: true, unique: true }
      - { name: botId, type: uuid, required: true, references: Bot }
      - { name: tenantId, type: uuid, required: true }
      - { name: cycleAt, type: instant, required: true, constraints: "UTC" }
      - { name: filterKind, type: enum, required: true, allowed: [DEFAULT, CUSTOM_RULES, TOKENS] }
      - { name: filterVersion, type: integer, required: false, constraints: "presente só com DEFAULT" }
      - { name: riskScoreMax, type: integer, required: false }
      - { name: selected, type: "list<SelectedToken>", required: true, max: 10 }
      - { name: openPositionMints, type: list<text>, required: true, constraints: "posições avaliadas só para saída" }
    constraints:
      - "expurgado 30 dias depois de cycleAt (regra de retenção CYCLE_SELECTION_RECORDS); apagado pela exclusão de conta"
    relationships:
      - { to: Bot, cardinality: "N:1" }
      - { to: DefaultFilterVersion, cardinality: "N:0..1" }

  - name: SelectedToken
    owner: Decision
    description: Um token escolhido no ciclo, com os cinco campos observados.
    attributes:
      - { name: mint, type: text, required: true }
      - { name: symbol, type: text, required: false }
      - { name: fields, type: "map<field, ObservedValue>", required: true, constraints: "cinco campos; nunca unknown num token escolhido em descoberta" }
    relationships: []
```

## Resumo

- `DefaultFilterVersion` (módulo `discovery`) guarda as versões do filtro; a versão 1 tem risco até 69.
- `BotSelection` (módulo `bots`) passa a ter `kind`; `DISCOVERY` não tem regras nem mints.
- `BotCreationFact` guarda o modo de seleção na criação para medir as metas.
- `CycleSelectionRecord` e `SelectedToken` (módulo `decision`) registram cada ciclo por 30 dias.

## Assumptions & Open Questions

None.
