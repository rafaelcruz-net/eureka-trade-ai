# Resumo dos Contratos — Excluir bot e descoberta automática

Base: `inception/units-generation/unit-of-work.md` e `unit-of-work-dependency.md`, `inception/domain-design/components.md` e `decisions.md`, `inception/requirements-analysis/requirements.md` e `contract-design-questions.md` (Q1 a Q3).

Mecanismos (Q1): REST em `/api/v1` para os apps (`openapi-guest.yaml` e `openapi-admin.yaml`); interfaces Java públicas como contratos de esquema compartilhado entre módulos; nenhum evento novo. Instantes em UTC, valores monetários em decimal exato como texto, valores REAL em inteiros (lamports e unidades base) como texto.

## Contratos

| # | Provider Unit | Consumer | Mechanism | Owner |
|---|---|---|---|---|
| C1 | U1 (`bots`, `discovery`) | External: app web (`apps/web`) | REST, `openapi-guest.yaml` | U1 |
| C2 | U2 (`bots`, `pnl`) | External: app web | REST, `openapi-guest.yaml` | U2 |
| C3 | U3 (`bots`) | External: app web | REST, `openapi-guest.yaml` | U3 |
| C4 | U4 (`bots`, `realexecution`) | External: app web | REST, `openapi-guest.yaml` | U4 |
| C5 | U5 (`administration`) | External: app admin (`apps/admin`) | REST, `openapi-admin.yaml` | U5 |
| C6 | U1 (`discovery.api`) | U1 ciclo do `bots`; U5 `administration` | shared schema (interface Java) | U1 |
| C7 | U1 (`decision.api`) | U1 ciclo do `bots`; U3 | shared schema (interface Java) | U1 |
| C8 | U2 (`bots.api`) | U2 `pnl`; U4; U5 `administration` | shared schema (interface Java) | U2 |
| C9 | U4 (`realexecution.api`) | U4 `bots` | shared schema (interface Java) | U4 |
| C10 | U5 (`ledger.api`, `identity.api`) | U5 `administration` | shared schema (interface Java) | U5 |

## C1 — Descoberta e seleção (U1)

```yaml
openapi: 3.0.3
info: { title: guest — discovery (U1), version: v1-additive }
paths:
  /api/v1/discovery/default-filter:
    get:
      summary: Filtro padrão vigente
      responses:
        '200': { content: { application/json: { schema: { $ref: '#/components/schemas/DefaultFilter' } } } }
  /api/v1/bots:
    post:
      summary: Criar bot (selection.kind DISCOVERY aceita seleção vazia; bot REAL em descoberta recusado até U3)
      parameters: [ { name: Idempotency-Key, in: header, required: true, schema: { type: string } } ]
      requestBody: { content: { application/json: { schema: { $ref: '#/components/schemas/CreateBotRequest' } } } }
      responses:
        '201': { description: criado }
        '422': { description: 'BOT_SELECTION_INVALID | REAL_DISCOVERY_NOT_AVAILABLE' }
  /api/v1/bots/{botId}/selection:
    put:
      summary: Editar seleção (DISCOVERY, CUSTOM_RULES ou TOKENS)
      parameters:
        - { name: botId, in: path, required: true, schema: { type: string, format: uuid } }
        - { name: Idempotency-Key, in: header, required: true, schema: { type: string } }
      requestBody: { content: { application/json: { schema: { $ref: '#/components/schemas/Selection' } } } }
      responses:
        '200': { description: atualizado }
        '404': { description: BOT_NOT_FOUND }
        '409': { description: 'BOT_CONFLICT | BOT_STATE_FORBIDS_EDIT' }
  /api/v1/bots/{botId}/selection/last-cycle:
    get:
      summary: Filtro usado e tokens do último ciclo
      responses:
        '200': { content: { application/json: { schema: { $ref: '#/components/schemas/LastCycleSelection' } } } }
        '404': { description: BOT_NOT_FOUND }
components:
  schemas:
    DefaultFilter:
      type: object
      required: [version, rules]
      properties:
        version: { type: integer }
        rules: { type: array, items: { $ref: '#/components/schemas/FilterRule' } }
    FilterRule:
      type: object
      required: [field, operator, value]
      properties:
        field: { type: string, enum: [LIQUIDITY, VOLUME_24H, HOLDERS, AGE_MINUTES, RISK_SCORE] }
        operator: { type: string, enum: [GTE, LTE] }
        value: { type: string, description: decimal exato }
    Selection:
      type: object
      required: [kind]
      properties:
        kind: { type: string, enum: [DISCOVERY, CUSTOM_RULES, TOKENS] }
        rules: { type: array, maxItems: 5, items: { $ref: '#/components/schemas/FilterRule' } }
        mints: { type: array, maxItems: 10, items: { type: string } }
        realDiscoveryAccepted: { type: boolean, description: 'exigido em bot REAL com kind DISCOVERY (U3)' }
    CreateBotRequest:
      type: object
      description: corpo atual de criação, com selection no lugar de tokens/rules soltos (campos antigos continuam aceitos)
      properties:
        selection: { $ref: '#/components/schemas/Selection' }
    LastCycleSelection:
      type: object
      required: [filterKind, tokens]
      properties:
        filterKind: { type: string, enum: [DEFAULT, CUSTOM_RULES, TOKENS] }
        filterVersion: { type: integer, nullable: true }
        cycleAt: { type: string, format: date-time, nullable: true, description: null antes do primeiro ciclo }
        tokens:
          type: array
          maxItems: 10
          items:
            type: object
            properties:
              mint: { type: string }
              symbol: { type: string }
              fields: { type: object, description: 'cinco campos; cada um é { value, source, observedAt } ou { unknown: true, source }' }
```

