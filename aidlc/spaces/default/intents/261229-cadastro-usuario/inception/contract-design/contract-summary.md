# Resumo dos contratos: cadastro do usuário

## Sources

- `unit-of-work.md`, `unit-of-work-dependency.md`, `components.md`, `decisions.md`, `requirements.md` e `interaction-spec.md`.
- Contratos de hoje: `apps/api/openapi/openapi-guest.yaml`, `openapi-admin.yaml` e `tenancy/route-registry.yml`.
- Respostas: `contract-design-questions.md`, Q1 a Q6.

## Contratos

| # | Provider Unit | Consumer | Mechanism | Owner |
|---|---|---|---|---|
| C1 | U1 | External: navegador do convidado | REST, `openapi-guest.yaml`: entrada por convite | U1 |
| C2 | U4 | U5, U7; External: navegador do convidado | REST, `openapi-guest.yaml`: situação e completar o cadastro | U4 |
| C3 | U6 | External: navegador do convidado | REST, `openapi-guest.yaml`: ver e mudar o cadastro | U6 |
| C4 | U4 | U5, U7 | Lista de rotas liberadas e leitura de posições | U4; a U7 acrescenta a lista da conta bloqueada |
| C5 | U2 | External: navegador do admin | REST, `openapi-admin.yaml`: convite com e-mail | U2 |
| C6 | U6, U7 | External: navegador do admin | REST, `openapi-admin.yaml`: usuários | U6 (lista e correção); U7 (bloqueio) |
| C7 | U1 | U2 | Interface Java: emissão de convite e e-mail normalizado | U1 |
| C8 | U1 | U4, U6 | Interface Java: gravar, mudar, apagar e copiar o cadastro | U1; a U6 acrescenta a mudança |
| C9 | U4 | U7; módulos `riskcontrol`, `realexecution` e `bots` | Interface Java: situação da conta | U4; a U7 acrescenta o bloqueio |
| C10 | U7 (módulo `bots`) | U7 (módulo `administration`) | Interface Java: pausar os bots de uma conta | U7 |
| C11 | U1 | U3, U4 | Configuração, chaves e métricas | U1 |
| C12 | U1, U4, U6, U7 | Todas | Tabelas, exclusão e prazos | Quem cria a tabela |
| C13 | U1, U4, U6, U7 | Trilha de auditoria | Eventos | Quem emite |

Toda aresta do grafo de Units tem contrato: U2→U1 (C7), U3→U1 (C11, C12), U3→U2 (C12), U4→U1 (C8, C11), U5→U4 (C2, C4), U6→U3 (C12), U6→U4 (C9), U7→U5 (C4, o modo só saídas do app) e U7→U6 (C6).

## Regras comuns das rotas

- Erro no formato `Problem` de hoje. O erro de campo leva o nome do campo e como corrigir, nunca o valor.
- Toda escrita exige `Idempotency-Key`. A resposta guardada nunca leva dado do cadastro nem e-mail; a marca do corpo é calculada com chave nas rotas marcadas com **[chave]**.
- `Cache-Control: no-store` em todas. Nenhum dado pessoal no endereço.
- Tenant e pessoa vêm só do token. Nas rotas do convidado não existe parâmetro de conta.
- Rotas do cadastro com ele desligado respondem `404 NOT_FOUND`, sem ler o corpo.
- Limite de tentativas do cadastro, com `429 RATE_LIMITED` e `Retry-After`: 5 por hora por conta em `POST` e `PUT /api/v1/registration`, somadas; 5 por hora por convite na criação da conta (`verify` com `inviteCode`); e 10 por minuto por IP em todas elas. Conta a tentativa que chega à conferência do CPF, aceita ou recusada; um campo mal preenchido não conta. O limite nunca alcança o saque nem as outras saídas.
- `503 SERVICE_UNAVAILABLE`: o app oferece "Tentar de novo"; nada é repetido sozinho.

Códigos de erro novos:

| Código | HTTP | Quando | Onde |
|---|---|---|---|
| `UNDERAGE` | 422 | Menos de 18 anos no dia, em São Paulo | C1, C2, C6 |
| `INVITE_EMAIL_MISMATCH` | 422 | E-mail diferente do convite; não diz qual é o certo | C1 |
| `REGISTRATION_NOT_ACCEPTED` | 409 | CPF em outra conta. Texto neutro; o motivo fica na auditoria | C1, C2, C3 |
| `CPF_ALREADY_REGISTERED` | 409 | O mesmo caso, visto pelo admin | C6 |
| `REGISTRATION_CHANGED` | 409 | A versão enviada não é mais a atual | C3, C6 |
| `REGISTRATION_ALREADY_COMPLETE` | 409 | Completar um cadastro que já existe | C2 |
| `REGISTRATION_REQUIRED` | 403 | Rota fechada com o cadastro pendente | trava |
| `REGISTRATION_REFUSED` | 403 | Rota fechada com o cadastro recusado | trava |
| `ACCOUNT_BLOCKED` | 403 | Rota fechada com a conta bloqueada | trava |
| `ADMIN_ACCOUNT_NOT_BLOCKABLE` | 409 | Bloquear uma conta de administrador | C6 |

