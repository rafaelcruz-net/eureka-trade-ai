# NFR Requirements (U4 `u4-admin`) — Perguntas

Base: `inception/requirements-analysis/requirements.md` (NFR1 a NFR10), `construction/u4-admin/functional-design/` (BR4.1 a BR4.23), `inception/contract-design/contract-summary.md` e `aidlc/spaces/default/memory/team.md` ("Lista fechada de dependências": os pacotes de interface entram pelo nome exato, e um pacote novo de produção só entra com decisão registrada do responsável).

As metas da U1 valem para o admin sem mudança de número: tamanho do JavaScript com explicação acima de 20%, transições de até 200 ms, movimento reduzido, 360 px, navegadores e fontes. A CSP do admin não muda. Esta pergunta registra a decisão sobre os pacotes de produção do admin.

## Q1. [Segurança] Quais pacotes de produção entram no `apps/admin`?

Hoje as `dependencies` do admin são `next`, `react`, `react-dom` e os quatro pacotes do Wallet Standard.

A. Os mesmos pacotes de interface do web, nas mesmas versões exatas: `@radix-ui/react-dialog`, `@radix-ui/react-alert-dialog`, `@radix-ui/react-slot`, `@radix-ui/react-label`, `@radix-ui/react-separator`, `lucide-react`, `clsx`, `tailwind-merge` e `class-variance-authority`. O `get-nonce` não entra como dependência direta, porque a CSP do admin aceita estilo inline e o admin não precisa do `NonceProvider`. A lista fechada do `real-lint.test.ts` do admin passa a aceitar exatamente esses nomes e continua recusando o SDK Solana e qualquer biblioteca de transação (Recommended)
B. Os mesmos do web, inclusive o `get-nonce`, para os dois apps ficarem idênticos
X. Other (please specify)

[Answer]: A

## Consolidated Summary Confirmation

Does this all look correct before I generate the artifact?

- Looks correct
- Request changes

[Answer]: Looks correct
