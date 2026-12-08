# NFR Requirements (U3 `u3-web-real-screens`) — Perguntas

Base: `inception/requirements-analysis/requirements.md` (NFR1 a NFR10), `construction/u3-web-real-screens/functional-design/` (BR3.1 a BR3.15), `inception/contract-design/contract-summary.md` e `aidlc/spaces/default/memory/team.md`.

As metas da U1 e da U2 valem para as telas do REAL sem mudança de número: CSP, lista fechada, tamanho do JavaScript com explicação acima de 20%, movimento, 360 px, navegadores e fontes. Esta pergunta fecha a única escolha nova da Unit.

## Q1. [Segurança] A U3 acrescenta algum pacote de produção ao `apps/web`?

A. Nenhum pacote novo: as abas de ordens continuam próprias (Q1 do desenho funcional), e os componentes da U1 bastam. A lista fechada do `real-lint.test.ts` não muda; se a geração de código achar que precisa de um pacote, ela para e pergunta ao responsável (Recommended)
B. Liberar o `@radix-ui/react-tabs` para a tela de ordens
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
