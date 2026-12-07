# Code Generation Plan Approval

AI-DLC writes this file when it asks you to approve the plan. To answer here
instead of in chat, write your answer after `[Answer]:` and tell me in chat when you are done.

## Plan Approval

Approve the code plan for u2-web-paper-screens?

- Troca o visual das telas PAPER do `apps/web` (W4 a W14: bots, P&L, conta, convite, novo aceite, termos e privacidade) para o Tailwind e os componentes da U1, sem mudar textos, rotas, chamadas à API...
- O detalhe do bot fica numa página só, com uma barra de atalhos no lugar das abas; a lista de bots vira tabela; nenhum pacote entra.
- Prova as telas com um spec novo `e2e/zz-u2-screen-width` (360 px, CSP e `style=`), que o responsável acrescenta ao fim do `verify.sh`, e investiga o teste instável D-U1-1.
- Base:
- `construction/u2-web-paper-screens/functional-design/`: `functional-spec.md`, `frontend-components.md`, `rules.md` (BR2.1 a BR2.21);

Full plan: aidlc/spaces/default/intents/261206-frontend-redesign/construction/u2-web-paper-screens/code-generation/code-generation-plan.md
Test instructions: aidlc/spaces/default/intents/261206-frontend-redesign/construction/u2-web-paper-screens/code-generation/unit-test-instructions.md

[Approval Fingerprint]: sha256:v3:3fa2a6fd9cb281f3b408c09a4ff0f570006ea88c42f16673313e87022cba930b
[Planned Source]: ba6938cd799a6ce05bbe4eedbedd38ec8f40a877ae013666178665cf06b868f2

- A. Approve Plan
- B. Request Changes
- C. I'll edit the files

[Answer]: A. Approve Plan
