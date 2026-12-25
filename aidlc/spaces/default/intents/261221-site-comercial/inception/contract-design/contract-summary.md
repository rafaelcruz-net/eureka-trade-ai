# Resumo dos contratos: site comercial e lista de espera

## Sources

- [desc] Initial description: "criar o site comercial público do MemeTrade a partir do canvas aprovado em docs/design/site-comercial/canvas, nos temas claro e escuro"
- [scope] Workflow-selected scope: `mvp`.
- `unit-of-work.md` e `unit-of-work-dependency.md` (estágio `units-generation/`), `components.md` e `decisions.md` (estágio `domain-design/`), `requirements.md` (estágio `requirements-analysis/`), `interaction-spec.md` (estágio `refined-mockups/`).
- Contratos existentes: `apps/api/openapi/openapi-guest.yaml` e `apps/api/openapi/openapi-admin.yaml` (`Problem`, `Invite`, `IssueInviteRequest`, `POST /api/v1/admin/invites/{inviteId}/revoke`).
- Respostas: `contract-design-questions.md` Q1 a Q4.

## Contratos

| # | Provider Unit | Consumer | Mechanism | Owner |
|---|---|---|---|---|
| C1 | U1 `u1-site-skeleton` (Waitlist) | External: navegador do visitante, pelo site (U1, U4) | REST, `openapi-guest.yaml` | U1 |
| C2 | U6 `u6-visits-conversion` (SiteVisits) | External: navegador do visitante, pelo site | REST, `openapi-guest.yaml` | U6 |
| C3 | U3 `u3-admin-waitlist` (Waitlist, rotas do admin) | `apps/admin` (U3, U6) | REST, `openapi-admin.yaml` | U3 |
| C4 | U6 `u6-visits-conversion` (Administration) | `apps/admin` (U6) | REST, `openapi-admin.yaml` | U6 |
| C5 | U1 `u1-site-skeleton` (módulo `waitlist`) | U3 (rotas do admin), U6 (administração) | Interface Java pública | U1 |
| C6 | Identity (existente) | U3 (emissão a partir do pedido) | Interface Java existente | Identity (sem mudança de assinatura) |
| C7 | U6 `u6-visits-conversion` (Identity, idempotência) | U6 | Esquema compartilhado (escopo de idempotência público) | U6; a U1 não usa o escopo |
| C8 | U1 `u1-site-skeleton` (SiteSecurityPolicy) | U4, U5, servidor local da fatia | Arquivo de build `csp.json` | U1 |
| C9 | U1 `u1-site-skeleton` (declaração do expurgo) | U2 (catálogo de retenção e conformidade) | Esquema compartilhado (retenção) | U1 declara; U2 confere |
| C10 | U6 `u6-visits-conversion` (módulo `sitevisits`) | U6 (administração) | Interface Java pública | U6 |

## C1. Pedido de convite (público)

Caminho e resposta [Q1, Q2]. A rota existe só com `memetrade.waitlist.enabled=true` (ADR-005); desligada, responde `404` igual ao de uma rota que não existe e não guarda nada.

```yaml
openapi: 3.1.0
paths:
  /api/v1/waitlist/requests:
    post:
      operationId: requestInvite
      summary: Pedido de convite pelo site; sem sessão; o e-mail nunca vai para log
      parameters:
        - in: header
          name: Idempotency-Key
          required: true
          schema: { type: string, format: uuid }
      requestBody:
        required: true
        content:
          application/json:
            schema: { $ref: "#/components/schemas/InviteRequestBody" }
      responses:
        "202":
          description: >
            Recebido. Mesmo corpo para pedido novo e para e-mail que já estava na lista;
            a chave é exigida e nunca guardada: repetir o envio cai no pedido único por e-mail e devolve o mesmo 202
          content:
            application/json:
              schema: { $ref: "#/components/schemas/InviteRequestReceipt" }
        "400":
          description: VALIDATION_FAILED em email (formato, espaço, controle, mais de 254) ou campo desconhecido; corpo acima de 1 KiB; Idempotency-Key ausente ou fora do formato
          content:
            application/problem+json:
              schema: { $ref: "#/components/schemas/Problem" }
        "403":
          description: Outra origem no navegador, ou REAL_MODE_UNAVAILABLE quando o pedido declara um modo (guarda comum da API)
        "404":
          description: Trava desligada; NOT_FOUND, sem ler o corpo
        "429":
          description: "RATE_LIMITED: 5 por minuto por IP (IPv6 por bloco /64); contado antes de ler o corpo, então não diz nada sobre o e-mail"
          headers:
            Retry-After: { schema: { type: integer } }
          content:
            application/problem+json:
              schema: { $ref: "#/components/schemas/Problem" }
components:
  schemas:
    InviteRequestBody:
      type: object
      additionalProperties: false
      required: [email]
      properties:
        email:
          type: string
          maxLength: 254
          description: Um @, texto antes e depois, domínio com ponto, sem espaço nem caractere de controle; normalizado por trim e minúsculas
    InviteRequestReceipt:
      type: object
      additionalProperties: false
      required: [status]
      properties:
        status: { type: string, enum: [RECEIVED] }
```

