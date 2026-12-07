# NFR Requirements (U2 `u2-web-paper-screens`) — Perguntas

Base: `inception/requirements-analysis/requirements.md` (NFR1 a NFR10), `construction/u2-web-paper-screens/functional-design/` (BR2.1 a BR2.21), `inception/contract-design/contract-summary.md` e `aidlc/spaces/default/memory/team.md`.

As metas da U1 (CSP, lista fechada, tamanho do JavaScript, movimento, 360 px, navegadores e fontes) valem para as telas da U2 sem mudança de número. Esta pergunta fecha a única escolha nova da Unit.

## Q1. [Segurança] A U2 acrescenta algum pacote de produção?

Com o detalhe do bot sem abas (Q1 do desenho funcional) e os controles dirigidos por testes continuando nativos, as telas da U2 se resolvem com os componentes que a U1 já copiou (`Card`, `Table`, `Badge`, `Alert`, `Skeleton`, `Dialog`, `AlertDialog`, `Input`, `Label`, `Separator`, `Button`).

A. Nenhum pacote novo: a lista fechada do `real-lint.test.ts` não muda na U2, e o spec da CSP não precisa de caso novo. Se a geração de código achar que precisa de um pacote, para e pergunta ao responsável (Recommended)
B. Liberar desde já o `@radix-ui/react-tooltip` e o `@radix-ui/react-select` para uso livre nas telas da U2
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
