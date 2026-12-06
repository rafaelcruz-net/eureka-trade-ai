# NFR Design (U1 `u1-web-foundation`) — Perguntas

Base:

- `construction/u1-web-foundation/nfr-requirements/` (NFR3.x, NFR4.x, NFR6.1, NFR7.x, NFR8.1, NFR9.x, NFR10.1) e a revisão dessa etapa;
- `construction/u1-web-foundation/functional-design/`;
- `inception/contract-design/contract-summary.md` (C5);
- `apps/web/src/middleware.ts` e `middleware.test.ts`.

A revisão dos requisitos não funcionais mostrou duas brechas na proteção da CSP. Estas perguntas fecham as duas.

## Q1. [Segurança] Como garantir que ninguém afrouxe a CSP do `apps/web` sem perceber?

Hoje o teste do middleware só confere `unsafe-eval`. O spec da CSP só falha quando há uma violação, e uma CSP afrouxada não gera violação nenhuma.

A. Um teste Jest da função que monta a política (`buildCsp`) exige `style-src 'self' 'nonce-<n>'` exato e recusa `'unsafe-inline'` em `style-src` e em `script-src`. Ele falha na CI se alguém mudar a política (Recommended)
B. Só o spec da CSP, como está
X. Other (please specify)

[Answer]: A

## Q2. [Segurança] Como pegar um atributo `style=` vindo no HTML do servidor, que a CSP bloqueia em silêncio?

O ESLint só enxerga o código do projeto, e um componente de terceiros pode renderizar `style=` no servidor.

A. O spec da CSP também abre as telas W1 a W3, lê o HTML entregue pelo servidor e falha se achar algum atributo `style=` (Recommended)
B. Não conferir; aceitar que a conferência vale só para o que o spec abre
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
