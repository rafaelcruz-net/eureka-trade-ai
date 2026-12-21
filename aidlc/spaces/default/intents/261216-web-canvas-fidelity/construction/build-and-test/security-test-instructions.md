# Instruções de testes de segurança — intent `261216-web-canvas-fidelity`

Os NFRs de segurança das quatro Units cobrem: CSP estrita sem estilo inline, isolamento entre contas nas leituras novas, listas fechadas de parâmetros e de rotas, modos PAPER e REAL nunca somados, dado ausente como `unknown`, saque sempre disponível e só para a carteira principal, dinheiro do REAL só por `money.ts`, textos só do catálogo e o visual do `apps/admin` sem mudança.

## Varreduras automáticas (CI)

| Ferramenta | Onde | Regra |
|---|---|---|
| Gitleaks (histórico e árvore), CodeQL (Java e TypeScript), OWASP Dependency-Check, `pnpm audit` dos dois apps | workflow `security` | Crítico ou Alto bloqueia; Médio avisa; exceções só em `security/exceptions.yml` com validade de até 90 dias |
| Gitleaks | hook `.githooks/pre-commit` | bloqueia commit com segredo |
| ESLint (`react/forbid-dom-props`, `react/forbid-component-props`, `react/no-danger`, regras do REAL) | CI `frontend` e `admin` | nada de `style`, `dangerouslySetInnerHTML` só no script do tema, `BigInt`/`toFixed`/`Math.round` proibidos nas pastas do REAL |
| `check:bundle` (`guest-bundle-test.mjs`) | CI `frontend` | nenhuma rota administrativa no build do convidado |

Run `security` 50193142239 no SHA `af02447`: verde.

## Testes de segurança que leem o código ou a rota

| Risco | Testes |
|---|---|
| CSP e estilo inline | `canvas-fidelity-slice` (5 casos, nos dois temas), `csp-radix` (5), `u3-real-csp` (6), `zz-pnl-chart`; Jest do diálogo do canvas e das telas sem atributo `style` |
| Isolamento entre contas | `LastPaperExecutionByBotIT`, `LastConfirmedRealOrderByBotIT`, `BotListLastOrderIT`, `PaperEquityQueryIT`, `PaperEquityControllerIT`, `PnlRoutesU3IT`, `AccountRouteIT`, `RouteRegistryTest` (teste negativo de cada rota) |
| Parâmetros fora da lista (`userId`, `tenantId`) | `PnlRoutesU3IT.aUserIdOrATenantIdIsRefusedOnTheRoutesOfThePnlAndOfTheLedger`, `U7ContractsTest`, `PaperEquityControllerIT` |
| Janela anterior inválida → 400 `ProblemDetail` | `PnlWindowsPreviousWindowTest`, `PnlRoutesU3IT` |
| Modos nunca somados | `NeverSumModesArchitectureTest`, `PnlNoThirdNumberTest`, `zz-paper-real-unico` (caso C4) |
| `unknown` nunca zero | `PaperEquityCalculatorTest`, `PeriodTotalsTest`, `PaperPeriodComparisonIT`, Jest do painel, do P&L e do scanner |
| Saque (NFR5.3 da U4) | `DepositWithdrawScreen.test.tsx` (com os 4 guardas escritos antes da mudança), `real-bot-wallet`, `real-ui`, `u3-real-csp` |
| Dinheiro do REAL | `money.test.ts`, `real-lint.test.ts` (lista fechada de dependências), ESLint do REAL |
| Textos e termos proibidos | `prohibited-terms.test.ts` (web e admin) |
| Admin sem mudança visual | `parity.test.ts`, `theme.test.ts`, `font-guard.test.ts` do admin |

## Como rodar localmente

```bash
# em apps/web
npx --no-install jest src/features/real src/app src/components/ui/canvas
npx --no-install eslint .
# em apps/admin
npx --no-install jest src/lib/theme src/app/font-guard.test.ts src/app/theme.test.ts
```

Os ITs do backend rodam com `sh apps/api/mvnw -f apps/api/pom.xml -B -ntp verify` (CI `backend`).

## Fora do alcance

DAST, varredura de imagens e SBOM por release continuam candidatos (G1) e não fazem parte deste intent.
