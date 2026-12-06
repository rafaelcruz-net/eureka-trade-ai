# NFR Requirements (U1 `u1-web-foundation`) — Perguntas

Base: `inception/requirements-analysis/requirements.md` (NFR3, NFR4, NFR6 a NFR10), `construction/u1-web-foundation/functional-design/`, `inception/contract-design/contract-summary.md` (C5) e `aidlc/spaces/default/memory/team.md`.

As metas já estão em números nos requisitos. Estas perguntas fecham as duas escolhas desta Unit que ainda não tinham sido confirmadas.

## Q1. [Segurança] O pacote `get-nonce` entra como dependência direta?

O revisor do desenho funcional notou que o `get-nonce` já vem por dentro do Radix. O `NonceProvider` vai importá-lo diretamente, então ele precisa estar no `package.json` e na lista fechada.

A. Sim: dependência direta, na mesma versão que o Radix já usa no lockfile, e acrescentada à lista fechada do `real-lint.test.ts` (Recommended)
B. Não: usar só a versão que vem por dentro do Radix, sem declarar
X. Other (please specify)

[Answer]: A

## Q2. [Segurança] Proibir também `dangerouslySetInnerHTML` pelo ESLint no `apps/web`?

A. Sim: a regra `react/no-danger` passa a dar erro, junto com a proibição de `style` (Recommended)
B. Não: basta a revisão de código
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
