# Code Generation Plan Approval

AI-DLC writes this file when it asks you to approve the plan. To answer here
instead of in chat, write your answer after `[Answer]:` and tell me in chat when you are done.

## Plan Approval

Approve the code plan for u4-account-standing?

- Builds: no servidor, o cadastro de quem já tem conta: a pessoa completa os dados com a sessão aberta; enquanto falta o cadastro, ou se ele foi recusado, só passam o saque e as ações de saída; com a...
- Touches: `apps/api` (cadastro, trava de rotas, barreiras de compra, ordens REAL, ciclo dos bots, painel ao vivo, posições, exclusão, contrato), migração `0041`, tipos e dois textos de `apps/web`, `...
- Tests: cerca de 150 (uns 140 na API, 4 no app, 2 na carga e 4 da regra de alerta); nenhum spec de navegador novo, os de hoje precisam continuar passando com a trava ligada
- Fontes, todas desta Unit ou da fase anterior: `functional-spec.md`, `rules.md`, `entities.md`, os documentos de `nfr-requirements/`, `nfr-design/` e `infrastructure-design/` com as revisões, `contr...
- **Ordem dos testes**, pelo Testing Contract no fim deste arquivo:

Full plan: aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u4-account-standing/code-generation/code-generation-plan.md
Test instructions: aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u4-account-standing/code-generation/unit-test-instructions.md

[Approval Fingerprint]: sha256:v3:113cb7bb399272368bb1934a80a0b7460820525372b2d6837dff670e1cf426b4
[Planned Source]: a7d2003213f9c535539499276397120daa1eda34f1131fd2fd8bc24f840558c2

- A. Approve Plan
- B. Request Changes
- C. I'll edit the files

[Answer]: A. Approve Plan