**CORS**: só a origem do site; métodos `POST` e `OPTIONS`; cabeçalhos `Content-Type` e `Idempotency-Key`; expõe `Retry-After` e `X-Correlation-Id`; `maxAge` de 10 minutos; sem credenciais; o `OPTIONS` não conta no limite; a política é registrada antes da de `/api/v1/**`; nenhuma outra rota passa a aceitar a origem do site.

## C2. Contagem de visitas (pública)

```yaml
openapi: 3.1.0
paths:
  /api/v1/site/visits:
    post:
      operationId: countSiteVisit
      summary: Conta uma abertura da página no dia UTC; sem cookie, sem IP, sem corpo
      parameters:
        - in: header
          name: Idempotency-Key
          required: true
          schema: { type: string, format: uuid }
      responses:
        "204":
          description: Contada, ou não contada por cabeçalho de robô declarado; a chave é exigida e nunca guardada, e a mesma chave conta de novo (desenho funcional da U6, Q1)
        "400":
          description: VALIDATION_FAILED com Idempotency-Key ausente ou corpo não vazio
          content:
            application/problem+json:
              schema: { $ref: "#/components/schemas/Problem" }
        "403":
          description: Outra origem no navegador, ou a chamada declara um modo de operação (guarda comum da API)
          content:
            application/problem+json:
              schema: { $ref: "#/components/schemas/Problem" }
        "404":
          description: Endereço escrito em outra forma
          content:
            application/problem+json:
              schema: { $ref: "#/components/schemas/Problem" }
        "503":
          description: SERVICE_UNAVAILABLE; a visita não foi contada
          content:
            application/problem+json:
              schema: { $ref: "#/components/schemas/Problem" }
        "429":
          description: "RATE_LIMITED: 60 por minuto por IP"
          headers:
            Retry-After: { schema: { type: integer } }
          content:
            application/problem+json:
              schema: { $ref: "#/components/schemas/Problem" }
```

**CORS**: como em C1. A rota não depende da trava do pedido.

## C3. Lista de espera no admin

Caminhos [Q1]; apagamento por `POST .../delete` [Q3]. Todas exigem o papel ADMIN e respondem `401 UNAUTHENTICATED` e `403 FORBIDDEN_ROLE` como as rotas do admin de hoje, com `Cache-Control: no-store`.

```yaml
openapi: 3.1.0
paths:
  /api/v1/admin/waitlist/requests:
    get:
      operationId: listWaitlistRequests
      summary: Pedidos mais antigos primeiro
      parameters:
        - { in: query, name: cursor, schema: { type: string } }
        - { in: query, name: limit, schema: { type: integer, default: 50, minimum: 1, maximum: 100 } }
      responses:
        "200":
          content:
            application/json:
              schema: { $ref: "#/components/schemas/WaitlistPage" }
        "400": { description: VALIDATION_FAILED em limit ou cursor }
  /api/v1/admin/waitlist/requests/{requestId}/invite:
    post:
      operationId: inviteFromWaitlist
      summary: Emite o convite e apaga o pedido na mesma transação; o código só vem nesta resposta
      parameters:
        - { in: path, name: requestId, required: true, schema: { type: string, format: uuid } }
        - { in: header, name: Idempotency-Key, required: true, schema: { type: string, format: uuid } }
      requestBody:
        required: true
        content:
          application/json:
            schema: { $ref: "#/components/schemas/IssueInviteRequest" }
      responses:
        "201":
          description: Convite emitido com o código completo; o pedido saiu da lista; a mesma chave devolve o mesmo convite sem o código
          content:
            application/json:
              schema: { $ref: "#/components/schemas/Invite" }
        "404": { description: WAITLIST_REQUEST_NOT_FOUND; nada é emitido }
        "409": { description: "IDEMPOTENCY_CONFLICT: mesma chave com outro corpo" }
        "422": { description: VALIDATION_FAILED em tenantId (inexistente ou não ativo) ou expiresAt (fora de 1 hora a 30 dias); o pedido fica }
  /api/v1/admin/waitlist/requests/{requestId}/delete:
    post:
      operationId: deleteWaitlistRequest
      summary: Apaga um pedido à mão; auditado só com o requestId
      parameters:
        - { in: path, name: requestId, required: true, schema: { type: string, format: uuid } }
        - { in: header, name: Idempotency-Key, required: true, schema: { type: string, format: uuid } }
      responses:
        "204": { description: Apagado; a mesma chave devolve 204 }
        "404": { description: WAITLIST_REQUEST_NOT_FOUND }
        "409": { description: "IDEMPOTENCY_CONFLICT" }
components:
  schemas:
    WaitlistPage:
      type: object
      additionalProperties: false
      required: [items]
      properties:
        items:
          type: array
          items: { $ref: "#/components/schemas/WaitlistRequest" }
        nextCursor: { type: [string, "null"] }
    WaitlistRequest:
      type: object
      additionalProperties: false
      required: [requestId, email, requestedAt, deleteBy]
      properties:
        requestId: { type: string, format: uuid }
        email: { type: string }
        requestedAt: { type: string, format: date-time }
        deleteBy: { type: string, format: date-time, description: requestedAt + 90 dias (UTC) }
```

