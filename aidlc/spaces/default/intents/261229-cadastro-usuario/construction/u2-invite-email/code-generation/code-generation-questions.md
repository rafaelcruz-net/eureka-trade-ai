# Code Generation Plan Approval

AI-DLC writes this file when it asks you to approve the plan. To answer here
instead of in chat, write your answer after `[Answer]:` and tell me in chat when you are done.

## Plan Approval

Approve the code plan for u2-invite-email?

- Builds: o e-mail da pessoa no convite: pedido na emissão direta, trazido da lista de espera, visível só enquanto o convite está aberto e apagado no uso, na revogação e em até 24 horas do vencimento...
- Touches: `apps/api` (convites, lista de espera, limpeza nova, contrato do admin), `apps/admin` (tela de convites e os dois diálogos de emissão), specs e capturas de `apps/web`, `docker-compose.yml`...
- Tests: cerca de 85 (uns 55 na API, 26 no admin, 4 da regra de alerta), mais casos novos em 3 specs de navegador
- Fontes, todas desta Unit ou da fase anterior: `functional-spec.md`, `rules.md`, `entities.md`, os documentos de `nfr-requirements/`, `nfr-design/` e `infrastructure-design/` com as revisões, `contr...
- **Ordem dos testes**, pelo Testing Contract no fim deste arquivo:

Full plan: aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u2-invite-email/code-generation/code-generation-plan.md
Test instructions: aidlc/spaces/default/intents/261229-cadastro-usuario/construction/u2-invite-email/code-generation/unit-test-instructions.md

[Approval Fingerprint]: sha256:v3:4ab2d80f5a7d0954253549ab63f062964821daecca5eb10506a790690a4e27db
[Planned Source]: f076045dfe6c5b2d017561cec733736c5f05e071df849ea22a8cf0b8c2642a93

- A. Approve Plan
- B. Request Changes
- C. I'll edit the files

[Answer]: A. Approve Plan