## C2 — Exclusão, desfazer, leituras e encerrar PAPER (U2)

```yaml
openapi: 3.0.3
info: { title: guest — deletion (U2), version: v1-additive }
paths:
  /api/v1/bots/{botId}:
    delete:
      summary: Excluir bot (marca; apaga de verdade só o DRAFT sem limites e sem ordem)
      parameters:
        - { name: botId, in: path, required: true, schema: { type: string, format: uuid } }
        - { name: Idempotency-Key, in: header, required: true, schema: { type: string } }
        - { name: If-Match, in: header, required: false, schema: { type: string }, description: versão do bot vista pela tela }
      responses:
        '200': { content: { application/json: { schema: { $ref: '#/components/schemas/DeletionResult' } } } }
        '404': { description: 'BOT_NOT_FOUND (outra conta é auditada como TENANT_MISMATCH; rascunho já apagado não é)' }
        '409': { description: 'BOT_CONFLICT | BOT_DELETE_NOT_ALLOWED (estado ou posição aberta) | REAL_DELETE_NOT_AVAILABLE (até U4)' }
  /api/v1/bots/{botId}/deletion/undo:
    post:
      summary: Desfazer a exclusão dentro da janela
      parameters:
        - { name: botId, in: path, required: true, schema: { type: string, format: uuid } }
        - { name: Idempotency-Key, in: header, required: true, schema: { type: string } }
      responses:
        '200': { description: bot restaurado no estado anterior }
        '404': { description: BOT_NOT_FOUND }
        '409': { description: 'UNDO_WINDOW_EXPIRED | BOT_CONFLICT' }
  /api/v1/bots/{botId}/position-close-requests:
    post:
      summary: Encerrar posições de um bot parado (PAPER na U2; REAL na U4)
      parameters:
        - { name: botId, in: path, required: true, schema: { type: string, format: uuid } }
        - { name: Idempotency-Key, in: header, required: true, schema: { type: string } }
      responses:
        '202': { content: { application/json: { schema: { $ref: '#/components/schemas/CloseRequest' } } } }
        '404': { description: BOT_NOT_FOUND }
        '409': { description: 'CLOSE_REQUEST_ALREADY_OPEN | BOT_STATE_FORBIDS_CLOSE' }
  /api/v1/bots/{botId}/position-close-requests/{requestId}:
    get:
      summary: Situação do pedido, calculada das ordens
      responses:
        '200': { content: { application/json: { schema: { $ref: '#/components/schemas/CloseRequest' } } } }
components:
  schemas:
    DeletionResult:
      type: object
      required: [outcome]
      properties:
        outcome: { type: string, enum: [MARKED, HARD_DELETED] }
        undoDeadline: { type: string, format: date-time, nullable: true, description: null quando HARD_DELETED }
    CloseRequest:
      type: object
      properties:
        requestId: { type: string, format: uuid }
        status: { type: string, enum: [OPEN, COMPLETED, PARTIALLY_FAILED] }
        positions:
          type: array
          items:
            type: object
            properties:
              mint: { type: string }
              status: { type: string, enum: [CLOSING, CLOSED, FAILED, NO_ROUTE] }
              failureReason: { type: string, nullable: true }
```

