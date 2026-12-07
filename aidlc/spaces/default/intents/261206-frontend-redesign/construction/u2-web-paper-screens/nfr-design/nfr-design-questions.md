# NFR Design (U2 `u2-web-paper-screens`) — Perguntas

Base:

- `construction/u2-web-paper-screens/nfr-requirements/` (NFR2.1, NFR3.7, NFR3.8, NFR4.6, NFR5.1, NFR6.2, NFR7.3, NFR8.2, NFR9.5 a NFR9.7, NFR10.2, NFR10.3) e a revisão dessa etapa;
- `construction/u2-web-paper-screens/functional-design/`;
- o desenho da U1 (`construction/u1-web-foundation/nfr-design/security-design.md`), cuja proteção da CSP continua valendo.

O spec da CSP da U1 lê o HTML do servidor só nas telas W1 a W3, e ele não muda nesta Unit. Esta pergunta fecha como as telas da U2 ganham a mesma conferência.

## Q1. [Segurança] Como provar que as telas W4 a W14 não trazem `style=` no HTML nem violação de CSP?

O ESLint só enxerga o código do projeto. Um atributo `style=` vindo do servidor seria bloqueado pela CSP em silêncio.

A. O spec novo `e2e/zz-u2-screen-width` (decidido na revisão dos requisitos), além da largura em 360 px, abre as 11 rotas da U2, escuta o evento `securitypolicyviolation` e os erros de CSP do console e lê o HTML entregue pelo servidor de cada rota, falhando em qualquer violação ou atributo `style=`, do mesmo jeito que o spec da CSP da U1 (Recommended)
B. Só o ESLint e os specs de hoje
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
