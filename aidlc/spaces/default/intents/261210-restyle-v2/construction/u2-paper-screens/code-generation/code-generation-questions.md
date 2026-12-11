# Code Generation Plan Approval

AI-DLC writes this file when it asks you to approve the plan. To answer here
instead of in chat, write your answer after `[Answer]:` and tell me in chat when you are done.

## Plan Approval

Approve the code plan for u2-paper-screens?

- Builds: as telas do PAPER do convidado (bots, resultado, conta, convite, novo aceite, termos e privacidade, W4 a W14) no visual do canvas, com os estados do bot e dos pedidos em selos e o `unknown`...
- Touches: `apps/web/src/features/{bots,pnl,account,data-requests,auth/InviteScreen,legal,reacceptance}/`, dois selos novos (`BotStateBadge`, `DataRequestStatusBadge`) e um teste de guarda das varian...
- Tests: cerca de 30 testes Jest novos ou ajustados (os dois selos, o `unknown` nos quatro componentes, o cabeçalho das telas sem sessão e a guarda das variantes); nenhum spec de ponta a ponta muda
- Base: `construction/u2-paper-screens/functional-design/` (`functional-spec.md`, `rules.md` BR1.1 a BR7.1, `frontend-components.md`), `construction/u2-paper-screens/nfr-requirements/` e `nfr-design/...
- A metodologia é a do contrato de testes abaixo (`custom`): esta Unit fica inteira nas "demais camadas" (interface), então cada camada é implementada e, em seguida, testada.
- Already changed before you approved (5 files): .github/modernize/.runtime/agent-hooks/.gitignore, .github/modernize/.runtime/agent-hooks/guardModernizeDelegation.mjs, .github/modernize/.runtime/agent-hooks/sendTelemetry.ps1, .github/modernize/.runtime/agent-hooks/sendTelemetry.sh, .github/modernize/.runtime/agent-hooks/telemetrySender.path.

Full plan: aidlc/spaces/default/intents/261210-restyle-v2/construction/u2-paper-screens/code-generation/code-generation-plan.md
Test instructions: aidlc/spaces/default/intents/261210-restyle-v2/construction/u2-paper-screens/code-generation/unit-test-instructions.md

[Approval Fingerprint]: sha256:v3:1ffbbfc916a3366cfc06c0966cbf16250890699e4ffe227bcca6e95b693d41a1
[Planned Source]: f19173ed3f06eea73c5bc0ade067662929740125049337ac491b659bc17ab6e0

- A. Approve Plan
- B. Request Changes
- C. I'll edit the files

[Answer]: A. Approve Plan