Campos inválidos usam o `VALIDATION_FAILED` de hoje, com `422`; corpo fora do formato, com `400`.

## C1. Entrada por convite

A situação do convite ganha um valor e um campo. A conferência antes da assinatura é nova. A criação da conta repete todas as conferências. **[chave]** na criação.

```yaml
openapi: 3.1.0
paths:
  /api/v1/invites/{code}:
    get:
      operationId: lookupInvite
      responses:
        "200":
          description: Como hoje, com registrationRequired e o valor EMAIL_MISSING; nunca mostra o e-mail do convite
          content:
            application/json:
              schema: { $ref: "#/components/schemas/InviteLookupAddition" }
  /api/v1/invites/{code}/registration-check:
    post:
      operationId: checkRegistration
      summary: Confere e não grava nada; o CPF é conferido só pelos dígitos
      parameters:
        - { in: path, name: code, required: true, schema: { type: string } }
        - { in: header, name: Idempotency-Key, required: true, schema: { type: string, format: uuid } }
      requestBody:
        required: true
        content:
          application/json:
            schema: { $ref: "#/components/schemas/RegistrationInput" }
      responses:
        "204": { description: Pode seguir para os aceites; a chave é exigida e nunca guardada }
        "400": { description: VALIDATION_FAILED; corpo fora do formato }
        "404": { description: INVITE_NOT_FOUND, ou cadastro desligado }
        "422": { description: "VALIDATION_FAILED, UNDERAGE, INVITE_EMAIL_MISMATCH ou INVITE_INVALID (convite usado, vencido, revogado ou sem e-mail)" }
        "429": { description: "RATE_LIMITED com Retry-After: 10 por minuto por IP" }
        "503": { description: SERVICE_UNAVAILABLE }
  /api/v1/auth/verify:
    post:
      operationId: verifyLogin
      summary: Como hoje; com inviteCode e o cadastro ligado, registration é obrigatório
      requestBody:
        required: true
        content:
          application/json:
            schema: { $ref: "#/components/schemas/VerifyRequestAddition" }
      responses:
        "200": { description: GuestSession, como hoje }
        "409": { description: "WALLET_ALREADY_LINKED, como hoje, ou REGISTRATION_NOT_ACCEPTED" }
        "422": { description: "Os de hoje, mais VALIDATION_FAILED, UNDERAGE e INVITE_EMAIL_MISMATCH; nada é gravado e o convite continua aberto" }
        "429": { description: "RATE_LIMITED com Retry-After, só com inviteCode: 10 por minuto por IP e 5 por hora por convite" }
components:
  schemas:
    InviteLookupAddition:
      type: object
      description: Só o que muda em InviteLookup
      required: [status, registrationRequired]
      properties:
        status: { type: string, enum: [PENDING, USED, EXPIRED, REVOKED, EMAIL_MISSING] }
        registrationRequired: { type: boolean, description: Verdadeiro com o cadastro ligado }
    VerifyRequestAddition:
      type: object
      description: Só o que muda em VerifyRequest
      properties:
        registration: { $ref: "#/components/schemas/RegistrationInput" }
    RegistrationInput:
      type: object
      additionalProperties: false
      required: [fullName, email, country, birthDate]
      properties:
        fullName: { type: string, maxLength: 120 }
        email: { type: string, maxLength: 254 }
        country: { type: string, pattern: "^[A-Z]{2}$", description: ISO 3166-1 alfa-2 }
        birthDate: { type: string, format: date }
        cpf:
          type: string
          maxLength: 14
          description: Com ou sem pontuação. Obrigatório com country BR; recusado com outro país
```

- Com o cadastro desligado, `registration` enviado é recusado com `400`, porque nada pode ser recebido. `registrationRequired` vem falso.
- Quem entra sem `inviteCode` (conta que já existe) não manda `registration`.
- A versão anterior do app não manda `registration`. Por isso a chave só é ligada depois de o app novo estar no ar.
- `reason` do `INVITE_INVALID`, na conferência e na criação: `EXPIRED`, `REVOKED`, `USED`, `TENANT_INACTIVE` e o novo `EMAIL_MISSING`.
- Nome do campo nos erros: na conferência e em C2, C3, C5 e C6, o nome simples (`email`, `cpf`); em `verify`, com o prefixo (`registration.email`). O app volta ao formulário quando o campo começa por `registration.` ou o código é `UNDERAGE` ou `INVITE_EMAIL_MISMATCH`.
- A recusa por CPF repetido só aparece na criação, depois da assinatura: antes dela, a resposta diria a um estranho quem tem conta.
- A auditoria de uma recusa leva só o código do motivo.

## C2. Situação da conta e completar o cadastro

As duas rotas ficam depois da trava do novo aceite.

