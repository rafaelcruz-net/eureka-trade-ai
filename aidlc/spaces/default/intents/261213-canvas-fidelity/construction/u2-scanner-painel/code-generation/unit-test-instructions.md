# Instruções dos testes de unidade — U2 `u2-scanner-painel`

Base: `code-generation-plan.md` desta pasta (Testing Contract, estratégia `standard`), `nfr-design/` (`performance-design.md`, `security-design.md`, `reliability-design.md`, `logical-components.md`), `functional-design/rules.md` (tabela "Casos afetados (BR6.1)") e `team.md` (Testing Posture, "Busca de token: testes obrigatórios por risco") [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## Ferramentas

- API: JUnit 5, AssertJ e Testcontainers (PostgreSQL com as migrações da aplicação) pelo Maven wrapper de `apps/api`, com a configuração de hoje (Surefire para os testes de unidade, Failsafe para os `*IT`, JaCoCo com piso de 80% de linhas nos dois juntos). Nenhuma configuração muda.
- `apps/web`: Jest com Testing Library, com a configuração de hoje; sem exclusão nova em `collectCoverageFrom` e com `coverageThreshold.global.lines = 80`.
- Carga: `node:test` do Node 24 (`.nvmrc`), sem servidor nem rede.
- Playwright só na CI, no `verify.sh` (jobs `smoke` e `e2e`). O `verify.sh` e os specs de ponta a ponta nunca rodam na máquina local (`project.md`, 2026-12-12); a suíte de capturas roda só no workflow `captures`, no fim do intent.
- Se o `pnpm` não estiver no PATH, usar os mesmos binários de `node_modules/.bin` dentro de `apps/web` (desvio já registrado na U1).

## Comandos desta Unit

Comando que precisa rodar antes do primeiro teste novo (passo 1 do plano), com os testes de hoje que a U2 alcança:

```bash
cd apps/api && ./mvnw -q -Dtest='ScannerQueryParserTest,ScannerCursorTest' test
pnpm --dir apps/web exec jest src/features/scanner/filters.test.ts src/features/scanner/ScannerScreen.test.tsx src/features/scanner/AssessmentPanel.test.tsx src/features/dashboard/DashboardScreen.test.tsx src/features/dashboard/dashboard-state.test.ts src/features/auth/origin.test.ts
node --test scripts/load/load-test-charts.test.mjs
```

Os testes da Unit, depois de criados, na API:

```bash
cd apps/api && ./mvnw -q -Dtest='ScannerQueryParserTest,ScannerCursorTest,JdbcMarketListingQueryBuildTest,GuestOpenApiContractTest,U7ContractsTest,RouteRegistryTest' test
cd apps/api && ./mvnw -q -Dit.test=ScannerSearchIT -Dtest=none -Dsurefire.failIfNoSpecifiedTests=false verify
```

No `apps/web`:

```bash
pnpm --dir apps/web exec jest src/features/scanner/filters.test.ts src/features/scanner/ScannerScreen.test.tsx src/features/scanner/ScannerFiltersForm.test.tsx src/features/scanner/ScannerTable.test.tsx src/features/scanner/AssessmentPanel.test.tsx src/features/scanner/cells.test.tsx src/features/dashboard/DashboardScreen.test.tsx src/features/dashboard/dashboard-state.test.ts src/features/auth/origin.test.ts src/features/auth/LoginScreen.test.tsx src/features/auth/session.test.tsx src/content/prohibited-terms.test.ts src/middleware.test.ts
pnpm --dir apps/web run check:api
```

Na carga:

```bash
node --test scripts/load/load-test-charts.test.mjs
node --test 'scripts/load/*.test.mjs'
```

O piso de 80% é conferido com a suíte inteira de cada parte, que é o comando da CI; ele também roda localmente antes do push (passo 19):

```bash
cd apps/api && ./mvnw verify
pnpm --dir apps/web exec jest --coverage
```

Os testes de paridade e de lista fechada que a U2 alcança rodam antes do push sem mudança: `apps/web/src/app/theme.test.ts`, `apps/web/src/app/font-guard.test.ts`, `apps/admin/src/lib/theme/parity.test.ts`, `real-lint.test.ts` e `lint-rules.test.ts` dos dois apps.

## Volume e cobertura

- Estratégia `Standard`: de 5 a 8 testes por componente. Componentes da U2: `ScannerQueryParser` (busca), `ScannerCursor` (digest), o `build` do `JdbcMarketListingQuery`, `ScannerSearchIT` (fronteira com o banco), `filters.ts`, `ScannerFiltersForm`, `ScannerScreen`, `ScannerTable`, `AssessmentPanel`, `origin.ts`, o loader e o cartão do painel e o cenário `charts`.
- Os testes obrigatórios por risco da busca: lista fechada e contrato, começo do símbolo e mint exato com resultado conhecido, termo inválido com 400 `ProblemDetail`, o termo no `filtersDigest`, isolamento entre contas, `unknown` nunca achado.
- Nenhum caso existente é apagado; os ajustes seguem a tabela BR6.1 e entram na lista do resumo da Unit.
- Piso de 80% de linhas no backend (JaCoCo) e no `apps/web` (Jest), sem reduzir o piso nem acrescentar exclusão.

## Simulações e dados de teste

- API: o `ScannerSearchIT` semeia tokens próprios com símbolos e mints fictícios (nunca carteira nem mint real), inclusive um token de símbolo `unknown` e um com campo `unknown`; relógio injetável, sem `now()` direto.
- `apps/web`: o cliente da API é simulado como nos testes de hoje (`listTokens`, `getAssessment`); o `next/navigation` é simulado para conferir que `push`/`replace` nunca levam `search`; temporizadores falsos do Jest para os 5 s do fallback e o prazo do 429.
- Carga: as funções puras (`scannerListRead`, `scannerSearchTerms`, `chartsDurationProblem`, a montagem do relatório) são testadas sem servidor, com respostas fixas.
- Nenhum teste usa rede real, devnet, mainnet nem chave real.

## Assumptions & Open Questions

None.
