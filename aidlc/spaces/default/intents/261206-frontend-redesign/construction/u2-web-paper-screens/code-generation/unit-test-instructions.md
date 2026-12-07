# Instruções de teste — U2 `u2-web-paper-screens`

Base: `code-generation-plan.md`, `construction/u2-web-paper-screens/functional-design/frontend-components.md` ("Testes de componentes da Unit"), `construction/u2-web-paper-screens/nfr-design/security-design.md` e o Testing Contract do plano (metodologia `custom`: esta Unit é toda "demais camadas", então cada camada é implementada e, em seguida, testada).

## Ferramentas (já existentes)

- **Jest 30** com `jest-environment-jsdom` e Testing Library, por `next/jest` (`apps/web/jest.config.ts`), com o mock de `next/font/google` da U1.
- **Playwright 1.56** para os specs de ponta a ponta (`apps/web/e2e/`).
- **ESLint 9** com `eslint-config-next` e as regras sem `style` e sem HTML cru da U1.

## Como rodar os testes desta Unit

Todos os comandos rodam na raiz do repositório.

**Testes de componentes da U2 (Jest):**

```bash
corepack pnpm@10.18.3 --dir apps/web exec jest src/features/bots src/features/pnl src/features/account src/features/auth/InviteScreen.test.tsx src/features/data-requests src/features/reacceptance src/features/legal src/features/real/real-lint.test.ts src/app
```

Esse comando já roda antes do primeiro passo de teste do plano, porque o Jest e os testes de hoje existem. Os arquivos novos (o teste do `DetailShortcuts` e o teste das durações) entram nele à medida que são criados.

**Spec novo (Playwright, com o ambiente de pé pelo `verify.sh`):**

```bash
corepack pnpm@10.18.3 --dir apps/web exec playwright test e2e/zz-u2-screen-width
```

**Specs de hoje das telas da U2:**

```bash
corepack pnpm@10.18.3 --dir apps/web exec playwright test e2e/u5-bots-decision e2e/u7-ledger-pnl e2e/u3-identity-access e2e/legal-documents e2e/reacceptance e2e/data-requests e2e/zz-paper-real-unico e2e/zz-discovery-paper e2e/zz-bot-deletion
```

**Lint, tipos e formatação:**

```bash
corepack pnpm@10.18.3 --dir apps/web exec eslint src/features/bots src/features/pnl src/features/account src/features/auth src/features/data-requests src/features/reacceptance src/features/legal src/app e2e/zz-u2-screen-width
corepack pnpm@10.18.3 --dir apps/web exec tsc --noEmit
corepack pnpm@10.18.3 --dir apps/web exec prettier --check src/features/bots src/features/pnl src/features/account src/features/auth src/features/data-requests src/features/reacceptance src/features/legal src/app e2e/zz-u2-screen-width
```

## Volume e cobertura

- **Estratégia Standard:** de 5 a 8 testes por componente novo ou reescrito:
  - `DetailShortcuts`;
  - lista de bots em tabela (`BotList`/`BotRow`);
  - passos do assistente (`BotWizard`);
  - partes do `BotDetail`;
  - blocos do P&L e `SignedValue`;
  - `LegalDocument` com índice;
  - teste das durações.
- **Piso:** 80% de linhas no Jest do `apps/web`, medido pela CI no job `frontend` (`jest --coverage`), sem exclusão nova no `collectCoverageFrom`.
- **Testes de hoje:** continuam verdes. Um ajuste só é feito quando a marcação que o teste lê muda (por exemplo, `li` → `tr`), conferindo o mesmo comportamento, e fica listado no `code-summary.md`.

## Mocks e dados

- **Dados das telas:** as fixtures de hoje (`features/bots/fixtures.ts`, `features/pnl/fixtures.ts`, `features/legal/fixtures.ts`). Nenhum dado real de carteira ou de token.
- **Movimento reduzido:** `window.matchMedia` simulado nos testes do `DetailShortcuts` para os dois casos.
- **Rolagem:** `Element.prototype.scrollIntoView` simulado (o jsdom não o implementa), conferindo o `behavior` recebido.