`IssueInviteRequest` e `Invite` são os esquemas de hoje do `openapi-admin.yaml`, sem mudança.

## C4. Resumo de conversão no admin

```yaml
openapi: 3.1.0
paths:
  /api/v1/admin/waitlist/summary:
    get:
      operationId: getWaitlistSummary
      summary: Visitas, pedidos novos e conversão de hoje, 7 e 28 dias, em dias UTC
      responses:
        "200":
          content:
            application/json:
              schema: { $ref: "#/components/schemas/WaitlistSummary" }
        "503": { description: SERVICE_UNAVAILABLE quando um dos dois totais não pode ser lido; nunca sai zero no lugar }
components:
  schemas:
    WaitlistSummary:
      type: object
      additionalProperties: false
      required: [periods, asOf]
      properties:
        asOf: { type: string, format: date-time }
        periods:
          type: array
          minItems: 3
          maxItems: 3
          items: { $ref: "#/components/schemas/SummaryPeriod" }
    SummaryPeriod:
      type: object
      additionalProperties: false
      required: [period, visits, requests, conversion]
      properties:
        period: { type: string, enum: [TODAY, LAST_7_DAYS, LAST_28_DAYS] }
        visits: { type: integer, minimum: 0 }
        requests: { type: integer, minimum: 0 }
        conversion:
          type: [string, "null"]
          description: Pedidos ÷ visitas em decimal exato, cortado na 4.ª casa, como texto (por exemplo "0.0425"); null quando visits = 0 (a tela mostra "sem dados"); pode passar de 1
```

## C5. Interface do módulo `waitlist`

```yaml
shared-schema: java-interface
package: com.memetrade.waitlist.api
interfaces:
  WaitlistRequests:
    description: Usada pelas rotas do admin (U3); todos os métodos exigem a transação de quem chama
    methods:
      - signature: "WaitlistPageView list(Optional<String> cursor, int limit)"
      - signature: "Optional<WaitlistRequestView> find(UUID requestId)"
      - signature: "boolean delete(UUID requestId)"
        note: devolve false quando o pedido já não existe
  WaitlistDailyTotals:
    description: Usada pela administração (U6)
    methods:
      - signature: "List<DailyCount> newRequests(LocalDate fromUtc, LocalDate toUtcInclusive)"
        note: um item por dia com pedido; dias sem pedido não aparecem
types:
  WaitlistRequestView: [requestId, email, requestedAt]
  DailyCount: [day, count]
```

## C6. Emissão de convite (existente)

```yaml
shared-schema: java-interface
package: com.memetrade.identity.api
interfaces:
  IdentityAdministration:
    methods:
      - signature: "IssuedInvite issue(UUID tenantId, Instant expiresAt, Principal admin)"
        note: >
          Sem mudança. Já exige a transação de quem chama (InviteService com Propagation.MANDATORY).
          A Waitlist abre a transação, chama issue com o tenantId e o expiresAt do corpo e o Principal do ADMIN
          da requisição, e apaga o pedido; uma falha desfaz as duas coisas. O código só sai na resposta depois do commit.
```

## C7. Escopo de idempotência público

**Não é criado** (desenho funcional da U6, Q1): nem o pedido de convite nem a contagem de visitas guardam a chave. O bloco abaixo fica só como registro da proposta.