```yaml
openapi: 3.1.0
paths:
  /api/v1/account-standing:
    get:
      operationId: getAccountStanding
      summary: Liberada em qualquer situação; funciona com o cadastro desligado
      responses:
        "200":
          content:
            application/json:
              schema: { $ref: "#/components/schemas/AccountStanding" }
        "403": { description: TERMS_REACCEPTANCE_REQUIRED }
        "503": { description: SERVICE_UNAVAILABLE; o app mantém o saque à vista }
  /api/v1/registration:
    post:
      operationId: completeRegistration
      summary: Completa o cadastro de quem já tem conta
      parameters:
        - { in: header, name: Idempotency-Key, required: true, schema: { type: string, format: uuid } }
      requestBody:
        required: true
        content:
          application/json:
            schema: { $ref: "#/components/schemas/RegistrationInput" }
      responses:
        "204": { description: Gravado; a marca de recusa some }
        "403": { description: "TERMS_REACCEPTANCE_REQUIRED ou ACCOUNT_BLOCKED" }
        "404": { description: Cadastro desligado }
        "409": { description: "REGISTRATION_NOT_ACCEPTED (a conta fica recusada) ou REGISTRATION_ALREADY_COMPLETE" }
        "422": { description: "VALIDATION_FAILED (nada muda) ou UNDERAGE (a conta fica recusada)" }
        "429": { description: "RATE_LIMITED com Retry-After: 5 por hora por conta e 10 por minuto por IP; a situação não muda" }
        "503": { description: SERVICE_UNAVAILABLE }
components:
  schemas:
    AccountStanding:
      type: object
      additionalProperties: false
      required: [state, refusalReason]
      properties:
        state: { type: string, enum: [ACTIVE, REGISTRATION_PENDING, REGISTRATION_REFUSED, BLOCKED] }
        refusalReason:
          type: [string, "null"]
          enum: [UNDERAGE, NOT_ACCEPTED, null]
          description: NOT_ACCEPTED é o texto neutro; o motivo de um bloqueio nunca vem
```

- `RegistrationInput` é o de C1. Aqui o e-mail não é comparado com nada. **[chave]**
- `BLOCKED` já está no contrato desde a U4; a API só passa a devolvê-lo na U7.
- A recusa por idade ou CPF é gravada mesmo com resposta de erro, numa transação própria, para a situação não se perder.

## C3. Ver e mudar o próprio cadastro

```yaml
openapi: 3.1.0
paths:
  /api/v1/registration:
    get:
      operationId: getRegistration
      responses:
        "200":
          content:
            application/json:
              schema: { $ref: "#/components/schemas/Registration" }
        "404": { description: Sem cadastro ou cadastro desligado }
    put:
      operationId: changeRegistration
      summary: Muda nome, e-mail e país; o CPF só entra se ainda não houver um
      parameters:
        - { in: header, name: Idempotency-Key, required: true, schema: { type: string, format: uuid } }
      requestBody:
        required: true
        content:
          application/json:
            schema: { $ref: "#/components/schemas/RegistrationChange" }
      responses:
        "204": { description: Gravado; o app lê de novo }
        "404": { description: Sem cadastro ou cadastro desligado }
        "409": { description: "REGISTRATION_CHANGED ou REGISTRATION_NOT_ACCEPTED; nada muda" }
        "422": { description: VALIDATION_FAILED; nada muda }
        "429": { description: "RATE_LIMITED com Retry-After: 5 por hora por conta e 10 por minuto por IP" }
        "503": { description: SERVICE_UNAVAILABLE }
components:
  schemas:
    Registration:
      type: object
      additionalProperties: false
      required: [fullName, email, country, birthDate, cpfMasked, version]
      properties:
        fullName: { type: string }
        email: { type: string }
        country: { type: string }
        birthDate: { type: string, format: date }
        cpfMasked: { type: [string, "null"], description: "***.456.789-**; null sem CPF" }
        version: { type: integer, format: int64 }
    RegistrationChange:
      type: object
      additionalProperties: false
      required: [fullName, email, country, version]
      properties:
        fullName: { type: string, maxLength: 120 }
        email: { type: string, maxLength: 254 }
        country: { type: string, pattern: "^[A-Z]{2}$" }
        cpf: { type: string, maxLength: 14, description: Obrigatório ao mudar para BR sem CPF gravado; recusado se já há um }
        version: { type: integer, format: int64 }
```

**[chave]** no `PUT`. Aqui um CPF repetido não marca a conta como recusada: o cadastro que existe continua válido. A cópia dos dados (`AccessSummary`, nos dois contratos) ganha `registration`, opcional, com os campos de `Registration` menos `version`; `null` quer dizer "não há cadastro", e a ausência, uma cópia feita antes desta mudança.

## C4. Rotas liberadas e leitura de posições

A trava compara o caminho normalizado e o método. O que não está aqui é recusado com o código da situação.

