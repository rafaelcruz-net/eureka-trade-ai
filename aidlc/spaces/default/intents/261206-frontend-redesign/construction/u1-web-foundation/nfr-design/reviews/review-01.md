## Review

**Verdict:** READY
**Reviewer:** aidlc-architecture-reviewer-agent
**Date:** 2026-12-06T20:25:54Z
**Iteration:** 1
**Verdict Dictated:** no

### Findings

| ID | Severity | Location | Finding | Required action | Status |
|---|---|---|---|---|---|
| R-01 | Minor | aidlc/spaces/default/intents/261206-frontend-redesign/construction/u1-web-foundation/nfr-design/security-design.md > 1. Defesa em camadas, camada 2 (ESLint) | A camada 2 diz que o ESLint proíbe `style` com `react/forbid-dom-props` e `react/forbid-component-props`, mas nenhum teste prova que a regra dispara. O `apps/web/eslint.config.mjs` de hoje tem blocos que substituem as opções de `no-restricted-*`, e o `real-lint.test.ts` já usa amostras por stdin para provar cada proibição. Uma regra mal configurada (por exemplo `forbid-component-props` sem `forbid: ['style']`) passaria na CI sem ser notada. | Acrescentar ao `real-lint.test.ts` (ou a um teste irmão) uma amostra com `<div style={...}>` e outra com `<Componente style={...}>` em `src/`, esperando as duas regras, como já é feito para `react/no-danger`. | New |
| R-02 | Minor | aidlc/spaces/default/intents/261206-frontend-redesign/construction/u1-web-foundation/nfr-design/security-design.md > 2. Fluxo do nonce e camada 3 | O desenho não diz como o `layout.tsx` lê o `x-nonce` nem onde o `setNonce` roda. O layout atual (`src/app/layout.tsx`) é síncrono e não lê cabeçalhos, e o `get-nonce` guarda o nonce numa variável de módulo. Chamar `setNonce` durante a renderização no servidor vazaria o nonce de um pedido para outro no mesmo processo. | Registrar no desenho que o layout passa a ser `async` e usa `await headers()`, e que o `setNonce` roda só no navegador (efeito do `NonceProvider`, nunca na renderização), com teste Jest de que nada é chamado no servidor. | New |
| R-03 | Minor | aidlc/spaces/default/intents/261206-frontend-redesign/construction/u1-web-foundation/nfr-design/security-design.md > 1. Defesa em camadas, camada 4 | A conferência de `style=` lê o HTML entregue pelo servidor das telas W1 a W3, mas painel e scanner dependem da sessão e provavelmente entregam só o esqueleto no servidor. O desenho não diz o que a prova cobre nessas telas, e a camada fica mais fraca do que parece. | Dizer qual HTML é lido em cada tela (por exemplo, o do esqueleto de carregamento, ou o DOM depois de logar) e aceitar a limitação por escrito. | New |

### Validation Tool Results

| Tool | Result | Interpretation |
|---|---|---|
| (nenhuma ferramenta listada) | N/A | Conferência à mão no repositório. `src/middleware.ts` já devolve `style-src 'self' 'nonce-<n>'`, sem `'unsafe-inline'`, e `'unsafe-eval'` só em desenvolvimento, então o teste novo da camada 1 é viável. `src/middleware.test.ts` não tem hoje caso de `style-src` (o desenho os chama de "casos novos"). `real-lint.test.ts` usa `toEqual` exato sobre 7 `dependencies`, e o `package.json` tem exatamente essas 7. A lista nova do desenho (5 pacotes Radix, `lucide-react`, `clsx`, `tailwind-merge`, `class-variance-authority` e `get-nonce`) bate com `tech-stack-decisions.md` e com NFR4.1. As referências de requisitos (NFR3.x, NFR4.x), BR1.19 e BR1.20 resolvem. |

### Summary

O desenho em camadas da CSP (política fixada em teste, ESLint, nonce até o Radix, prova no navegador) é coerente com o middleware real, com a lista fechada de dependências e com os requisitos, e um desenvolvedor consegue implementá-lo. Restam três observações menores: prova da regra do ESLint, onde roda o `setNonce` e o alcance da leitura do HTML do servidor.
