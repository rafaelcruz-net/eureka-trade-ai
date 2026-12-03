# NFR Requirements U2 (u2-bot-deletion) — Perguntas

Contexto conferido no código:

- **Lista de bots, contagens e P&L:** passam a juntar a marca de exclusão. O P&L é uma "leitura pesada" pelo `team.md`, então a implantação que o toca exige um `load-test` verde do mesmo SHA.
- **Auditoria das leituras do P&L:** o 404 de bot de outra conta já é gravado no máximo uma vez por hora para a mesma pessoa (`ReadRefusalAudit`, `publishOncePerHour`).
- **NFR5 do intent:** pede só as métricas de exclusões, desfazeres e recusas, sem alerta próprio.

## Q1. [Desempenho] Como provamos que a lista de bots e o P&L não ficam mais lentos com a marca de exclusão?

A. O cenário de carga existente que lê a lista de bots e o P&L passa a semear 30% de bots marcados como excluídos por pessoa e continua com os limites que já tem. Na implantação, o run verde do `load-test` do mesmo SHA é exigido porque a mudança toca o P&L. A rota de excluir e a de desfazer têm p95 ≤ 300 ms num teste de integração, só registrado, sem portão.
B. Sem carga nova: só os testes de integração das rotas.
X. Other (please specify)

[Answer]: A

## Q2. [Segurança] Como evitamos que tentativas repetidas contra bots de outra conta encham a auditoria?

A. As tentativas de excluir e de desfazer bot de outra conta usam o mesmo limite das leituras do P&L: no máximo um `TENANT_MISMATCH` por hora para a mesma pessoa e o mesmo bot; as demais só contam na métrica. As recusas de domínio (`BOT_DELETE_REFUSED`) seguem o mesmo limite por pessoa, bot e motivo.
B. Gravar toda tentativa, sem limite.
X. Other (please specify)

[Answer]: A

## Q3. [Observabilidade] A exclusão ganha algum alerta?

A. Não. Só as métricas do NFR5 (exclusões por resultado e modo, desfazeres por resultado e recusas por motivo), visíveis no painel do worker e da API; nenhuma regra nova em `infra/observability/`.
B. Um alerta quando as recusas por `BOT_CONFLICT` passarem de um limite.
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
