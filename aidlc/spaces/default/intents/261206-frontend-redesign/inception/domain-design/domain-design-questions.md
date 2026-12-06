# Domain Design — Perguntas

Base: `inception/requirements-analysis/requirements.md`, `inception/user-stories/stories.md`, `inception/refined-mockups/design-system-mapping.md` e `mockups.md`, `inception/practices-discovery/team-practices.md`, `aidlc/spaces/default/codekb/eureka-trader-ai/architecture.md` e `component-inventory.md`.

Este trabalho não cria entidade de negócio nem regra nova. Os blocos são de interface: o tema, os componentes base, a moldura e as telas de cada app, além da CSP e da lista fechada de dependências.

## Q1. [Arquitetura] Como dividir os blocos?

A. Por app e por camada de interface, nesta ordem de dependência:
   1. o tema;
   2. os componentes base;
   3. a moldura;
   4. as telas.

   As telas continuam pertencendo às features de hoje (`features/bots`, `features/real` etc.). A CSP e a lista fechada de dependências ficam como blocos de proteção de cada app (Recommended)
B. Por área de funcionalidade (bots, REAL, scanner, admin), cada área com o próprio tema e os próprios componentes
X. Other (please specify)

[Answer]: A

## Q2. [Arquitetura] Como garantir que o arquivo de tema fica igual nos dois apps?

A. Um teste Jest em cada app lê o arquivo de tema do outro app no repositório e falha se os dois forem diferentes (Recommended)
B. Só a revisão de código
X. Other (please specify)

[Answer]: A

## Q3. [Arquitetura] Onde ficam os três componentes base dos diálogos?

A. Onde estão hoje (`features/bots/Dialog.tsx`, `features/real/components/ModalDialog.tsx` e `admin/src/components/Dialog.tsx`), cada um passando a usar o Radix por dentro. Os diálogos das telas e os testes continuam importando dos mesmos lugares (Recommended)
B. Unificar num único componente em `src/components/ui` de cada app, mudando os imports
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
