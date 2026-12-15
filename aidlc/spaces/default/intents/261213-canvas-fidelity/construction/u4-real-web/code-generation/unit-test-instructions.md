# Instruções dos testes de unidade — U4 `u4-real-web`

Base: `code-generation-plan.md` desta pasta (Testing Contract, estratégia `standard`), `nfr-design/` (`performance-design.md`, `security-design.md`, `logical-components.md`), `infrastructure-design/cicd-pipeline.md` (comandos antes do push), `functional-design/rules.md` (tabela "Casos afetados (BR8.1)") e `team.md` (Testing Posture) [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## Ferramentas

- `apps/web` e `apps/admin`: Jest com Testing Library, com a configuração de hoje; sem exclusão nova em `collectCoverageFrom` e com `coverageThreshold.global.lines = 80` em cada app. Nenhuma configuração muda.
- A API simulada `realApi()` de `apps/web/src/features/real/test-support.tsx` (um `jest.Mocked<GuestApi>`) conta as chamadas de cada método; `walletDto()`, `pnlDto` e `browserStorageText()` vêm do mesmo arquivo.
- Não há passo do Maven: a U4 não muda `apps/api` nem `apps/txsigner`; os jobs `backend`, `contract` e `txsigner` da CI só confirmam que nada mudou.
- Playwright só na CI, no `verify.sh` (jobs `smoke` e `e2e`). O `verify.sh`, os specs de ponta a ponta e a suíte `e2e-captures` nunca rodam na máquina local (`project.md`, 2026-12-12); as capturas rodam só no workflow `captures`, no fim do intent. Localmente, o Playwright só lista casos (`--list`), sem subir servidor.
- Se o `pnpm` não estiver no PATH, usar os mesmos binários de `node_modules/.bin` dentro de `apps/web` e `apps/admin` (desvio já registrado na U1).

## Comandos desta Unit

Linha de base, antes do primeiro teste novo (passo 1 do plano), com os testes de hoje que a U4 alcança:

```bash
pnpm --dir apps/web exec jest src/features/real src/components/shell/AppShell.test.tsx src/app/theme.test.ts src/lib/theme
pnpm --dir apps/admin exec jest src/lib/theme src/app/theme.test.ts
```

Contagem dos casos do `verify.sh` (passos 1 e 16), com as pastas copiadas das linhas 161 e 162 do `scripts/verify.sh`, sem mudar o script e sem subir servidor:

```bash
pnpm --dir apps/web exec playwright test --list <pastas das linhas 161 e 162 do scripts/verify.sh>
git diff --quiet <commit de partida> HEAD -- scripts/verify.sh apps/web/e2e && echo 'verify.sh e e2e sem mudança'
```

Os testes da Unit, depois de criados, no `apps/web`, por camada:

```bash
# Passo 3: marcas comuns do REAL e os lugares do selo fora do REAL
pnpm --dir apps/web exec jest src/features/real src/components/shell src/components/ui/badge-alert.test.tsx src/features/bots src/features/pnl
# Passo 4: contraste (web e admin)
pnpm --dir apps/web exec jest src/app/theme.test.ts src/lib/theme
pnpm --dir apps/admin exec jest src/lib/theme src/app/theme.test.ts
# Passo 6: visão geral
pnpm --dir apps/web exec jest src/features/real/real-look.test.tsx src/features/real/screens/OverviewScreen.test.tsx src/features/real/screens/ExitsScreens.test.tsx src/features/real/components/ConditionalDialog.test.tsx src/features/real/components/DashboardRealPnl.test.tsx src/features/real/money.test.ts
# Passo 8: ativação
pnpm --dir apps/web exec jest src/features/real/components/ActivationSteps.test.tsx src/features/real/screens/ActivationScreen.test.tsx
# Passo 10: modo
pnpm --dir apps/web exec jest src/features/real/screens/ModeScreen.test.tsx src/features/real/components/base.test.tsx src/features/real/components/ModeSelectorExits.test.tsx
# Passo 12: depósito e saque
pnpm --dir apps/web exec jest src/features/real/screens/DepositWithdrawScreen.test.tsx src/features/real/real-look.test.tsx
# Passo 14: ordens
pnpm --dir apps/web exec jest src/features/real/screens/OrdersScreen.test.tsx src/features/real/components/ConditionalsTab.test.tsx src/features/real/components/FiscalExportPanel.test.tsx src/features/real/conditionals.test.ts
```

Capturas (passo 15): a suíte não roda localmente; o sinal automático é o `tsc` e o ESLint do `apps/web`, que incluem `e2e-captures/**`:

```bash
pnpm --dir apps/web typecheck
pnpm --dir apps/web lint
```

Guardas e listas fechadas antes do push (passo 16), sem mudança nos próprios arquivos:

```bash
pnpm --dir apps/web exec jest src/features/real src/app/real
pnpm --dir apps/web exec jest src/content/prohibited-terms.test.ts src/features/dashboard/lint-rules.test.ts src/app/styles-guard.test.ts src/app/theme.test.ts src/lib/theme src/app/font-guard.test.ts src/middleware.test.ts
pnpm --dir apps/web exec jest src/components/shell src/components/ui/badge-alert.test.tsx src/features/bots src/features/pnl
pnpm --dir apps/admin exec jest src/lib/theme src/app/theme.test.ts src/lib/i18n/prohibited-terms.test.ts
pnpm --dir apps/web build
pnpm --dir apps/web check:bundle
```

Se o `next build` falhar por falta de memória na máquina local, o `check:bundle` fica sem rodar; o resumo da Unit registra o erro, e o sinal passa a ser o job `smoke` da CI, que constrói a imagem do web.

O piso de 80% é conferido com a suíte inteira de cada app, que é o comando da CI; ela também roda localmente antes do push (passo 16):

```bash
pnpm --dir apps/web exec jest --coverage
pnpm --dir apps/web lint
pnpm --dir apps/web format:check
pnpm --dir apps/web typecheck
pnpm --dir apps/admin exec jest --coverage
pnpm --dir apps/admin lint
pnpm --dir apps/admin format:check
pnpm --dir apps/admin typecheck
```

## Volume e cobertura

- Estratégia `Standard`: de 5 a 8 testes por componente. Componentes da U4: `RealBadge` (`base.test.tsx`, `AppShell.test.tsx`), `OrderStateBadge`, `real-classes.ts` (`real-look.test.tsx`), os pares de contraste (`theme.test.ts` dos dois apps e `parity.test.ts`), `RealPnlCard` com `realPnlArrow`, `OverviewScreen`, `ActivationSteps` (novo, com teste próprio), `ActivationScreen`, `MoneyConfirmDialog`, `ModeSelector` e `ModeScreen`, `DepositWithdrawScreen`, `OrdersScreen`; `ConditionalsTab`, `FiscalExportPanel` e `ExitsScreens` só continuam verdes, sem caso novo.
- Testes obrigatórios por risco que a U4 alcança: separação entre REAL e PAPER (o cartão do P&L REAL só com o P&L REAL, sem selo e com a frase "Separado do PAPER…"; os testes de `features/pnl` sem mudança); dado ausente como "sem dado"/"sem preço", nunca zero, sem seta; REAL desligado por padrão (o menu sem o item e o trilho ausente com `REAL_DISABLED`); saque sempre disponível (caso novo com kill switch, REAL desligado e termos pendentes juntos); valores acima de 2^53 com a seta e a cor pelo `signOfLamports` e todos os dígitos no texto; contraste de `gain` e `loss` sobre `muted` nas duas paletas dos dois apps; os testes de segurança que leem o código (`real-lint.test.ts`, `lint-rules.test.ts`, `prohibited-terms.test.ts`, `styles-guard.test.ts`, `guest-bundle-test.mjs`) verdes e sem mudança.
- Contagem de chamadas: na W15, `getRealRelease`, `getBotWallet` e `getRealPnl` uma vez cada e nenhum outro método de leitura; na W16, no consentimento, `getRealRelease` e `getBotWallet` uma vez e `getCurrentLegalDocuments` nunca (no passo 1, uma vez), e "Cancelar" sem `requestRealChallenge`, `activateBotWallet` nem `pickWallet`; na W18, `getRealRelease` nunca e `getBotWallet` uma vez; na W19, só as leituras do `RealArea`; na W20, `listRealOrders` uma vez com `limit: 20` e `listRealConditionals` só depois da troca de aba.
- Nenhum caso existente é apagado; os ajustes seguem a tabela "Casos afetados (BR8.1)" e entram na lista do resumo da Unit. Nenhum spec do `verify.sh` muda, e os casos dele ficam em 111 ou mais.
- Piso de 80% de linhas no `apps/web` e no `apps/admin` (Jest), sem reduzir o piso nem acrescentar exclusão.

## Simulações e dados de teste

- `apps/web`: o cliente da API é simulado como nos testes de hoje, pelo `realApi()` (`getRealRelease`, `getBotWallet`, `getRealPnl`, `listRealOrders`, `listRealConditionals`, `requestRealChallenge`, `activateBotWallet`, `changeRealMode`, `changeRealPreferences`, `getCurrentLegalDocuments` e as chamadas de saque e de venda total), com `walletDto()` e `pnlDto` acrescidos só dos campos que o caso pede (por exemplo, `realizedLamports: '9007199254740993'` e `unrealizedLamports: '-9007199254740993'`); `pickWallet` e `navigator.clipboard.writeText` são simulados para conferir que "Cancelar" não chama nada e que "Copiar" recebe o endereço inteiro; `next/navigation` e `next/link` como nos testes de hoje; `localStorage` e `sessionStorage` do jsdom conferidos vazios por `browserStorageText()`.
- `ActivationSteps.test.tsx` usa nomes e rótulos de teste (não os do catálogo), para provar que o componente só renderiza as propriedades.
- Valores do REAL nas fixtures em lamports como string, formatados só por `money.ts`; nenhum ponto flutuante; endereços e mints sintéticos.
- `captures.spec.ts`: as respostas simuladas são constantes sintéticas declaradas no próprio arquivo (`network: 'LOCALNET'`, instantes fixos, endereços e mints sintéticos), só para quatro `GET` de leitura, com todo método que grava abortado e a rota retirada num `finally`.
- Nenhum teste usa rede real, devnet, mainnet, KMS real nem chave real.

## Assumptions & Open Questions

None.
