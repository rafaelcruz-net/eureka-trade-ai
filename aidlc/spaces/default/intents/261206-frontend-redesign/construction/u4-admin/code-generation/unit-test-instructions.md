# Instruções de teste — U4 `u4-admin`

Base: `code-generation-plan.md`, `construction/u4-admin/functional-design/frontend-components.md` ("Testes de componentes da Unit"), `construction/u4-admin/nfr-design/security-design.md` e o Testing Contract do plano (metodologia `custom`: esta Unit é toda "demais camadas", então cada camada é implementada e, em seguida, testada).

## Ferramentas (já existentes)

- **Jest 30** com `jest-environment-jsdom` e Testing Library no `apps/admin` (`apps/admin/jest.config.ts`), com o mock de `next/font/google` acrescentado ao `jest.setup.ts`.
- **Playwright 1.56** para os specs de ponta a ponta, que vivem em `apps/web/e2e/`.
- **ESLint 9** com `eslint-config-next` no admin.

## Como rodar os testes desta Unit

Todos os comandos rodam na raiz do repositório.

**Jest do admin (todos os testes, porque a Unit toca o admin inteiro):**

```bash
corepack pnpm@10.18.3 --dir apps/admin exec jest
```

Esse comando já roda antes do primeiro passo de teste do plano, porque o Jest do admin existe.

**Caso de paridade do tema no web:**

```bash
corepack pnpm@10.18.3 --dir apps/web exec jest src/app/theme.test.ts
```

**Spec novo (Playwright, com o ambiente de pé pelo `verify.sh`):**

```bash
corepack pnpm@10.18.3 --dir apps/web exec playwright test e2e/u4-admin-width
```

**Specs de hoje que passam pelo admin:**

```bash
corepack pnpm@10.18.3 --dir apps/web exec playwright test e2e/u8-admin-feedback e2e/real-ui e2e/real-ops e2e/anonymization e2e/data-requests e2e/zz-admin-default-filter
```

**Lint, tipos, formatação e contrato do admin:**

```bash
corepack pnpm@10.18.3 --dir apps/admin exec eslint src
corepack pnpm@10.18.3 --dir apps/admin exec tsc --noEmit
corepack pnpm@10.18.3 --dir apps/admin exec prettier --check src
corepack pnpm@10.18.3 --dir apps/admin run check:api
```

## Volume e cobertura

- **Estratégia Standard:** de 5 a 8 testes por componente novo ou reescrito:
  - componentes copiados (os mesmos testes do web);
  - `Dialog.tsx` e `AdminActionDialog`;
  - `AdminLayout`, `KillSwitchBanner`;
  - `theme.css` (contraste e paridade);
  - teste das durações.
- **Piso:** 80% de linhas no Jest do `apps/admin`, medido pela CI no job `admin`, sem exclusão nova no `collectCoverageFrom`.
- **Testes de hoje:** continuam verdes. Um ajuste só é feito quando a marcação que o teste lê muda (por exemplo, o `open` do `<dialog>` nativo), conferindo o mesmo comportamento, e fica listado no `code-summary.md`.

## Mocks e dados

- **`next/font/google`:** mock em `jest.setup.ts` que devolve `{ className, variable }` fixos, como no web.
- **Dados das telas:** as fixtures de hoje do admin. Nenhum dado real de carteira, convite ou pessoa.
