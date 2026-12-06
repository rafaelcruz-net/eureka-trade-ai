# Desenho de segurança — U1 `u1-web-foundation`

Base: `construction/u1-web-foundation/nfr-requirements/security-requirements.md` (NFR3.1 a NFR3.6, NFR4.1 a NFR4.5, NFR10.1), `nfr-design-questions.md` (Q1, Q2), `inception/contract-design/contract-summary.md` (C5), `construction/u1-web-foundation/functional-design/rules.md` (BR1.19, BR1.20) e `apps/web/src/middleware.ts`.

## 1. Defesa em camadas da política de conteúdo (CSP)

| Camada | O que garante | Onde | Falha quando |
|---|---|---|---|
| 1. Política fixada em teste | `buildCsp(nonce, apiOrigin, development)` devolve `style-src 'self' 'nonce-<n>'` exato; `style-src` e `script-src` nunca contêm `'unsafe-inline'`; `'unsafe-eval'` só em desenvolvimento, como hoje (Q1) | `apps/web/src/middleware.test.ts` (casos novos) | alguém afrouxa a política |
| 2. Código sem estilo inline | ESLint com `react/forbid-dom-props` e `react/forbid-component-props` proibindo `style`, e `react/no-danger` em erro | `apps/web/eslint.config.mjs` | um componente do projeto usa `style` ou HTML cru |
| 3. Nonce até o Radix | o layout lê `x-nonce` e renderiza o `NonceProvider`; ele chama `setNonce` do `get-nonce` uma vez e oferece `useNonce()`; nonce ausente é ignorado | `src/app/layout.tsx`, `src/lib/csp/NonceProvider.tsx` | o `<style>` da trava de rolagem sai sem nonce |
| 4. Prova no navegador | o spec novo da CSP abre o diálogo de feedback e o `Sheet` a 390 px, escuta `securitypolicyviolation` e os erros de CSP no console, e lê o HTML entregue pelo servidor das telas W1 a W3, falhando se achar atributo `style=` (Q2) | `apps/web/e2e/` (spec novo) | qualquer violação ou `style=` no HTML do servidor |

As camadas 1 e 2 rodam em toda mudança na CI (jobs `frontend`). As camadas 3 e 4 rodam no `verify.sh`, depois que o responsável acrescentar o spec novo.

## 2. Fluxo do nonce

```mermaid
sequenceDiagram
  participant B as Navegador
  participant M as middleware.ts
  participant L as layout.tsx (servidor)
  participant N as NonceProvider (cliente)
  participant R as Radix (trava de rolagem)
  B->>M: pedido
  M->>M: newNonce(); buildCsp(nonce,...)
  M->>L: x-nonce no pedido; CSP na resposta
  L->>B: HTML com NonceProvider nonce=n
  B->>N: hidratação
  N->>N: setNonce(n) uma vez
  B->>R: abre Dialog ou Sheet
  R->>B: injeta style com nonce=n
```

Em texto: o middleware gera o nonce e o põe na CSP da resposta e no cabeçalho `x-nonce` do pedido. O layout lê esse cabeçalho e passa o nonce ao `NonceProvider`. No navegador, o provider registra o nonce, e a trava de rolagem do Radix o usa no `<style>` que injeta.

## 3. Dependências

- **Lista fechada:** a lista de `dependencies` do `real-lint.test.ts` passa a ter as 7 de hoje mais, pelo nome exato:
  - `@radix-ui/react-dialog`, `@radix-ui/react-alert-dialog`, `@radix-ui/react-slot`, `@radix-ui/react-label` e `@radix-ui/react-separator`;
  - `lucide-react`, `clsx`, `tailwind-merge`, `class-variance-authority` e `get-nonce`.

  O teste continua recusando o SDK Solana e qualquer biblioteca de transação (NFR4.1, NFR4.2).
- **Versões:** são exatas, publicadas há mais de 5 dias. O `get-nonce` usa a mesma versão que o Radix já resolve.
- **Instalação:** pelo `pnpm install --frozen-lockfile` na CI. O `pnpm audit` do workflow `security` continua valendo (NFR4.3, NFR4.4).

## 4. Dados e segredos

- **O nonce é público:** vai no HTML de cada resposta e não precisa de proteção. Ele não é guardado nem registrado em log.
- **Nenhum segredo** em `NEXT_PUBLIC_*` nem no código do cliente (NFR4.5). O Gitleaks do pré-commit e da CI continua.
- **Nenhum campo de entrada novo:** os filtros do scanner continuam com a validação de hoje (`features/scanner/filters.ts`).

## 5. Fora desta Unit

- A CSP do `apps/admin` não muda (ADR-005).
- O Select e o Tooltip do Radix só entram com a ampliação do spec da CSP na Unit que os usar (BR1.20).
