# NFR Design (U4 `u4-admin`) — Perguntas

Base: `construction/u4-admin/nfr-requirements/` (NFR2.2, NFR3.9, NFR3.10, NFR4.7 a NFR4.10, NFR5.2, NFR6.3, NFR7.4, NFR8.3, NFR9.8 a NFR9.11, NFR10.4), `construction/u4-admin/functional-design/` (BR4.17: spec novo `e2e/u4-admin-width`) e `apps/admin/src/middleware.ts`.

A CSP do admin aceita estilo inline, mas os scripts continuam só com o nonce. Esta pergunta fecha o que o spec novo confere além da largura.

## Q1. [Segurança] O spec `e2e/u4-admin-width` também confere a CSP no navegador?

A. Sim: além da largura em 360 px, o spec escuta o evento `securitypolicyviolation` e os erros de CSP do console nas telas A1 a A17 e no menu em painel, e falha em qualquer violação (por exemplo, um script sem nonce). Ele não procura `style=` no HTML, porque a CSP do admin aceita estilo inline e o ESLint já proíbe `style` no código (Recommended)
B. Não: o spec confere só a largura
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
