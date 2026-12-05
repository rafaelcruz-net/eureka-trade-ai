# Entidades — U5 u5-admin-filter

Base: `inception/units-generation/unit-of-work.md` (U5), `inception/units-generation/unit-of-work-story-map.md` (US5.1 a US5.4), `inception/user-stories/stories.md` (AC5.1.1 a AC5.4.2), `inception/requirements-analysis/requirements.md` (FR3.2 a FR3.5, FR10, NFR2, NFR5, NFR11), `inception/domain-design/components.md` e `decisions.md` (ADR-005, ADR-007), `inception/contract-design/contract-summary.md` (C5, C6, C8, C10) e `functional-design-questions.md` (Q1 a Q5).

```yaml
entities:
  - name: DefaultFilterVersion
    owner: Discovery
    description: Versão imutável do filtro padrão (já criada pela U1, com a versão 1). A U5 acrescenta a criação de versão nova pelo administrador e a leitura do histórico; nenhuma coluna muda.
    attributes:
      - { name: version, type: integer, required: true, unique: true, min: 1, constraints: "a nova é sempre a vigente + 1 (BR1.5)" }
      - { name: liquidityMin, type: decimal, required: true, min: 10000, constraints: "US$, decimal exato; >= 10000 numa versão criada pela U5 (BR1.3)" }
      - { name: volume24hMin, type: decimal, required: true, min: 10000, constraints: "US$, decimal exato (BR1.3)" }
      - { name: holdersMin, type: integer, required: true, min: 50 }
      - { name: ageMinutesMin, type: integer, required: true, min: 10 }
      - { name: riskScoreMax, type: integer, required: true, min: 0, max: 100, constraints: "nunca acima do limite da faixa MÉDIA dos pesos ativos na criação (BR1.3); guardado como número (BR1.4)" }
      - { name: riskWeightSetVersion, type: integer, required: true, references: RiskWeightSet.version, constraints: "versão dos pesos ativos no momento da criação (BR1.4)" }
      - { name: createdBy, type: string, required: true, constraints: "id do usuário ADMIN que criou; 'migration' só na versão 1" }
      - { name: createdAt, type: instant, required: true, constraints: "UTC, relógio injetável" }
    constraints:
      - append-only; nenhuma versão é alterada nem apagada (BR1.7)
      - "os mínimos da U5 valem só para versões novas: a versão 1 já está acima de todos"
    relationships:
      - { to: RiskWeightSet, cardinality: "N:1", direction: "cada versão cita a versão de pesos de onde o limite de risco veio" }

  - name: DefaultFilterDraft
    owner: Discovery
    description: O que o administrador envia para criar uma versão nova. Não é guardado; vira versão ou recusa.
    attributes:
      - { name: baseVersion, type: integer, required: true, constraints: "a versão que a tela mostrava como vigente (BR1.5)" }
      - { name: rules, type: list, required: true, constraints: "exatamente cinco, uma por campo, LIQUIDITY/VOLUME_24H/HOLDERS/AGE_MINUTES com GTE e RISK_SCORE com LTE (BR1.2)" }
      - { name: confirmedAffected, type: AffectedBotCount, required: false, constraints: "obrigatório quando a mudança afrouxa (BR2.3)" }
      - { name: idempotencyKey, type: string, required: true, constraints: "Idempotency-Key, pelo mecanismo comum do identity (BR1.8)" }

  - name: AffectedBotCount
    owner: Administration
    description: Quantos bots usam o filtro padrão, separados por modo. Valor calculado, nunca guardado e nunca somado entre os modos (NFR2).
    attributes:
      - { name: paper, type: integer, required: true, min: 0 }
      - { name: real, type: integer, required: true, min: 0 }
    constraints:
      - conta bots com seleção DISCOVERY em qualquer estado, sem os excluídos (BR2.2)
      - não existe total geral

  - name: RiskBandLimit
    owner: RiskAssessment
    description: Leitura nova da U5 no riskassessment.api — a versão de pesos ativa e o limite superior da sua faixa MÉDIA.
    attributes:
      - { name: weightSetVersion, type: integer, required: true }
      - { name: mediumMax, type: integer, required: true, min: 0, max: 100 }

  - name: BotCreationFact
    owner: Bots
    description: Modo de seleção do bot na criação (já criado pela U1, tabela bot_creation_fact). A U5 só lê, pela porta bots.api.DiscoveryUsage.creationFacts.
    attributes:
      - { name: botId, type: uuid, required: true, unique: true, references: Bot.botId }
      - { name: tenantId, type: uuid, required: true }
      - { name: market, type: enum, required: true, allowed: [PAPER, REAL], constraints: "lido do bot na mesma consulta" }
      - { name: selectionKindAtCreation, type: enum, required: true, allowed: [DISCOVERY, CUSTOM_RULES, TOKENS] }
      - { name: createdAt, type: instant, required: true }
    constraints:
      - some em cascata quando um rascunho que nunca operou é apagado de verdade; por isso esse rascunho não entra nas metas (BR4.6)
      - continua existindo para o bot marcado como excluído

  - name: GuestFirstLogin
    owner: Identity
    description: Primeiro login de cada conta de convidado, lido pela porta nova identity.api.FirstLogin a partir de app_user.created_at do usuário BETA_USER, que nasce no primeiro login assinado (Q1). Sem tabela nova.
    attributes:
      - { name: tenantId, type: uuid, required: true, unique: true }
      - { name: firstLoginAt, type: instant, required: true }
    constraints:
      - só contas com usuário BETA_USER; a conta ADMIN do fundador fica fora

  - name: PaperFirstOrder
    owner: Ledger
    description: Horário da primeira ordem PAPER de um bot, lido pela porta nova ledger.api.PaperFirstOrder a partir das ordens PAPER existentes. Sem tabela nova.
    attributes:
      - { name: botId, type: uuid, required: true }
      - { name: firstOrderAt, type: instant, required: false, constraints: "ausente quando o bot nunca operou" }

  - name: BetaGoalsReport
    owner: Administration
    description: Resultado da consulta das metas do beta. Calculado a cada consulta, nunca guardado.
    attributes:
      - { name: windowStart, type: instant, required: false, constraints: "primeiro login do primeiro convidado; ausente sem convidado (BR4.1)" }
      - { name: windowEnd, type: instant, required: false, constraints: "windowStart + 30 dias" }
      - { name: discoveryShare, type: GoalIndicator, required: true }
      - { name: firstBotWithinFiveMinutes, type: GoalIndicator, required: true }
      - { name: firstOrderWithin24h, type: GoalIndicator, required: true }
      - { name: guests, type: list, required: true, constraints: "uma GuestGoalRow por convidado com primeiro login na janela" }
      - { name: computedAt, type: instant, required: true }

  - name: GoalIndicator
    owner: Administration
    description: Um indicador da meta, com numerador, denominador e limite.
    attributes:
      - { name: numerator, type: integer, required: true, min: 0 }
      - { name: denominator, type: integer, required: true, min: 0 }
      - { name: share, type: decimal, required: false, constraints: "numerator / denominator em decimal exato, 4 casas, arredondamento HALF_EVEN; ausente com denominador zero" }
      - { name: threshold, type: decimal, required: false, constraints: "0.5 só na parcela em descoberta (meta de pelo menos 50%); os requisitos não fixam parcela mínima para os outros dois, cuja meta é por convidado e por bot (BR4.3, BR4.4)" }
      - { name: status, type: enum, required: true, allowed: [MET, NOT_MET, NO_DATA, NO_THRESHOLD] }
      - { name: pending, type: integer, required: false, min: 0, constraints: "só no indicador de 24 horas: bots criados há menos de 24 horas e sem ordem (BR4.4)" }

  - name: GuestGoalRow
    owner: Administration
    description: Uma linha por convidado na consulta das metas.
    attributes:
      - { name: accountRef, type: string, required: true, constraints: "8 primeiros caracteres do tenantId; nunca o endereço da carteira (BR4.5)" }
      - { name: firstLoginAt, type: instant, required: true }
      - { name: firstBotAt, type: instant, required: false }
      - { name: minutesToFirstBot, type: integer, required: false, min: 0, constraints: "minutos inteiros, truncados" }
      - { name: firstBotSelectionKind, type: enum, required: false, allowed: [DISCOVERY, CUSTOM_RULES, TOKENS] }
      - { name: firstDiscoveryBotTradedWithin24h, type: enum, required: true, allowed: [YES, NO, PENDING, NOT_APPLICABLE] }

  - name: SourceSample
    owner: MarketData
    description: Amostra gravada da listagem da CoinGecko (arquivo de teste), gravada uma vez pelo fundador com a chave dele (Q5). Só dados públicos de mercado.
    attributes:
      - { name: recordedAt, type: instant, required: true }
      - { name: tokens, type: list, required: true, min: 1, constraints: "a resposta da fonte como veio, para o leitor da CoinGecko" }
    constraints:
      - nenhum endereço de carteira de pessoa, nenhuma chave e nenhum dado pessoal
```

## Resumo

- **DefaultFilterVersion** continua sendo a única tabela nova do filtro, criada pela U1. A U5 só acrescenta versões, sempre a vigente + 1, nunca muda uma antiga.
- **DefaultFilterDraft** e **AffectedBotCount** são o pedido do administrador e a contagem de bots afetados; nenhum dos dois é guardado.
- **RiskBandLimit**, **GuestFirstLogin** e **PaperFirstOrder** são leituras novas em módulos existentes (`riskassessment`, `identity`, `ledger`), sem tabela nova.
- **BotCreationFact** já existe (U1) e é a base das metas.
- **BetaGoalsReport**, **GoalIndicator** e **GuestGoalRow** formam a resposta da consulta das metas, calculada a cada consulta.
- **SourceSample** é um arquivo de teste com a amostra da CoinGecko.
- A U5 não cria tabela nem coluna; não há migração.
