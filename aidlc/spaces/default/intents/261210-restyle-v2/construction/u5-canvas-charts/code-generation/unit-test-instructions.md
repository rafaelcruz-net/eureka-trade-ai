# Instruções de teste — U5 `u5-canvas-charts`

Base: `code-generation-plan.md` (contrato de testes `custom`, estratégia `Standard`, piso de 80%) e `construction/u5-canvas-charts/functional-design/` (BR1.4: painel e scanner sem mudança de código).

## Ferramentas

- Jest com Testing Library, já configurado em `apps/web/jest.config.ts` e `apps/web/jest.setup.ts`.
- Nenhum spec novo nem configuração nova; o `coverageThreshold.global.lines = 80` e o `collectCoverageFrom` não mudam.

## Comandos desta Unit

Os testes do painel e do scanner, que provam que nada mudou nessas telas:

```
pnpm --dir apps/web exec jest src/features/dashboard src/features/scanner
```

Se o `corepack pnpm` desta máquina recusar o `packageManager` fixado, o mesmo comando roda pelos executáveis de `apps/web/node_modules/.bin/`.

## O que testar

Nenhum teste novo: a U5 não escreve código de aplicação (BR1.2 a BR1.4). Os testes de hoje do painel (`DashboardScreen.test.tsx`, `dashboard-layout.test.ts`, `lint-rules.test.ts`) e do scanner (`ScannerScreen.test.tsx`, `cells.test.tsx`) continuam verdes e sem mudança.

## Simulações e dados de teste

As de hoje, sem mudança. Nenhum dado de carteira, mint ou pessoa real.
