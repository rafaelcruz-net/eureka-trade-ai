# Instruções de teste — U1 `u1-web-foundation`

Base: `code-generation-plan.md`, `construction/u1-web-foundation/functional-design/frontend-components.md` ("Testes de componentes da Unit"), `construction/u1-web-foundation/nfr-design/security-design.md` e o Testing Contract do plano (metodologia `custom`: esta Unit é toda "demais camadas", então cada camada é implementada e, em seguida, testada).

## Ferramentas (já existentes)

- **Jest 30** com `jest-environment-jsdom` e Testing Library, por `next/jest` (`apps/web/jest.config.ts`). O `next/jest` já trata os imports de CSS e de fontes nos testes; o `next/font/google` ganha, além disso, um mock em `apps/web/jest.setup.ts`, para nenhum teste depender de rede.
- **Playwright 1.56** para os specs de ponta a ponta (`apps/web/e2e/`).
- **ESLint 9** com `eslint-config-next`; o `real-lint.test.ts` roda o ESLint por stdin para provar que cada regra dispara.

## Como rodar os testes desta Unit

Todos os comandos rodam na raiz do repositório e só cobrem os arquivos desta Unit.

**Testes de componentes e de segurança da U1 (Jest):**

```bash
corepack pnpm@10.18.3 --dir apps/web exec jest src/app/theme.test.ts src/lib/csp src/middleware.test.ts src/components/ui src/components/shell src/features/bots src/features/real/components src/features/feedback src/features/auth/LoginScreen.test.tsx src/features/dashboard src/features/scanner src/features/real/real-lint.test.ts src/lib/shell.test.tsx
```

Esse comando já roda antes do primeiro passo de teste do plano, porque o Jest e a configuração existem hoje. Os arquivos novos entram nele à medida que são criados.

**Spec novo da CSP (Playwright, com o ambiente de pé pelo `verify.sh`):**

```bash
corepack pnpm@10.18.3 --dir apps/web exec playwright test e2e/csp-radix
```

**Specs de hoje das telas da U1:**

```bash
corepack pnpm@10.18.3 --dir apps/web exec playwright test e2e/u1-walking-skeleton e2e/u3-identity-access e2e/u4-discovery e2e/u9-dashboard
```

**Lint, tipos e formatação, limitados aos arquivos da Unit:**

```bash
corepack pnpm@10.18.3 --dir apps/web exec eslint src/app src/lib/csp src/components src/features/auth src/features/dashboard src/features/scanner src/features/bots/Dialog.tsx src/features/real/components/ModalDialog.tsx src/middleware.ts
corepack pnpm@10.18.3 --dir apps/web exec tsc --noEmit
corepack pnpm@10.18.3 --dir apps/web exec prettier --check src/app src/lib/csp src/components src/features/auth src/features/dashboard src/features/scanner
```

## Volume e cobertura

- **Estratégia Standard:** 5 a 8 testes por componente novo ou reescrito:
  - `NonceProvider`;
  - `Button`, `Badge`, `Alert`, `Card`, `Table`, `Skeleton`, `Sheet`, `Dialog`, `AlertDialog`, `Input`, `Label`, `Separator` e as classes dos controles nativos;
  - `AppShell`, `PrimaryNav`, `TopBar` e `Logo`;
  - `theme.css` (contraste e paridade);
  - `buildCsp` (casos novos).
- **Piso:** 80% de linhas no Jest do `apps/web`, medido pela CI no job `frontend` (`jest --coverage`). Os componentes de `src/components/ui` contam na cobertura, e nenhuma exclusão nova entra no `collectCoverageFrom`.
- **Testes de hoje:** os testes de `LoginScreen`, `DashboardScreen`, `ScannerScreen`, diálogos e `AppShell` continuam verdes. Um ajuste só é feito quando a marcação que o teste lê muda, conferindo o mesmo comportamento, e fica listado no `code-summary.md`.

## Mocks e dados

- **`next/font/google`:** mock em `jest.setup.ts` que devolve `{ className, variable }` fixos.
- **`get-nonce`:** `jest.mock('get-nonce')` nos testes do `NonceProvider`, para conferir quantas vezes o `setNonce` é chamado e com que valor.
- **Lado do servidor:** os testes do `NonceProvider` conferem que nada é chamado na renderização no servidor (`renderToString`), só no efeito do navegador.
- **Dados das telas:** as fixtures de hoje (`features/scanner/fixtures.ts`, `features/dashboard/test-support.ts`). Nenhum dado real de carteira ou de token.
- **Paridade do tema:** enquanto `apps/admin/src/app/theme.css` não existir, o caso fica `it.todo('liga na U4: theme.css igual ao do apps/admin')`.
