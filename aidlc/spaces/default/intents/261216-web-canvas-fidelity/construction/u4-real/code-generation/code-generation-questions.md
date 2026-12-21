# Code Generation Plan Approval

AI-DLC writes this file when it asks you to approve the plan. To answer here
instead of in chat, write your answer after `[Answer]:` and tell me in chat when you are done.

## Plan Approval

Approve the code plan for u4-real?

- Builds: as cinco telas do REAL (visão geral, ativação, depósito e saque, modo, ordens com condicionais) refeitas a partir das pranchetas, nos dois temas, sem mudar a API, o TxSigner nem o saque; e ...
- Touches: `apps/web/src/features/real` (screens, components, `real-classes.ts`, `messages.ts`, testes Jest), os specs de `apps/web/e2e` que leem as telas do REAL e os registros do intent; nenhum arq...
- Tests: os testes de hoje do REAL ajustados às classes e à ordem das colunas, mais cerca de 20 testes Jest novos (saque com kill switch e sem saldo, leituras por tela, papéis e classes dos diálogos,...
- Entradas:
- `construction/u4-real/functional-design/`: functional-spec, rules BR4.1 a BR4.16, frontend-components e as perguntas Q1 a Q12;

Full plan: aidlc/spaces/default/intents/261216-web-canvas-fidelity/construction/u4-real/code-generation/code-generation-plan.md
Test instructions: aidlc/spaces/default/intents/261216-web-canvas-fidelity/construction/u4-real/code-generation/unit-test-instructions.md

[Approval Fingerprint]: sha256:v3:607870b084ccefd9da7a2de923f1f4f6f39fad92243f891b959d0f1e7d2be8ec
[Planned Source]: 65ef35822040ddde2d56828d98db90cec27266eba881e72563d716479a7eb091

- A. Approve Plan
- B. Request Changes
- C. I'll edit the files

[Answer]: A. Approve Plan
