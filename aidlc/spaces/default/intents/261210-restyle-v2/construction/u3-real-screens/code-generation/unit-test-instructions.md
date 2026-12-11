# Instruções de teste — U3 `u3-real-screens`

Base: `code-generation-plan.md` (contrato de testes `custom`, estratégia `Standard`, piso de 80%), `construction/u3-real-screens/nfr-design/performance-design.md` e `security-design.md` e `team.md` (Testing Posture).

## Ferramentas

- Jest 30 com Testing Library e `jest-environment-jsdom`, já configurados em `apps/web/jest.config.ts` e `apps/web/jest.setup.ts`.
- Os specs de Playwright de hoje, rodados pelo `scripts/verify.sh`, sem spec novo.
- Nenhuma configuração nova de teste; o `coverageThreshold.global.lines = 80` e o `collectCoverageFrom` não mudam.

## Comandos desta Unit

Linha de base e testes da Unit:

```
pnpm --dir apps/web exec jest src/features/real src/components/ui/badge-alert.test.tsx src/features/badge-variants.test.ts
```

Verificação de tipos, que pega qualquer uso restante de uma variante removida do selo em todo o `apps/web`:

```
pnpm --dir apps/web exec tsc --noEmit
```

Cobertura (o piso é global e conferido no Build and Test):

```
pnpm --dir apps/web exec jest --coverage
```

Specs de ponta a ponta das telas da U3 (com o ambiente do `verify.sh` de pé; a prova do ponto de controle é o run do `ci` do commit):

```
pnpm --dir apps/web exec playwright test e2e/real-ui e2e/u3-real-csp e2e/real-bot-wallet e2e/real-ops e2e/real-swap e2e/real-v1-exports e2e/real-v2-exits e2e/zz-paper-real-unico e2e/zz-real-close-delete e2e/zz-real-discovery
```

## O que testar (5 a 8 por componente)

| Componente | Testes |
|---|---|
| `money.ts` (`signOfLamports`) | positivo → `gain`; negativo → `loss`; zero → `zero`; `lamportsSign(texto)` com os casos de hoje, agora passando pela nova; escritos antes do código |
| `OrderStateBadge` | um caso por estado (oito) com a classe do par do selo, o símbolo e o texto; fora do mapa em `neutral` com o código cru; valor reservado só no `AMBIGUOUS`; `testId` repassado; chaves do mapa iguais às de `realMessages.orderStates` |
| `badge.tsx` | os casos de hoje das seis variantes continuam; sai o caso dos sinônimos |
| `badge-variants.test.ts` | passa a varrer `features/real` e passa nos arquivos da Unit |
| `RealPnlCard` | `text-gain` no ganho; `text-loss` na perda; cor normal no zero e no `unknown`; `font-mono`; texto de hoje sem seta |
| `ModeSelector` | rádio nativo dentro do cartão de opção; classes de destaque; "(atual)" de hoje (testes de hoje) |
| `OrdersTabs` | trilho segmentado com `tablist`, `tab` e `tabpanel` de hoje |
| `DepositWithdrawScreen` | saque visível e habilitado com o kill switch acionado (teste de hoje, sem mudança) |

## Simulações

- A API do convidado: os mocks e as fixtures de hoje do REAL (`features/real/test-support.tsx`: `realApi`, `walletDto`, `orderDto`, `problem`, `RealProviders`).
- A navegação: o mock de `next/navigation` que os testes de hoje usam.
- O tema: nenhum mock novo.
- Nenhum acesso à rede; nenhum relógio novo.

## Dados de teste

Nenhum dado de carteira, mint ou pessoa real. As telas usam as fixtures de hoje do REAL.