Mudanças aditivas em rotas existentes (U2): `GET /api/v1/bots` não devolve bots excluídos e as contagens não os contam; `GET /api/v1/bots/{botId}` de bot excluído responde 404; as linhas por bot do P&L (`/api/v1/pnl/by-mode`, `/bots/{botId}/pnl/lines`) ganham `deletedAt` (opcional) e `linkable: false` no bot excluído.

## C3 — Descoberta no REAL (U3)

Sem rota nova. Em `POST /api/v1/bots` e `PUT /api/v1/bots/{botId}/selection`, um bot REAL com `kind: DISCOVERY` exige `realDiscoveryAccepted: true`; sem isso a API responde `422 REAL_DISCOVERY_ACCEPTANCE_REQUIRED`. A U3 troca a recusa `REAL_DISCOVERY_NOT_AVAILABLE` da U1 por esse aceite.

## C4 — Encerrar posições e excluir bot REAL (U4)

Sem rota nova: `POST /api/v1/bots/{botId}/position-close-requests` passa a aceitar bot REAL, e `DELETE /api/v1/bots/{botId}` deixa de responder `REAL_DELETE_NOT_AVAILABLE`. Códigos novos: `REAL_DISABLED` (flags do REAL desligadas: use o saque) e `CLOSE_REQUEST_ALREADY_OPEN`. O kill switch e a liberação não bloqueiam o encerramento.

## C5 — Administração (U5)

```yaml
openapi: 3.0.3
info: { title: admin — discovery (U5), version: v1-additive }
paths:
  /api/v1/admin/discovery/default-filter/versions:
    get:
      summary: Histórico de versões
      responses:
        '200': { description: lista de versões com autor e horário }
    post:
      summary: Criar versão nova (só ADMIN)
      parameters: [ { name: Idempotency-Key, in: header, required: true, schema: { type: string } } ]
      requestBody:
        content:
          application/json:
            schema:
              type: object
              required: [baseVersion, rules]
              properties:
                baseVersion: { type: integer }
                rules: { type: array, minItems: 5, maxItems: 5, items: { $ref: '#/components/schemas/FilterRule' } }
                confirmedAffected: { type: object, properties: { paper: { type: integer }, real: { type: integer } } }
      responses:
        '201': { description: versão criada }
        '403': { description: FORBIDDEN }
        '409': { description: 'FILTER_VERSION_CONFLICT | AFFECTED_COUNT_CHANGED (corpo traz a contagem nova)' }
        '422': { description: FILTER_BELOW_MINIMUM }
  /api/v1/admin/discovery/affected-bots:
    get:
      summary: Quantos bots PAPER e REAL usam o filtro padrão (sem excluídos)
      responses:
        '200': { description: '{ paper, real }' }
  /api/v1/admin/beta-goals:
    get:
      summary: Metas do beta (parcela em descoberta, tempo até o primeiro bot, primeira ordem no mesmo dia), em UTC
      responses:
        '200': { description: indicadores e limiares }
components:
  schemas:
    FilterRule:
      type: object
      properties:
        field: { type: string, enum: [LIQUIDITY, VOLUME_24H, HOLDERS, AGE_MINUTES, RISK_SCORE] }
        operator: { type: string, enum: [GTE, LTE] }
        value: { type: string }
```

## C6 a C10 — Interfaces entre módulos (shared schema)