```yaml
schema: account-access-allowlist
evaluated_after: TERMS_REACCEPTANCE
always_first:
  # RealTermsRoutes de hoje: respondem sem ler a situação e antes do novo aceite
  - GET /api/v1/real/bot-wallet
  - GET /api/v1/real/bot-wallet/withdrawals
  - POST /api/v1/real/bot-wallet/withdrawals
  - GET /api/v1/real/bot-wallet/withdrawals/{withdrawalId}
common:
  - POST /api/v1/auth/logout
  - POST /api/v1/auth/refresh
  - GET /api/v1/legal/**
  - POST /api/v1/terms/acceptances
  - GET|POST /api/v1/privacy/requests
  - GET /api/v1/privacy/requests/{requestId}
  - GET /api/v1/account-standing
exits:
  - GET /api/v1/bots
  - GET /api/v1/bots/{botId}
  - GET /api/v1/bots/{botId}/positions
  - GET /api/v1/bots/{botId}/trades
  - POST /api/v1/bots/{botId}/commands/stop
  - GET /api/v1/bots/{botId}/position-close-requests/preview
  - POST /api/v1/bots/{botId}/position-close-requests
  - GET /api/v1/bots/{botId}/position-close-requests/{requestId}
  - GET /api/v1/real/positions
  - GET /api/v1/real/orders
  - GET /api/v1/real/orders/{realOrderId}
  - GET|POST /api/v1/real/orders/{realOrderId}/signing-session   # só venda; compra é recusada dentro da rota
  - POST /api/v1/real/orders/{realOrderId}/reject
  - POST /api/v1/real/liquidations
  - GET /api/v1/real/conditional-orders
  - DELETE /api/v1/real/conditional-orders/{conditionalOrderId}
states:
  REGISTRATION_PENDING: [common, exits, "POST /api/v1/registration"]
  REGISTRATION_REFUSED: [common, exits, "POST /api/v1/registration"]
  BLOCKED: [common, exits]
```

- Fora da lista, de propósito: `GET /api/v1/account` (a tela Conta reduzida não depende dela), o canal ao vivo, criar ou assinar uma saída automática nova, mudar o modo e tudo o que é P&L, scanner ou criação de bot.
- Assinar uma compra responde `403` com o código da situação, tanto ao pedir quanto ao enviar a assinatura.
- As travas atuais do REAL continuam depois desta: com o REAL desligado, vender responde o erro de hoje.
- O canal ao vivo, já aberto, confere a situação antes de cada envio, inclusive o de manutenção, e se fecha sem mandar mais nada. O app então lê a situação.

```yaml
openapi: 3.1.0
paths:
  /api/v1/bots/{botId}/positions:
    get:
      operationId: listBotPositions
      summary: Posições abertas do bot, PAPER ou REAL, sem preço nem resultado
      responses:
        "200":
          content:
            application/json:
              schema: { $ref: "#/components/schemas/BotPositions" }
        "404": { description: NOT_FOUND, inclusive bot de outra conta }
        "503": { description: POSITIONS_UNAVAILABLE; nunca uma lista vazia no lugar da falha }
components:
  schemas:
    BotPositions:
      type: object
      additionalProperties: false
      required: [mode, items]
      properties:
        mode: { type: string, enum: [PAPER, REAL] }
        items:
          type: array
          items:
            type: object
            additionalProperties: false
            required: [mint, symbol, quantity]
            properties:
              mint: { type: string }
              symbol: { type: [string, "null"], description: "null: a tela mostra o mint" }
              quantity: { type: string, description: Decimal exato em texto }
```

No REAL, a quantidade é a própria do bot, a mesma que o fechamento de posições usa.

A segunda leitura serve à tela de saque, depois de "vender tudo e sacar": o que sobrou na carteira do bot, inclusive o que não é de nenhum bot. A U4 entrega as duas. No modo só saídas, a tela da U5 usa esta no lugar de `GET /api/v1/real/pnl`, que continua fechada.

```yaml
openapi: 3.1.0
paths:
  /api/v1/real/positions:
    get:
      operationId: listRealPositions
      summary: Posições REAL abertas da pessoa, somadas por token, sem preço nem resultado
      responses:
        "200":
          content:
            application/json:
              schema: { $ref: "#/components/schemas/RealPositions" }
        "503": { description: POSITIONS_UNAVAILABLE; nunca uma lista vazia no lugar da falha }
components:
  schemas:
    RealPositions:
      type: object
      additionalProperties: false
      required: [items]
      properties:
        items:
          type: array
          items:
            type: object
            additionalProperties: false
            required: [mint, symbol, quantity]
            properties:
              mint: { type: string }
              symbol: { type: [string, "null"] }
              quantity: { type: string, description: Decimal exato em texto }
```

O desenho da U5 confere, pelas chamadas reais das telas 19 a 22, se falta liberar mais alguma leitura.

## C5. Convite com e-mail no admin

```yaml
openapi: 3.1.0
paths:
  /api/v1/admin/invites:
    post:
      operationId: issueInvite
      responses:
        "201": { description: Como hoje, com email }
        "422": { description: VALIDATION_FAILED em email, tenantId ou expiresAt }
    get:
      operationId: listInvites
      responses:
        "200": { description: Como hoje, com email em cada item }
components:
  schemas:
    IssueInviteRequestAddition:
      type: object
      properties:
        email: { type: string, maxLength: 254, description: Obrigatório com o cadastro ligado }
    InviteAddition:
      type: object
      properties:
        email: { type: [string, "null"], description: "Só em convite aberto; null em usado, revogado, vencido ou sem e-mail" }
```

