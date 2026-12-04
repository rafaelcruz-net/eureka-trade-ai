# Entidades — U3 u3-real-discovery

Base: `inception/domain-design/components.md` (Bots, Decision, RiskControl), `inception/contract-design/contract-summary.md` (C1, C3), `inception/requirements-analysis/requirements.md` (FR1.5, FR2.1 a FR2.5, FR5), `inception/user-stories/stories.md` (US4.1, US4.2), `inception/refined-mockups/mockups.md` (M3, M10) e `functional-design-questions.md` (Q1 a Q4).

```yaml
entities:
  - name: RealDiscoveryAcceptance
    owner: Bots
    description: O aceite de que um bot REAL em descoberta escolhe sozinho os tokens que compra com o SOL da pessoa (FR5). Um registro por gravação aceita (Q2); os registros nunca mudam.
    attributes:
      - { name: acceptanceId, type: uuid, required: true, unique: true, constraints: "chave" }
      - { name: botId, type: uuid, required: true, references: Bot, constraints: "bot REAL" }
      - { name: tenantId, type: uuid, required: true, constraints: "o mesmo tenant do bot, vindo do contexto de autenticação; toda leitura filtra por ele" }
      - { name: userId, type: uuid, required: true, constraints: "a pessoa que aceitou, do contexto de autenticação" }
      - { name: acceptedAt, type: instant, required: true, constraints: "UTC; relógio injetável" }
      - { name: origin, type: enum, required: true, allowed: [WIZARD_VALIDATE, EDIT_SELECTION], constraints: "WIZARD_VALIDATE: a confirmação do assistente (PUT /draft, etapa 3); EDIT_SELECTION: PUT /selection" }
    constraints:
      - "só existe para bot com market = REAL e seleção DISCOVERY no momento da gravação"
      - "gravado na mesma transação da validação do rascunho ou da edição da seleção; uma recusa ou um rollback não deixa registro"
      - "append-only: nunca é alterado; sai só pela cascata do apagamento de verdade do bot (U2 BR1.3)"
      - "a repetição da mesma requisição com a mesma Idempotency-Key não cria um segundo registro"
      - "não guarda o texto do aviso nem dado pessoal além dos ids"
    relationships:
      - { to: Bot, cardinality: "0..N:1", direction: "RealDiscoveryAcceptance -> Bot" }

  - name: Bot
    owner: Bots
    description: O bot existente, sem mudança de forma. A seleção DISCOVERY passa a valer também para market = REAL; um rascunho REAL pode guardá-la, mas só é validado e ativado com o aceite.
    attributes:
      - { name: botId, type: uuid, required: true, unique: true }
      - { name: tenantId, type: uuid, required: true }
      - { name: market, type: enum, required: true, allowed: [PAPER, REAL] }
      - { name: selectionKind, type: enum, required: true, allowed: [DISCOVERY, CUSTOM_RULES, TOKENS] }
      - { name: state, type: enum, required: true, allowed: [DRAFT, VALIDATED, ACTIVE, PAUSED, CLOSING_PENDING, STOPPED], constraints: "a máquina de estados não muda" }
      - { name: version, type: integer, required: true, constraints: "cresce a cada gravação do bot; gravar só um aceite, sem mudar a seleção, não muda a versão (BR1.4)" }
    constraints:
      - "um bot REAL com selectionKind = DISCOVERY fora de DRAFT tem pelo menos um RealDiscoveryAcceptance"
    relationships:
      - { to: RealDiscoveryAcceptance, cardinality: "1:0..N" }

  - name: DraftInput
    owner: Bots
    description: O corpo de PUT /api/v1/bots/{botId}/draft (existente), com o campo novo da U3, lido só na etapa 3 (validação).
    attributes:
      - { name: step, type: integer, required: true, min: 1, max: 4 }
      - { name: realDiscoveryAccepted, type: boolean, required: false, default: false, constraints: "exigido true na etapa 3 de rascunho REAL com seleção DISCOVERY; ignorado nas demais etapas e casos" }
    relationships: []

  - name: SelectionRequest
    owner: Bots
    description: O corpo de PUT /api/v1/bots/{botId}/selection (contrato C1), com o campo novo da U3.
    attributes:
      - { name: kind, type: enum, required: false, allowed: [DISCOVERY, CUSTOM_RULES, TOKENS], constraints: "ausente: derivado de tokens e regras, como na U1" }
      - { name: rules, type: list, required: false, max: 5 }
      - { name: mints, type: list, required: false, max: 10 }
      - { name: realDiscoveryAccepted, type: boolean, required: false, default: false, constraints: "exigido true em bot REAL com kind DISCOVERY; ignorado nos demais casos" }
    relationships: []

  - name: BlockedToken
    owner: RiskControl
    description: Token na lista de bloqueio do REAL (existente, sem mudança). A lista é global; o ciclo de um bot REAL em descoberta passa a lê-la antes da transação.
    attributes:
      - { name: chain, type: string, required: true }
      - { name: mint, type: string, required: true }
    constraints:
      - "a U3 só lê a lista e só usa chain e mint; reason e blockedBy nunca saem do riskcontrol pela U3 nem vão a log"
      - "bloquear e desbloquear continuam no administration"
    relationships: []

  - name: SelectionSnapshot
    owner: Bots
    description: A leitura da seleção antes da transação do ciclo (U1, PD-2). Num bot REAL em descoberta inclui a lista de bloqueio já aplicada aos candidatos.
    attributes:
      - { name: status, type: enum, required: true, allowed: [READ, FILTER_UNAVAILABLE, BLOCKLIST_UNAVAILABLE, LISTING_UNAVAILABLE], constraints: "BLOCKLIST_UNAVAILABLE é novo na U3 (Q3); SELECTION_CHANGED continua sendo dado depois, pelo ciclo" }
      - { name: candidates, type: list, required: true, max: 11, constraints: "num bot REAL em descoberta, sem nenhum mint bloqueado; o corte de 11 vem depois da exclusão (Q1)" }
      - { name: blockedRemoved, type: integer, required: true, min: 0, default: 0, constraints: "quantos tokens que passavam nas regras do filtro estão bloqueados; 0 fora do REAL em descoberta" }
    relationships: []

  - name: CycleSelectionRecord
    owner: Decision
    description: O registro da seleção de cada ciclo (U1, expurgo de 30 dias; `CycleSelectionHistory.NewRecord`), com os campos novos da U3.
    attributes:
      - { name: status, type: enum, required: true, allowed: [READ, FILTER_UNAVAILABLE, BLOCKLIST_UNAVAILABLE, LISTING_UNAVAILABLE, SELECTION_CHANGED], constraints: "BLOCKLIST_UNAVAILABLE é gravado como LISTING_UNAVAILABLE com unavailable_detail = BLOCKLIST, para a imagem anterior continuar lendo" }
      - { name: blockedRemoved, type: integer, required: true, min: 0, default: 0, constraints: "guardado para o log e o suporte; nunca aparece na tela do bot (Q4); registros de antes da U3 ficam com 0" }
    relationships: []
```

## Resumo

- **RealDiscoveryAcceptance** é a única entidade nova. Cada gravação aceita que deixa um bot REAL em descoberta cria um registro, e nenhum registro muda depois (Q2). O aceite nasce na confirmação do assistente (etapa 3 do rascunho) ou na edição da seleção.
- **Bot** não muda de forma. A invariante nova é que um bot REAL em descoberta fora de `DRAFT` sempre tem um aceite.
- **DraftInput** e **SelectionRequest** ganham `realDiscoveryAccepted`.
- **BlockedToken** continua no `riskcontrol`. A U3 só lê o `chain` e o `mint`.
- **SelectionSnapshot** e **CycleSelectionRecord** ganham o estado `BLOCKLIST_UNAVAILABLE` (Q3) e a contagem `blockedRemoved` (Q4).