```yaml
shared-schema: idempotency-scope
owner: com.memetrade.identity.api.IdempotencyScope
new_scope:
  name: publicRoute
  key: [operation, idempotencyKey]
  stores: [operation, idempotencyKey, requestBodyHash, responseStatus, responseBody, createdAt]
  never_stores: [email, ip, userAgent, cookie]
  retention: a mesma validade das chaves de hoje, apagadas pela limpeza da idempotência
new_operations: [WAITLIST_REQUEST (U1, sem guarda), SITE_VISIT (U6)]
not_stored: >
  WAITLIST_REQUEST exige a chave e não guarda nada (nem a chave, nem o hash do corpo), porque o corpo é só o e-mail;
  o pedido único por e-mail evita a repetição. Desenho funcional da U1, Q1. O que segue vale só para SITE_VISIT.
collision: >
  A mesma chave com o mesmo hash de corpo devolve a resposta guardada; com outro hash, 409 IDEMPOTENCY_CONFLICT.
  A chave é um UUID gerado por envio no navegador; o corpo guardado da resposta é só o recibo fixo, sem e-mail.
```

## C8. Arquivo de CSP do build

Formato [Q4].

```yaml
shared-schema: build-artifact
path: apps/site/<pasta de saída do build>/csp.json
schema:
  type: object
  additionalProperties: false
  required: [policy, scriptHashes, apiOrigin, buildSha]
  properties:
    policy:
      type: string
      description: >
        Valor pronto do cabeçalho Content-Security-Policy: default-src 'self'; script-src 'self' e os hashes;
        style-src 'self'; font-src 'self'; img-src 'self'; connect-src 'self' e apiOrigin; form-action 'none';
        frame-ancestors 'none'; base-uri 'none'; object-src 'none'. Nunca 'unsafe-inline' nem 'unsafe-eval'
    scriptHashes: { type: array, items: { type: string, pattern: "^sha256-[A-Za-z0-9+/]+=*$" } }
    apiOrigin: { type: string, format: uri }
    buildSha: { type: string }
consumers:
  - servidor local da fatia (lê policy)
  - Terraform do CloudFront na U5 (lê policy)
  - guarda da CSP (confere scriptHashes contra a saída)
```

## C9. Retenção do pedido de convite

```yaml
shared-schema: retention
declaration:
  owner: com.memetrade.waitlist (bean RetentionEnforcerDeclaration, como o feedback)
  fields: [purgeId: waitlist-request-purge, retention: 90 dias, anchor: CREATED]
catalog_row:
  owner: com.memetrade.privacy.RetentionCatalog
  fields: [id: WAITLIST_REQUEST, order: 23, dataItem, purpose, period: 90 dias desde CREATED, endAction: Apagar, enforcer: PURGE waitlist-request-purge, sinceTermsVersion]
  note: >
    O enforcer é só o nome do expurgo; a Privacy não depende do código da Waitlist. A linha e o campo
    sinceTermsVersion (campo novo do RetentionRule) entram na U1, junto com a declaração, marcados "próxima versão":
    a linha fica fora da tabela que o app mostra e da conformidade da v2, da v3 e da v4. A U2 fixa a versão.
```

## C10. Interface do módulo `sitevisits`

```yaml
shared-schema: java-interface
package: com.memetrade.sitevisits.api
interfaces:
  SiteVisitTotals:
    methods:
      - signature: "List<DailyCount> visits(LocalDate fromUtc, LocalDate toUtcInclusive)"
        note: >
          um item por dia com visita, em ordem; dias sem visita não aparecem. DailyCount é do próprio módulo
          (day: LocalDate, count: long)
```

## Regras de dono dos contratos

- Cada Unit dona de um contrato é a única que muda o arquivo do contrato (`openapi-guest.yaml`, `openapi-admin.yaml`, o pacote `api` do módulo, o `csp.json`).
- Mudança aditiva (campo novo opcional, rota nova) entra sem acordo; quem consome ignora campo desconhecido. Os tipos do `apps/admin` são gerados de novo do `openapi-admin.yaml`, e o `check:api` confere.
- Mudança que quebra (campo removido, tipo mudado, código de erro mudado) exige uma versão nova da rota e o acordo da Unit que consome, registrado no desenho funcional dela.
- Todas as rotas novas entram no `tenancy/route-registry.yml` (as públicas como `GLOBAL`) e nas listas fechadas (`RouteRegistryTest`, `U7ContractsTest`, `GuestOpenApiContractTest`).
- Nenhuma resposta, log ou erro leva e-mail, IP ou corpo do pedido, exceto o e-mail na listagem e no diálogo do admin.

## Assumptions & Open Questions

| Contract | Question | Blocks |
|---|---|---|
| C7 | Resolvida: a chave da contagem de visitas não é guardada (desenho funcional da U6, Q1) | — |
| C2 | Resolvida: lista fixa de marcas de robô (desenho funcional da U6, Q2 e BR1.3) | — |
| C8 | Qual é a pasta de saída do build, que depende do gerador escolhido no desenho dos requisitos não funcionais? | U1, U5 |
| C9 | Em qual versão dos textos a linha entra, v4 ou v5, depende da aprovação do advogado antes de 2027-01-01 | U2 |