- `email` é opcional na forma e obrigatório na regra, para a versão anterior do admin continuar válida com o cadastro desligado.
- `POST /api/v1/admin/waitlist/requests/{requestId}/invite` não muda o corpo: o e-mail sai do pedido.
- **[chave]** na emissão. Numa repetição, `email` é lido de novo do convite.
- Convite vencido mostra `null` na hora, mesmo antes da limpeza.

## C6. Usuários no admin

Todas exigem o papel ADMIN e respondem `401` e `403 FORBIDDEN_ROLE` como as de hoje. Uma conta excluída, inexistente ou de administrador responde `404`, menos no bloqueio.

```yaml
openapi: 3.1.0
paths:
  /api/v1/admin/users/search:
    post:
      operationId: searchUsers
      summary: Lista, filtro e busca; contas mais novas primeiro; a chave é exigida e nunca guardada
      requestBody:
        required: true
        content:
          application/json:
            schema:
              type: object
              additionalProperties: false
              properties:
                state: { type: string, enum: [ACTIVE, REGISTRATION_PENDING, REGISTRATION_REFUSED, BLOCKED] }
                term: { type: string, minLength: 2, maxLength: 254, description: Parte do nome ou do e-mail, ou o endereço completo da carteira }
                cursor: { type: string }
                limit: { type: integer, default: 50, minimum: 1, maximum: 100 }
      responses:
        "200":
          content:
            application/json:
              schema: { $ref: "#/components/schemas/UserPage" }
        "400": { description: VALIDATION_FAILED }
  /api/v1/admin/users/{userId}/registration:
    get:
      operationId: getUserRegistration
      responses:
        "200": { description: Registration de C3 }
        "404": { description: Sem conta ou sem cadastro }
    put:
      operationId: correctUserRegistration
      requestBody:
        required: true
        content:
          application/json:
            schema: { $ref: "#/components/schemas/RegistrationCorrection" }
      responses:
        "204": { description: Corrigido }
        "404": { description: Sem conta ou sem cadastro }
        "409": { description: "REGISTRATION_CHANGED ou CPF_ALREADY_REGISTERED; nada muda" }
        "422": { description: "VALIDATION_FAILED ou UNDERAGE; nada muda" }
  /api/v1/admin/users/{userId}/block:
    post:
      operationId: blockUser
      requestBody: { $ref: "#/components/requestBodies/Reason" }
      responses:
        "204": { description: Bloqueada, ou já estava }
        "404": { description: Sem conta }
        "409": { description: ADMIN_ACCOUNT_NOT_BLOCKABLE }
        "422": { description: VALIDATION_FAILED em reason }
        "503": { description: "LOCK_TIMEOUT; nada mudou, e o admin tenta de novo" }
  /api/v1/admin/users/{userId}/unblock:
    post:
      operationId: unblockUser
      requestBody: { $ref: "#/components/requestBodies/Reason" }
      responses:
        "204": { description: "Desbloqueada, com os bots pausados, ou já estava livre" }
        "404": { description: Sem conta }
        "422": { description: VALIDATION_FAILED em reason }
        "503": { description: "LOCK_TIMEOUT; nada mudou, e o admin tenta de novo" }
components:
  requestBodies:
    Reason:
      required: true
      content:
        application/json:
          schema:
            type: object
            additionalProperties: false
            required: [reason]
            properties:
              reason: { type: string, minLength: 1, maxLength: 500 }
  schemas:
    UserPage:
      type: object
      required: [items, nextCursor]
      properties:
        items: { type: array, items: { $ref: "#/components/schemas/UserRow" } }
        nextCursor: { type: [string, "null"] }
    UserRow:
      type: object
      additionalProperties: false
      required: [userId, walletAddress, createdAt, state, registration]
      properties:
        userId: { type: string, format: uuid }
        walletAddress: { type: string }
        createdAt: { type: string, format: date-time }
        state: { type: string, enum: [ACTIVE, REGISTRATION_PENDING, REGISTRATION_REFUSED, BLOCKED] }
        registration:
          type: [object, "null"]
          description: null sem cadastro
          required: [fullName, email, country, age, cpfMasked]
          properties:
            fullName: { type: string }
            email: { type: string }
            country: { type: string }
            age: { type: integer }
            cpfMasked: { type: [string, "null"] }
    RegistrationCorrection:
      type: object
      additionalProperties: false
      required: [fullName, email, country, birthDate, version, reason]
      properties:
        fullName: { type: string, maxLength: 120 }
        email: { type: string, maxLength: 254 }
        country: { type: string, pattern: "^[A-Z]{2}$" }
        birthDate: { type: string, format: date }
        cpf: { type: string, maxLength: 14, description: "Ausente: mantém o que está gravado" }
        version: { type: integer, format: int64 }
        reason: { type: string, minLength: 1, maxLength: 500 }
```

- Todo `POST` e `PUT` leva `Idempotency-Key`. **[chave]** na correção, no bloqueio e no desbloqueio, porque o motivo é texto livre.
- A confirmação é da tela; a API exige o motivo.
- A carteira inteira aparece só para o administrador, porque é por ela que ele identifica a pessoa.
- A conta bloqueada sem cadastro vem com `state: BLOCKED` e `registration: null`.

## C7. Emissão de convite entre módulos

