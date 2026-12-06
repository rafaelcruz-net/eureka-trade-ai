# User Stories — Plano e perguntas

Base: `inception/requirements-analysis/requirements.md` (FR1 a FR5, NFR1 a NFR10), `ideation/intent-capture/stakeholder-map.md`, `ideation/rough-mockups/user-flow.md`, `aidlc/spaces/default/codekb/eureka-trader-ai/business-overview.md` e `component-inventory.md`.

## Plano

- **Formato:** "Como [persona], quero [objetivo], para [benefício]", com critérios de aceite em Dado/Quando/Então, seguindo os critérios INVEST.
- **Prioridade:** MoSCoW, a partir dos requisitos. A fronteira do que entra primeiro é decidida no planejamento de entrega.
- **Rastreabilidade:** cada FR e NFR dos requisitos aponta para pelo menos uma história, ou é marcado como coberto mais adiante, com o motivo.

## Q1. [Produto] Quem são as personas?

A. Três:
   - o **convidado do beta**, que usa o `apps/web` só no PAPER;
   - o **fundador como usuário**, que usa o `apps/web` também no REAL;
   - o **fundador como administrador**, que usa o `apps/admin`.

   A troca de visual não cria persona nova (Recommended)
B. Duas: convidado e fundador, sem separar os papéis do fundador
C. Not yet defined
X. Other (please specify)

[Answer]: A

## Q2. [Produto] Como dividir as histórias?

A. Por parte da entrega (B1 a B4), com uma história por área de tela ou por padrão comum (tema, navegação, tabelas, formulários, diálogos, estados), e não uma por tela. Cada história leva os critérios que valem para as telas dela (Recommended)
B. Uma história por tela (37 histórias de tela, mais as da base)
C. Por persona
X. Other (please specify)

[Answer]: A

## Q3. [Qualidade] Os critérios que valem para todas as telas (specs sem mudança, CSP, 360 px, contraste, foco, movimento, navegadores) ficam onde?

A. Numa história própria de "qualidade comum" (Must), que toda parte precisa cumprir, e cada história de tela cita essa história em vez de repetir os critérios (Recommended)
B. Repetidos em cada história
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
