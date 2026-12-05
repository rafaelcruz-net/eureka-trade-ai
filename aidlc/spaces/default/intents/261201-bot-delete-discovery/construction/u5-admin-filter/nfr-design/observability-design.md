# Desenho de observabilidade — U5 `u5-admin-filter`

Base: `nfr-requirements/observability-requirements.md` (NFR5.1 a NFR5.6), `performance-requirements.md`, `security-requirements.md`, `scalability-requirements.md`, `reliability-requirements.md` e `tech-stack-decisions.md` desta Unit, `functional-design/functional-spec.md` (seção 8), `inception/contract-design/contract-summary.md` (C5).

## OB-1 — Nada novo em métricas e alertas (NFR5.1, NFR5.2, NFR5.6)

- `infra/observability/discovery-alerts.yml` (U1) e as métricas de exclusão (U2) não mudam.
- As rotas novas aparecem em `http_server_requests_seconds` pelo `uri` do Spring (`/api/v1/admin/discovery/default-filter/versions` etc.), sem tag nova. Elas entram no SLI de disponibilidade da API que já existe.

## OB-2 — Logs (NFR5.3, NFR5.5)

| Evento | Nível | Campos |
|---|---|---|
| Versão criada | INFO | `version`, `baseVersion`, `loosened`, `actor` (id do administrador) |
| Recusa | INFO | `code`, `baseVersion`, `currentVersion` |
| Falha da auditoria da recusa | ERROR | `code`, exceção resumida (SD-4) |

O `correlationId` já está no MDC de toda requisição e sai em toda linha de log e no `ProblemDetail`. Nenhum log leva valores do corpo além da versão, nem endereço de carteira.

## OB-3 — Auditoria como trilha (NFR5.4)

| Evento | Campos |
|---|---|
| `DEFAULT_FILTER_VERSION_CREATED` | autor, versão anterior e os seus cinco valores, versão nova e os seus cinco valores, versão de pesos, `loosened`, contagem confirmada `{ paper, real }` quando afrouxou |
| `DEFAULT_FILTER_VERSION_REFUSED` | autor, código, versão base, versão vigente |

Os dois tipos entram em `AuditActions`, com o mesmo prazo de retenção da auditoria de administração de hoje.
