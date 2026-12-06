# Units Generation — Perguntas

Base: `inception/domain-design/components.md` e `decisions.md`, `inception/requirements-analysis/requirements.md`, `inception/user-stories/stories.md` e o backlog de `ideation/scope-definition/intent-backlog.md` (B1 a B4).

Já estão decididos:

- a ordem das partes, B1 a B4 (Scope Definition, Q3);
- a fatia fina de ponta a ponta na B1 (Practices Discovery, Q8);
- não há implantação na nuvem neste trabalho; os apps continuam rodando localmente com o Docker Compose e a CI.

## Q1. [Arquitetura] Como dividir o trabalho em Units?

A. Uma Unit por parte do backlog, todas do tipo interface (`ui`):
   - **U1** `u1-web-foundation`: tema, componentes base, moldura e as telas entrar, painel e scanner, com o spec da CSP. É a fatia fina.
   - **U2** `u2-web-paper-screens`: as telas do PAPER no `apps/web`.
   - **U3** `u3-web-real-screens`: as telas do REAL e a saída do CSS antigo do `apps/web`.
   - **U4** `u4-admin`: todo o `apps/admin`.

   A qualidade comum (US5.1 e US5.2) vale em todas (Recommended)
B. Duas Units, uma por app
C. Uma Unit por história (16 Units)
X. Other (please specify)

[Answer]: A

## Q2. [Arquitetura] Quais Units dependem de quais?

A. Só as dependências reais:
   - U2 depende de U1, porque usa os componentes e a moldura do web;
   - U3 depende de U2, porque a saída do CSS antigo do web exige todas as telas do web migradas;
   - U4 depende só de U1, porque copia o tema e os componentes.

   A ordem de entrega é decidida no planejamento de entrega (Recommended)
B. Uma cadeia rígida, U1 → U2 → U3 → U4
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
