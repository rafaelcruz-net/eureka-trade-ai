# Code Generation Plan Approval

AI-DLC writes this file when it asks you to approve the plan. To answer here
instead of in chat, write your answer after `[Answer]:` and tell me in chat when you are done.

## Plan Approval

Approve the code plan for u2-legal-texts?

- Builds: a versão 5 dos textos legais, com o pedido de convite na política, guardada em preparação (não aparece nem vale até o advogado confirmar), e a tabela de prazos do app seguindo a versão em v...
- Touches: `apps/api` (textos `terms/v5`, catálogo de retenção e a tabela da página da política), `apps/site/README.md` e `docs/api/u1-legal-documents.md`; nada muda nas telas, no banco, nos workflow...
- Tests: cerca de 20 novos na API e 6 arquivos de teste ajustados porque a regra mudou
- Fontes: `functional-spec.md`, `rules.md`, `entities.md` e `texto-para-o-advogado.md` desta Unit, `contract-summary.md` (C9), `unit-of-work.md`, `unit-of-work-story-map.md` e `requirements.md` (FR6)...
- **Ordem dos testes**, pelo Testing Contract no fim deste arquivo. A retenção e o aceite dos termos são dados pessoais, então os testes vêm antes do código em todos os passos de código. Eles falham ...
- Already changed before you approved: .aidlc-scratch/textos-u1.patch.

Full plan: aidlc/spaces/default/intents/261221-site-comercial/construction/u2-legal-texts/code-generation/code-generation-plan.md
Test instructions: aidlc/spaces/default/intents/261221-site-comercial/construction/u2-legal-texts/code-generation/unit-test-instructions.md

[Approval Fingerprint]: sha256:v3:14a90c11fc6845311c6e302afa026dabae98a84839a553e96134decedd329689
[Planned Source]: 4e61249164da4a904b079d0bac691d750e1c920ece21bd868dda2d9cc4343674

- A. Approve Plan
- B. Request Changes
- C. I'll edit the files

[Answer]: A. Approve Plan
