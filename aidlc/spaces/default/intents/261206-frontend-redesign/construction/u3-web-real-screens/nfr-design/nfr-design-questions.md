# NFR Design (U3 `u3-web-real-screens`) — Perguntas

Base: `construction/u3-web-real-screens/nfr-requirements/` (NFR1.1, NFR2.3, NFR3.11, NFR3.12, NFR4.11, NFR5.3, NFR6.4, NFR7.5, NFR8.4, NFR9.12 a NFR9.15, NFR10.5, NFR10.6), `construction/u3-web-real-screens/functional-design/` (BR3.9 a BR3.11) e `apps/web/src/app/globals.css`.

O teste de guarda (BR3.10) impede a volta do `legacy.css` e das classes antigas. Esta pergunta fecha como a camada base do `globals.css` fica protegida.

## Q1. [Qualidade] Como garantir que o `globals.css` não volte a ter CSS escrito à mão?

A. O mesmo teste de guarda lê o `globals.css` e falha se ele tiver qualquer coisa além de `@import`, `@layer` com a ordem `theme, base, components, utilities` e regras dentro de `@layer base` feitas só de `@apply` (sem declaração de propriedade escrita à mão, como `color:` ou `padding:`), com uma exceção listada: a regra global de `:focus-visible` da U1 (Recommended)
B. Só a revisão de código
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
