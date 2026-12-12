# Requisitos não funcionais — U1 `u1-pnl-chart` — Perguntas

Base:
- `construction/u1-pnl-chart/functional-design/` (entities, rules, functional-spec);
- `inception/requirements-analysis/requirements.md` (NFR1 a NFR13);
- `inception/contract-design/contract-summary.md` (C1);
- a base de conhecimento do código e os limites de taxa de hoje no contrato do convidado.

As metas já estão decididas: p95 ≤ 1 s com 20 pessoas, contêiner abaixo de 900 MB, passada de menos de 5 min com 1 000 contas, 31 dias de retenção, decimal exato, isolamento, sem dado pessoal, contraste de 4,5:1 e 3:1, 360 px e CSP. Ficou um ponto que o código de hoje não responde.

## Q1. A rota da série do P&L tem limite de taxa?

O contrato C1 promete `429 RATE_LIMITED`, mas as rotas de P&L de hoje (`/api/v1/pnl`, `/api/v1/pnl/by-mode`) não têm limite. Outras rotas de leitura têm limites por pessoa ou por IP, guardados em memória (por exemplo, 6 por minuto por pessoa, ou 60 por minuto por IP).

A. Um limite por pessoa de 30 leituras por minuto, em memória, no padrão dos limitadores de hoje, com `Retry-After`. O cartão faz no máximo uma leitura por troca de período e uma por hora, então uma pessoa normal nunca chega ao limite; ele só barra um script (recomendada)
B. Sem limite, como as rotas de P&L de hoje. O `429` sai do contrato C1
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

- Q1: a rota da série do P&L tem um limite de 30 leituras por minuto por pessoa, em memória, no padrão dos limitadores de hoje, com `Retry-After`.

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