```yaml
schema: java-interface
module: identity.api
IdentityAdministration.issue:
  before: issue(tenantId, expiresAt, admin)
  after: issue(tenantId, expiresAt, Optional<EmailAddress> email, admin)
  transaction: a de quem chama, como hoje
  errors: VALIDATION_FAILED em email quando falta e a regra o exige
InviteView:
  added: Optional<String> email   # presente só em convite aberto
shared.EmailAddress:
  moved_from: waitlist.domain
  rule: corta espaços das pontas e escreve em minúsculas; nunca aparece em toString()
```

A U1 move `EmailAddress`, cria a coluna, muda a assinatura e passa `Optional.empty()` nos dois lugares que emitem hoje. A U1 não exige o e-mail na emissão, nem com o cadastro ligado; a exigência entra na U2, junto com o e-mail nesses dois lugares e com o ajuste dos specs que emitem convite pelo admin. Até lá, um convite emitido pelo admin com o cadastro ligado responde `EMAIL_MISSING`. O semeador de teste já o manda na U1.

## C8. Cadastro entre módulos

```yaml
schema: java-interface
module: identity
RegistrationService:          # interno ao identity: entrada (U1), completar (U4) e mudar (U6)
  check(input, Optional<inviteEmail>):
    results: [Valid, Invalid(fields), Underage, EmailMismatch]
    writes: nada
  create(tenantId, userId, input, Optional<inviteEmail>):          # U1
    results: [Created, Invalid(fields), Underage, EmailMismatch, CpfInUse, AlreadyComplete]
    transaction: obrigatória, a de quem chama; na entrada, a mesma de conta, carteira, aceite e convite
  complete(tenantId, userId, input):                               # U4
    results: os de create, menos EmailMismatch
    transaction: abre a sua; Created apaga a recusa na mesma transação
    refusal: em Underage e CpfInUse, a primeira transação é desfeita e uma segunda grava a recusa e a auditoria
  change(tenantId, userId, change, version):                       # U6
    results: [Changed, Invalid(fields), CpfInUse, VersionConflict, NotFound]
    transaction: a de quem chama; CpfInUse não marca a conta
  cpf_race: a gravação usa "on conflict do nothing" na marca do CPF; nenhuma linha gravada vira CpfInUse, sem erro de banco
---
schema: java-interface
module: identity.api
RegistrationErasure:          # consumidor: privacy
  eraseRegistration(tenantId, userId): apaga cadastro, marca do CPF, recusa e o e-mail do convite que a pessoa usou
  transaction: obrigatória, a da exclusão; falha desfaz a exclusão inteira
PersonDataPort.personSummary: # consumidor: privacy
  added: Optional<RegistrationCopy> registration   # CPF só mascarado; entra na U6
RegistrationCorrections:      # consumidor: administration; entra na U6
  read(userId, admin): Optional<RegistrationView>
  correct(userId, correction, admin): grava ou recusa com os códigos de C6
  transaction: a de quem chama, com a chave contra envio repetido
UserDirectory:                # consumidor: administration; entra na U6
  search(criteria, admin): página de UserRow
  errors: papel diferente de ADMIN é recusado aqui também
```

Se a segunda transação de `complete` falhar, a resposta é `503` e a conta continua pendente: nada foi aceito. `EmailMismatch` só existe na entrada. Nenhum tipo público carrega o CPF inteiro, a não ser o de entrada, que não aparece em `toString()`.

## C9. Situação da conta entre módulos

```yaml
schema: java-interface
module: identity.api
AccountStandings:
  standing(tenantId, userId): ACTIVE | REGISTRATION_PENDING | REGISTRATION_REFUSED | BLOCKED
  botsMayBuy(tenantId, userId): falso em REGISTRATION_REFUSED e BLOCKED
  personMaySignBuy(tenantId, userId): verdadeiro só em ACTIVE
  read: sem guardar em memória; as três leituras simples não travam nada
  botsMayBuyLocked, personMaySignBuyLocked: a mesma resposta, com trava compartilhada na linha da conta; exigem transação
  failure: lança AccountStandingUnavailable; quem chama não compra
  registration_off: só o bloqueio conta
AccountBlocks:                # entra na U7; consumidor: administration
  block(userId, reason, admin): BLOCKED | ALREADY_BLOCKED
  unblock(userId, admin): UNBLOCKED | NOT_BLOCKED
  transaction: a de quem chama
lock:
  row: app_user da pessoa      # existe sempre; account_block não existe antes do bloqueio
  readers: "for share, nas leituras Locked, desde a U4"
  writers: "for update em block e unblock, na U7; e ao gravar ou apagar a recusa, na U4"
  order: "trava da pessoa do REAL (withPersonLock), linha da conta, pausa do sistema, dono, bot"
  timeout: o de LockOrder; quem compra não compra, quem bloqueia recebe LOCK_TIMEOUT
callers:
  - { where: riskcontrol OrderGate, side: BUY, answer: "Rejected([ACCOUNT_RESTRICTED]), só este motivo" }
  - { where: riskcontrol RealRiskGate.evaluate, side: BUY, answer: "Rejected(ACCOUNT_RESTRICTED)" }
  - { where: riskcontrol RealRiskGate.handOver, side: BUY, answer: "recusa; a reserva é liberada" }
  - { where: realexecution antes de assinar, side: BUY, answer: "ordem CANCELLED, ACCOUNT_RESTRICTED" }
  - { where: realexecution antes de enviar, side: BUY, answer: "ordem CANCELLED, ACCOUNT_RESTRICTED, reserva devolvida" }
  - { where: realexecution rota de assinatura, side: BUY, answer: "403 com o código da situação" }
  - { where: bots canal ao vivo, answer: fecha o canal }
```

