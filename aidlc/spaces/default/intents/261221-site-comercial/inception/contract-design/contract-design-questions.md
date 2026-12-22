# Desenho dos contratos: perguntas

## Sources

- [desc] Initial description: "criar o site comercial público do MemeTrade a partir do canvas aprovado em docs/design/site-comercial/canvas, nos temas claro e escuro"
- [scope] Workflow-selected scope: `mvp`.
- `unit-of-work.md` e `unit-of-work-dependency.md` (estágio `units-generation/`), `components.md` e `decisions.md` (estágio `domain-design/`), `requirements.md`.
- Contratos de hoje: `apps/api/openapi/openapi-guest.yaml` (por exemplo `POST /api/v1/feedback`, `GET /api/v1/invites/{code}`) e `apps/api/openapi/openapi-admin.yaml` (`/api/v1/admin/invites`, `POST /api/v1/admin/invites/{inviteId}/revoke`).

## Contexto

- As rotas públicas de hoje ficam direto sob `/api/v1/` (por exemplo `/api/v1/invites/{code}`, `/api/v1/legal/current`), sem prefixo `public`.
- As escritas do admin usam `POST` com `Idempotency-Key` (por exemplo `.../revoke`); a emissão de convite devolve `201` com o código completo uma vez só.
- Os erros seguem o `ProblemDetail` com código estável (`VALIDATION_FAILED`, `RATE_LIMITED`, `IDEMPOTENCY_CONFLICT`).

## Q1. [API] Quais caminhos as rotas novas usam?

A. Públicas: `POST /api/v1/waitlist/requests` (pedido de convite) e `POST /api/v1/site/visits` (contagem). Admin: `GET /api/v1/admin/waitlist/requests`, `POST /api/v1/admin/waitlist/requests/{requestId}/invite`, `POST /api/v1/admin/waitlist/requests/{requestId}/delete` e `GET /api/v1/admin/waitlist/summary` (Recomendado)
B. Públicas sob um prefixo próprio do site (`/api/v1/public/...`), admin como em A
X. Other (please specify)

[Answer]: A

## Q2. [API] O que a rota pública do pedido responde?

A. `202 Accepted` com o mesmo corpo fixo (`{"status":"RECEIVED"}`) para pedido novo e para e-mail que já estava na lista; repetir com a mesma chave devolve o mesmo `202`; com a trava desligada, `404` igual ao de uma rota que não existe (Recomendado)
B. `201 Created` para pedido novo e `200` para e-mail que já estava na lista
X. Other (please specify)

[Answer]: A

## Q3. [API] Como o admin apaga um pedido?

A. `POST .../{requestId}/delete` com `Idempotency-Key`, como o `revoke` de hoje: `204` quando apaga; repetir com a mesma chave devolve `204`; pedido que já não existe responde `404 WAITLIST_REQUEST_NOT_FOUND` (Recomendado)
B. `DELETE .../{requestId}` sem `Idempotency-Key`, sempre `204`, mesmo se o pedido já não existir
X. Other (please specify)

[Answer]: A

## Q4. [Contrato] Qual o formato do arquivo de CSP que o build entrega à infraestrutura?

A. Um `csp.json` na saída do build com a política pronta para o cabeçalho (`policy`), a lista de hashes (`scriptHashes`), a origem da API (`apiOrigin`) e o SHA do commit (`buildSha`); o servidor local e o Terraform leem só `policy` (Recomendado)
B. Um arquivo de texto com só a linha do cabeçalho `Content-Security-Policy`
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Rotas públicas novas: `POST /api/v1/waitlist/requests` e `POST /api/v1/site/visits`; rotas do admin: `GET /api/v1/admin/waitlist/requests`, `POST /api/v1/admin/waitlist/requests/{requestId}/invite`, `POST /api/v1/admin/waitlist/requests/{requestId}/delete` e `GET /api/v1/admin/waitlist/summary` [Q1].
- O pedido responde sempre `202` com `{"status":"RECEIVED"}`, para pedido novo e para e-mail que já estava na lista; a mesma chave devolve o mesmo `202`; com a trava desligada, `404` igual ao de rota inexistente [Q2].
- O admin apaga com `POST .../delete` e `Idempotency-Key`: `204`, ou `404 WAITLIST_REQUEST_NOT_FOUND` se o pedido já não existe [Q3].
- O build do site entrega um `csp.json` com `policy`, `scriptHashes`, `apiOrigin` e `buildSha`; o servidor local e o Terraform leem só `policy` [Q4].
- Também entram no contrato, a partir do desenho aprovado: o escopo de idempotência público (por rota e chave, guardando só o hash do corpo, nunca o e-mail nem o IP), os erros `VALIDATION_FAILED`, `RATE_LIMITED` com `Retry-After` e `IDEMPOTENCY_CONFLICT`, e as interfaces Java entre os módulos (leitura dos totais diários pela administração e emissão de convite pela lista de espera).

- Looks correct
- Request changes

[Answer]: Looks correct
