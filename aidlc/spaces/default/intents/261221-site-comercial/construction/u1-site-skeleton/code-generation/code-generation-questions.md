# Code Generation Plan Approval

AI-DLC writes this file when it asks you to approve the plan. To answer here
instead of in chat, write your answer after `[Answer]:` and tell me in chat when you are done.

## Plan Approval

Approve the code plan for u1-site-skeleton?

- Builds: a página mínima do site (topo e chamada principal, tema claro e escuro) e o pedido de convite de ponta a ponta, com a limpeza de 90 dias e a rota desligada por padrão
- Touches: `apps/site` (novo), `apps/api` (módulo `waitlist`, migração 0038, CORS, retenção, contrato), `apps/web` (só o spec novo, o axe e os tipos gerados), `scripts/load`, `infra`, `docker-compose...
- Tests: cerca de 170 (uns 95 na API, 65 no site, 5 da carga), mais 1 spec de navegador com 9 casos, 9 casos das regras de alerta e a suíte de capturas
- Fontes, todas desta Unit ou da fase anterior: `functional-spec.md`, `rules.md`, `entities.md`, os documentos de `nfr-requirements/`, `nfr-design/` e `infrastructure-design/` com as revisões, `contr...
- **Ordem dos testes**, pelo Testing Contract no fim deste arquivo:

Full plan: aidlc/spaces/default/intents/261221-site-comercial/construction/u1-site-skeleton/code-generation/code-generation-plan.md
Test instructions: aidlc/spaces/default/intents/261221-site-comercial/construction/u1-site-skeleton/code-generation/unit-test-instructions.md

[Approval Fingerprint]: sha256:v3:8b1cb479d989eac30884736c4ca9fc768e2a19d1b372c5eb27b72dabbf4754b4
[Planned Source]: 0e5f64b36117f3907e9cb649500f0e992bb9829dd0e0a4752bcebe77b51f6641

- A. Approve Plan
- B. Request Changes
- C. I'll edit the files

[Answer]: A. Approve Plan
