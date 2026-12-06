# Code Generation Plan Approval

AI-DLC writes this file when it asks you to approve the plan. To answer here
instead of in chat, write your answer after `[Answer]:` and tell me in chat when you are done.

## Plan Approval

Approve the code plan for u1-web-foundation?

- Monta a base do novo visual no `apps/web`: Tailwind v4, tema único, componentes do shadcn/ui, diálogos base com o Radix, nonce da CSP até o Radix e a moldura nova.
- Migra as telas entrar, painel e scanner sem mudar textos, rotas, `data-testid` nem comportamento; as outras 17 telas seguem com o CSS antigo, que passa a ler as variáveis novas.
- Prova a CSP estrita com um teste do `buildCsp`, regras do ESLint com amostras e um spec novo de ponta a ponta, que o responsável acrescenta ao `verify.sh` antes do commit.
- Base:
- `construction/u1-web-foundation/functional-design/`: `functional-spec.md`, `frontend-components.md`, `rules.md` (BR1.1 a BR1.24);

Full plan: aidlc/spaces/default/intents/261206-frontend-redesign/construction/u1-web-foundation/code-generation/code-generation-plan.md
Test instructions: aidlc/spaces/default/intents/261206-frontend-redesign/construction/u1-web-foundation/code-generation/unit-test-instructions.md

[Approval Fingerprint]: sha256:v3:d4d04a5ec22b8e3e8383db7d36cd852fc7af1fcbdd973539eb1f6504bc40003d
[Planned Source]: 731c0c7d62d15e3ac5864958746595f24b73174365bb119dd69909b6a685e4f7

- A. Approve Plan
- B. Request Changes
- C. I'll edit the files

[Answer]: A. Approve Plan
