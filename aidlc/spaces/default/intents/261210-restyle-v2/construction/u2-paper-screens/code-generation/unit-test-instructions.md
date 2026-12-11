# Instruções de teste — U2 `u2-paper-screens`

Base: `code-generation-plan.md` (contrato de testes `custom`, estratégia `Standard`, piso de 80%), `construction/u2-paper-screens/nfr-design/performance-design.md` e `security-design.md` e `team.md` (Testing Posture).

## Ferramentas

- Jest 30 com Testing Library e `jest-environment-jsdom`, já configurados em `apps/web/jest.config.ts` e `apps/web/jest.setup.ts`.
- Os specs de Playwright de hoje, rodados pelo `scripts/verify.sh`, sem spec novo.
- Nenhuma configuração nova de teste; o `coverageThreshold.global.lines = 80` e o `collectCoverageFrom` não mudam.

## Comandos desta Unit

Linha de base e testes da Unit (só as pastas desta Unit):

```
pnpm --dir apps/web exec jest src/features/bots src/features/pnl src/features/account src/features/data-requests src/features/legal src/features/reacceptance src/features/auth/InviteScreen src/features/badge-variants.test.ts
```

Cobertura da Unit (o piso é global e conferido no Build and Test):

```
pnpm --dir apps/web exec jest --coverage src/features/bots src/features/pnl src/features/account src/features/data-requests src/features/legal src/features/reacceptance
```

Specs de ponta a ponta das telas da U2 (com o ambiente do `verify.sh` de pé; a prova do ponto de controle é o run do `ci` do commit):

```
pnpm --dir apps/web exec playwright test e2e/u5-bots-decision e2e/u7-ledger-pnl e2e/data-requests e2e/legal-documents e2e/reacceptance e2e/zz-paper-real-unico e2e/zz-bot-deletion e2e/zz-u2-screen-width
```

## O que testar (5 a 8 por componente)

| Componente | Testes |
|---|---|
| `BotStateBadge` | um caso por estado (DRAFT, VALIDATED, ACTIVE, PAUSED, CLOSING_PENDING, STOPPED) com variante e texto; excluído em `neutral`; valor fora do mapa em `neutral`; `data-testid` repassado (`bots-state-<id>` e `bot-state`); só o texto, sem prefixo |
| `DataRequestStatusBadge` | um caso por estado (RECEIVED, AWAITING_VERIFICATION, IN_PROGRESS, DONE, REFUSED); fora do mapa em `neutral`; `data-testid` repassado |
| `unknown` em `BotList`, `SignedValue`, `PnlModeBlock`, `LastCycleTokens` | selo neutro com o texto de hoje e o motivo; `whitespace-normal` e `[overflow-wrap:anywhere]`; `data-testid` e `data-status="UNKNOWN"` onde existem hoje; nunca zero |
| `PnlDeletedRow` | selo "Excluído" em `neutral`; `data-deleted="true"` |
| `PnlModeBlock`, `ComparisonView` | um cartão por modo; aviso só no Simulado; nenhuma soma entre os modos (testes de hoje) |
| `LegalPage`, `ReacceptanceScreen` | botão "Tema escuro" no cabeçalho, antes do h1; texto legal e "Nesta página" sem mudança (testes de hoje) |
| `badge-variants.test.ts` | falha com `variant="state"`, `variant='simulated'`, `variant={x ? 'unknown' : …}` e `badgeVariants({ variant: 'state' })` num texto de exemplo; passa nos arquivos da Unit |

## Simulações

- A API do convidado: os mocks e as fixtures de hoje de cada feature (`features/bots/fixtures.ts`, `features/pnl/fixtures.ts`, `features/legal/fixtures.ts`).
- O tema: nenhum mock novo; o `ThemeToggle` da U1 lê o `<html>` do jsdom.
- Nenhum acesso à rede; nenhum relógio novo.

## Dados de teste

Nenhum dado de carteira, mint ou pessoa real. As telas usam as fixtures de hoje.