- **Falha ao ler.** No ciclo do PAPER, a decisão de compra falha e o ciclo é desfeito, como já acontece quando o preço não pode ser lido; a próxima rodada tenta de novo. Uma venda não chama nada disso. No REAL, a compra ainda não assinada espera e expira pelas regras de hoje; a assinada e não enviada não é enviada enquanto a leitura falhar.
- **Ordem com o bloqueio.** O ciclo do PAPER trava a linha da conta antes da linha do bot, no começo da transação; a barreira só confere. No REAL, a trava vem logo depois da trava da pessoa. A marca de "enviada" (`SENT`) é gravada numa transação que lê a conta com a trava compartilhada, antes da chamada à rede. Assim, confirmado o bloqueio, nenhuma compra é aprovada, assinada nem marcada como enviada. Uma compra que já estava `SENT` segue até o fim, porque a rede pode tê-la recebido.
- **Recusa do cadastro.** Vale a mesma ordem.
- **Valor novo nas recusas.** `ACCOUNT_RESTRICTED` entra no fim de `RejectionReason`, sem mudar a ordem dos demais, em `RealRejectionCode` e em `RealFailureCode`; nas restrições do banco (`0009`, `0018` e `0019`), por migração que só alarga a lista; e em `OrderRejection.reasons` do contrato do convidado.

## C10. Pausar os bots de uma conta

```yaml
schema: java-interface
module: bots.api
AccountBotRelease:
  pauseForRelease(tenantId, userId): quantidade de bots que mudaram
  effect: acrescenta ADMIN_RELEASED a todo bot ACTIVE ou PAUSED; os demais não mudam
  transaction: obrigatória, a do desbloqueio
  lock_order: a de C9; a linha da conta já está travada por quem chama
  failure: LOCK_TIMEOUT; o desbloqueio inteiro é desfeito
```

## C11. Configuração, chaves e métricas

```yaml
schema: configuration
env:
  MEMETRADE_REGISTRATION_ENABLED: { processes: [api, worker], default: "false", same_value: true }
  MEMETRADE_REGISTRATION_CPF_KEY: { processes: [api], secret: true, format: "Base64, 32 bytes" }
  MEMETRADE_REGISTRATION_CPF_HMAC_KEY: { processes: [api], secret: true, format: "Base64, 32 bytes ou mais; diferente das outras" }
  MEMETRADE_REQUEST_DIGEST_HMAC_KEY: { processes: [api], secret: true, format: "Base64, 32 bytes ou mais; diferente das outras", unit: U1, use: "marca do corpo nas rotas com [chave]" }
startup_checks:   # só na API
  - com o cadastro ligado ou desligado, a chave da marca existe e tem o tamanho certo, porque o bloqueio também a usa
  # as seguintes, só com o cadastro ligado
  - as duas chaves do CPF existem, têm o tamanho certo, e as três são diferentes
  - fora do perfil de teste, a política vigente é a v6 ou mais nova
  - a mensagem diz o nome do que falta, nunca o valor
metrics:
  memetrade_registrations_completed_total: { labels: { path: [invite, existing] } }
  memetrade_registrations_refused_total: { labels: { reason: [validation, underage, email_mismatch, cpf_in_use] } }
  memetrade_registration_cpf_decrypt_failures_total: {}
  memetrade_accounts: { labels: { state: [pending, refused, blocked] } }
alarm:
  source: memetrade_registration_cpf_decrypt_failures_total
  rule: qualquer aumento
```

O worker só lê a chave do cadastro para saber se a recusa vale. As contas de `memetrade_accounts` entram com a U4 e a U7. O Terraform da U3 cria as três chaves. Uma troca da chave da marca só afeta os envios repetidos das últimas 24 horas.

## C12. Tabelas, exclusão e prazos

```yaml
schema: shared-tables
rules:
  - só o módulo dono lê e grava a própria tabela
  - toda migração só acrescenta e tem rollback; a API anterior funciona com o banco novo
tables:
  user_registration: { unit: U1, owner: identity, key: conta, erased_by: RegistrationErasure, retention: enquanto a conta existir }
  invite.email: { unit: U1, owner: identity, nullable: true, retention: "até o uso, a revogação ou o vencimento; limpeza em até 24 h" }
  registration_refusal: { unit: U4, owner: identity, key: conta, erased_by: RegistrationErasure, retention: enquanto a conta existir }
  account_block: { unit: U7, owner: identity, key: conta, erased_by: RegistrationErasure, retention: enquanto a conta existir }
  admin_action_reason: { unit: U6, owner: administration, erased_by: R-05, retention: R-05 }
admin_action_reason_columns:
  reason_id: uuid, chave
  tenant_id: uuid
  user_id: uuid, a conta alcançada
  action: "REGISTRATION_CORRECTED | ACCOUNT_UNBLOCKED"   # o segundo valor é usado pela U7
  reason: texto, 1 a 500
  admin_id: uuid
  created_at: timestamptz
account_block_columns: { user_id: chave, tenant_id: uuid, reason: "texto, 1 a 500", admin_id: uuid, blocked_at: timestamptz }
retention_catalog:
  rows: [USER_REGISTRATION, INVITE_EMAIL, REGISTRATION_REFUSAL, ACCOUNT_BLOCK, ADMIN_ACTION_REASON]
  in_force_from: v6
  owner: U3
```

