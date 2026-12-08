# Instruções de teste — U3 `u3-web-real-screens`

Base: `code-generation-plan.md`, `construction/u3-web-real-screens/functional-design/frontend-components.md` ("Testes de componentes da Unit"), `construction/u3-web-real-screens/nfr-design/security-design.md` e o Testing Contract do plano (metodologia `custom`: esta Unit é toda "demais camadas", então cada camada é implementada e, em seguida, testada).

## Ferramentas (já existentes)

- **Jest 30** com Testing Library no `apps/web` (`apps/web/jest.config.ts`).
- **Playwright 1.56** para os specs de ponta a ponta (`apps/web/e2e/`).
- **ESLint 9** com as regras sem `style` e sem HTML cru da U1.

## Como rodar os testes desta Unit

Todos os comandos rodam na raiz do repositório.

**Jest do `apps/web` (todos os testes, porque a saída do `legacy.css` toca o app inteiro):**

```bash
corepack pnpm@10.18.3 --dir apps/web exec jest
```

Esse comando já roda antes do primeiro passo de teste do plano.

**Spec novo (Playwright, com o ambiente de pé pelo `verify.sh`):**

```bash
corepack pnpm@10.18.3 --dir apps/web exec playwright test e2e/u3-real-csp
```

**Specs de hoje das telas do REAL:**

```bash
corepack pnpm@10.18.3 --dir apps/web exec playwright test e2e/real-bot-wallet e2e/real-swap e2e/real-ops e2e/real-ui e2e/real-v1-exports e2e/real-v2-exits
```

**Lint, tipos, formatação e contrato:**

```bash
corepack pnpm@10.18.3 --dir apps/web exec eslint src e2e/u3-real-csp
corepack pnpm@10.18.3 --dir apps/web exec tsc --noEmit
corepack pnpm@10.18.3 --dir apps/web exec prettier --check src e2e/u3-real-csp
corepack pnpm@10.18.3 --dir apps/web run check:api
```

## Volume e cobertura

- **Estratégia Standard:** de 5 a 8 testes por componente novo ou reescrito:
  - teste de guarda do CSS;
  - avisos e estados do REAL;
  - abas e lista de ordens;
  - saque com o kill switch.
- **Piso:** 80% de linhas no Jest do `apps/web`, medido no job `frontend`, sem exclusão nova no `collectCoverageFrom`.
- **Testes de hoje:** continuam verdes. Um ajuste só é feito quando a marcação que o teste lê muda, conferindo o mesmo comportamento, e fica listado no `code-summary.md`.

## Mocks e dados

- **Dados:** as fixtures de hoje do REAL (`features/real/test-support.tsx`). Nenhuma carteira, mint ou chave real.
- **Teste de guarda:** lê arquivos de `src` com `fs`, sem rede.