```yaml
shared-schema:
  discovery.api.DefaultFilterQuery:            # C6, dono U1
    current(): DefaultFilterVersion            # versão vigente, imutável
  discovery.api.DefaultFilterCommands:         # C6, usado só pelo administration (U5)
    createVersion(baseVersion, rules, actor): DefaultFilterVersion   # recusa abaixo dos mínimos e conflito de versão
  decision.api.SelectionInput:                 # C7, dono U1
    fields: [selectionKind, rules, mints, defaultFilter, blockedMints, openPositions, market]
  decision.api.CycleSelectionReader:           # C7
    lastCycle(botId, tenantId): LastCycleSelection
  bots.api.BotOwnership:                       # C8, dono U2 (substitui pnl.api.BotDirectory.ownedByAnotherTenant)
    ownedByAnotherTenant(botId, tenantId): boolean   # só sim/não; chamadores restritos por ArchUnit
  bots.api.BotDirectory:                       # C8, já existente, implementado pelo bots
    entries(tenantId, mode): [BotEntry]        # BotEntry ganha deletedAt opcional
  bots.api.DiscoveryUsage:                     # C8, usado pelo administration (U5)
    countUsingDefaultFilter(): { paper, real } # nunca conta bots excluídos
    creationFacts(window): [ { botId, tenantId, selectionKind, createdAt } ]
  realexecution.api.PositionClose:             # C9, dono U4
    requestClose(tenantId, userId, botId, requestId, items[{ mint, plannedBaseUnits }]): void   # uma ordem por mint; chave = requestId + ':' + mint (U4 Functional Design; userId acrescentado na Code Generation)
    status(tenantId, botId, requestId): CloseRequestStatus
  realexecution.api.CloseQuantitySource:       # C9, dono U4, implementada no bots
    available(tenantId, userId, botId, mint): Available(baseUnits) | Unavailable   # posição REAL do bot, pela leitura pnl.api.RealBotHoldings
  # as posições REAL do bot no pedido e na exclusão vêm de pnl.api.RealBotHoldings, lida pelo bots (sem ciclo pnl/realexecution)
  ledger.api.PaperFirstOrder:                  # C10, dono U5
    firstOrderAt(botId): instant?
  identity.api.FirstLogin:                     # C10, dono U5
    firstLoginAt(tenantId): instant?
```

## Regras de propriedade

- A Unit dona de cada contrato (tabela acima) é a única que muda o spec; os testes de contrato do OpenAPI e o `check:api` dos dois apps protegem o REST.
- Só mudanças aditivas em `/api/v1`: campos novos são opcionais, clientes ignoram campos desconhecidos, valores novos de enum entram documentados. Uma quebra exige rota nova (Q2).
- Interfaces Java: métodos novos podem entrar; mudar a assinatura de um método existente exige atualizar todos os chamadores na mesma Unit, com a regra ArchUnit verde.
- Todo comando novo aceita `Idempotency-Key`, pelo mecanismo comum do `identity`; o cliente só repete operação idempotente (Q3).
- Erros em RFC 7807 com `code` estável e `correlationId`; erros de domínio são 4xx e auditados.

## Open questions

| Contract | Question | Blocks |
|---|---|---|
| C9 | Fonte exata das posições REAL por bot (`ledger` REAL por carteira e atribuição por custo) e o que o usuário faz com posição `NO_ROUTE` | U4 |
| C2 | Folga do servidor na janela de 10 s do desfazer | U2 |
| C1 | Valor exato do limite de risco da versão 1 (pontuação máxima da faixa MÉDIA dos pesos vigentes) | U1 |

## Sources

- `unit-of-work.md` e `unit-of-work-dependency.md` (Units e arestas).
- `components.md` e `decisions.md` (ADR-001 a ADR-007).
- `requirements.md` (FR1 a FR10, NFR9).
- `contract-design-questions.md` (Q1 a Q3).
- Rotas atuais em `apps/api/src/main/java/com/memetrade/bots/web/BotController.java`.

## Assumptions & Open Questions

- Os nomes de rota e de código de erro podem ser ajustados no Functional Design sem mudar a semântica. [assumption]