- O motivo do bloqueio fica em `account_block` e sai com o desbloqueio; o do desbloqueio e o da correção ficam em `admin_action_reason`. A U6 cria a tabela já com os dois valores de `action`, e a U7 grava pela classe da U6, no mesmo módulo.
- Apagar o e-mail do convite: no uso, U1; na revogação e no vencimento, U2.
- A U1 já apaga também o texto livre dos pedidos sobre os dados, e a U6 tira o cadastro das cópias guardadas; os dois são do módulo `privacy`.
- As linhas do catálogo valem a partir da v6. A tabela da v5 não muda.

## C13. Eventos de auditoria

```yaml
asyncapi: 3.0.0
info: { title: Auditoria do cadastro, version: 1.0.0 }
channels:
  auditOutbox:
    address: audit_outbox
    messages:
      registrationEvent:
        payload:
          type: object
          additionalProperties: false
          description: Campos de AuditEventCommand
          required: [eventId, actor, actorType, action, targetRef, correlationId, occurredAt, details]
          properties:
            eventId: { type: string, format: uuid }
            tenantId: { type: string, format: uuid }
            actor: { type: string, description: id da pessoa ou do administrador }
            actorType: { type: string, description: Os valores de hoje de ActorType }
            action:
              type: string
              enum: [REGISTRATION_COMPLETED, REGISTRATION_REFUSED, REGISTRATION_CHANGED, REGISTRATION_CHANGE_REFUSED, REGISTRATION_CORRECTED, REGISTRATION_CORRECTION_REFUSED, ACCOUNT_BLOCKED, ACCOUNT_UNBLOCKED]
            targetRef: { type: string, description: id da conta }
            correlationId: { type: string }
            occurredAt: { type: string, format: date-time }
            details:
              type: object
              additionalProperties: false
              properties:
                reason: { type: string, enum: [UNDERAGE, CPF_IN_USE], description: Só nos eventos de recusa }
                fields: { type: string, description: "Só nomes, separados por vírgula, em CHANGED e CORRECTED: fullName,email,country,birthDate,cpf" }
```

- O evento é gravado na mesma transação da mudança, no envelope de hoje. O de uma recusa é gravado numa transação própria, porque a outra é desfeita.

| Recusa | Evento | A conta fica recusada? |
|---|---|---|
| Entrada por convite | o de login recusado, que já existe, com o motivo | não há conta |
| Completar | `REGISTRATION_REFUSED` | sim |
| Mudança pela pessoa | `REGISTRATION_CHANGE_REFUSED` | não |
| Correção pelo admin | `REGISTRATION_CORRECTION_REFUSED` | não |

- Erro de campo e limite de tentativas não geram evento.
- O texto do motivo do admin não vai para a auditoria.
- O validador recusa um evento com CPF, e-mail, nome ou data de nascimento, e a operação falha.

## Regras de dono e de mudança

- Quem está na coluna Owner muda o contrato; quem consome pede a mudança a ele.
- Dentro do `v1`, só acréscimos: campo opcional, valor novo de lista ou rota nova. Quem lê ignora o que não conhece.
- Os tipos dos apps são gerados dos dois arquivos OpenAPI; o `check:api` e os testes de contrato falham se divergirem.
- Toda rota nova entra no registro de rotas com o teste negativo e, se for do convidado, é classificada em C4: liberada ou fechada.

## Open questions

| Contract | Question | Blocks |
|---|---|---|
| C5 | R-03: com o cadastro desligado, o e-mail enviado é guardado ou recusado? | U2 |
| C6 | R-04: a tela Usuários e o bloqueio respondem com o cadastro desligado? FR10.3 já pede que o bloqueio valha. | U6, U7 |
| C12 | R-05: prazo e exclusão dos motivos do admin | U3 |
| C6 | R-06: `cpf` obrigatório quando o admin muda o país para Brasil sem CPF gravado? | U6 |
| C1 | R-07: aceitar nome de uma palavra só? | U1 |

## Pontos da revisão, corrigidos depois da aprovação

O fundador aprovou os contratos em 2026-12-29 com a correção dos oito pontos: leitura das posições que sobram (C4), serviço do cadastro (C8), trava da conta (C9 e C10), limite de tentativas (regras comuns, C1 a C3), evento de auditoria (C13), motivos e nomes de campo (C1), momento da exigência do e-mail (C7) e chave da marca com as colunas dos motivos (C11 e C12).
