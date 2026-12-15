# Code Generation Plan Approval

AI-DLC built this plan without asking because plan approval is off for this
piece of work. This file is the record and asks nothing; to look at a plan
before it is built, ask in chat.

## Plan Approval

Built without asking: plan approval is off for this piece of work (set by you).

- Builds: o campo opcional `selectionKind` no `BotSummary` (Q5), a lista de bots, o assistente PAPER em cinco etapas (o REAL com as páginas de hoje), o detalhe do bot com os cartões por modo, o P&L c...
- Touches: `apps/api` (`bots/application/BotSummaryView.java`, `openapi/openapi-guest.yaml` gerado, testes de contrato), `apps/web/src` (`lib/api/schema.d.ts` gerado, `features/bots`, `features/pnl`,...
- Tests: cerca de 95 testes novos ou ajustados (JUnit na API, Jest no web, specs de ponta a ponta só ajustados), 5 a 8 por componente, nenhum caso apagado, `verify.sh` com 111 casos ou mais, piso de ...
- Base: `construction/u3-resto-paper/functional-design/` (`rules.md` BR1.1 a BR9.7 com a tabela "Casos afetados (BR9.1)", `functional-spec.md` F1 a F9, `frontend-components.md`, `functional-design-qu...

Full plan: aidlc/spaces/default/intents/261213-canvas-fidelity/construction/u3-resto-paper/code-generation/code-generation-plan.md
Test instructions: aidlc/spaces/default/intents/261213-canvas-fidelity/construction/u3-resto-paper/code-generation/unit-test-instructions.md

[Approval Fingerprint]: sha256:v3:d621f1115c10a7475592ee4bef3ff18439016ec6b0ef57edd88c5f28b84040d1
[Planned Source]: 510d9d5348d254049fe181cc8212a6906b873d44b580da9e7e72a4eb8adaf41d


[Answer]: Plan approval off
