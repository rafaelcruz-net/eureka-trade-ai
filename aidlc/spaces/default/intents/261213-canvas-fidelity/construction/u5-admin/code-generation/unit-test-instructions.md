# Instruções dos testes de unidade — U5 `u5-admin`

Base: `code-generation-plan.md` desta pasta (Testing Contract, estratégia `standard`), `nfr-design/` (`performance-design.md`, `security-design.md`, `logical-components.md`), `infrastructure-design/cicd-pipeline.md` (comandos antes do push, conferência dos `data-testid`, `zz-admin-default-filter` "não executado"), `functional-design/rules.md` (tabela "Casos afetados (BR12.1)") e `team.md` (Testing Posture) [desc] [scope].

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## Ferramentas

- `apps/admin` e `apps/web`: Jest com Testing Library, com a configuração de hoje; sem exclusão nova em `collectCoverageFrom` e com `coverageThreshold.global.lines = 80` em cada app. Nenhuma configuração muda.
- A API simulada `fakeAdminApi()` de `apps/admin/src/test-support.tsx` (um `jest.Mocked<AdminApi>`), com `Providers`, `fakeWallet()` e `walletsOf()`. O passo 2 acrescenta ao mesmo arquivo `SESSION_METHODS = ['refreshSession', 'newKey']`, `FRAME_METHODS = ['getKillSwitch']` e `screenCalls(api, { inShell = false } = {})`, que devolve em ordem alfabética os métodos chamados pelo menos uma vez, menos os da sessão e, com `inShell`, menos o da moldura. Cada caso de contagem confere a lista exata de `screenCalls` depois da sessão assentar, e o número de chamadas de um método pelo `toHaveBeenCalledTimes` do próprio `jest.fn`.
- Não há passo do Maven: a U5 não muda `apps/api` nem `apps/txsigner`; os jobs `backend`, `contract` e `txsigner` da CI só confirmam que nada mudou.
- Playwright só na CI, no `verify.sh` (jobs `smoke` e `e2e`). O `verify.sh`, os specs de ponta a ponta e a suíte `e2e-captures` nunca rodam na máquina local (`project.md`, 2026-12-12); as capturas rodam só no workflow `captures`, no fim do intent, depois desta Unit. Localmente, o Playwright só lista casos (`--list`), sem subir servidor. O `zz-admin-default-filter` fica fora do `verify.sh` e de todo job: é registrado como "não executado".
- Se o `pnpm` não estiver no PATH, usar os mesmos binários de `node_modules/.bin` dentro de `apps/admin` e `apps/web` (desvio já registrado na U1).

## Comandos desta Unit

Linha de base, antes do primeiro teste novo (passo 1 do plano), com os testes de hoje que a U5 alcança:

```bash
pnpm --dir apps/admin exec jest src/features/layout src/features/auth src/features/status src/features/invites src/features/feedback src/features/beta-goals src/features/data-requests src/features/default-filter src/features/killswitch src/features/real src/features/legal src/components src/lib/theme src/lib/i18n src/app
pnpm --dir apps/web exec jest src/components/ui/page-heading.test.tsx src/app/theme.test.ts src/lib/shell.test.tsx src/lib/theme
```

Contagem dos casos do `verify.sh` (passos 1 e 30), com as pastas copiadas das linhas 161 e 162 do `scripts/verify.sh`, sem mudar o script e sem subir servidor:

```bash
pnpm --dir apps/web exec playwright test --list <pastas das linhas 161 e 162 do scripts/verify.sh>
git diff --quiet <commit de partida> HEAD -- scripts/verify.sh && echo 'verify.sh sem mudança'
git diff --name-only <commit de partida> HEAD -- apps/web/e2e   # só real-ui.spec.ts e admin-default-filter.spec.ts
```

Conjunto dos `data-testid` de produção do `apps/admin` (passo 1 no commit de partida; passo 30 na árvore de trabalho), gravado num arquivo temporário fora do repositório (`$TMPDIR` abaixo); o regex corta no `$` de um template, então `feedback-item-${id}` vira o prefixo `feedback-item-`:

```bash
# passo 1, no commit de partida
git grep -ohE "(data-testid|testId)[=:] *\{?[\"'\`][^\"'\`\$]+" <commit de partida> -- apps/admin/src ':(exclude)apps/admin/src/**/*.test.*' \
  | sed -E "s/.*[\"'\`]//" | sort -u > "$TMPDIR/u5-testids-start.txt"
# passo 30, na árvore de trabalho
git grep -ohE "(data-testid|testId)[=:] *\{?[\"'\`][^\"'\`\$]+" -- apps/admin/src ':(exclude)apps/admin/src/**/*.test.*' \
  | sed -E "s/.*[\"'\`]//" | sort -u > "$TMPDIR/u5-testids-end.txt"
comm -23 "$TMPDIR/u5-testids-start.txt" "$TMPDIR/u5-testids-end.txt"   # tem de ser exatamente: admin-area, anonymize-dialog-removed, default-filter-current-, default-filter-next-cycle, feedback-scroll
comm -13 "$TMPDIR/u5-testids-start.txt" "$TMPDIR/u5-testids-end.txt"   # os que entram, para o resumo
```

Qualquer nome a mais na primeira saída volta ao fundador antes do push.

Auxiliar e caracterização, escritos e rodados verdes no código de hoje, antes de qualquer mudança de marcação (passo 2):

```bash
pnpm --dir apps/admin exec jest src/test-support.test.tsx src/features/data-requests/lgpd-controls.test.tsx
```

Os testes da Unit, depois de criados, por camada:

```bash
# Passo 4: kit e peças comuns (admin e web)
pnpm --dir apps/admin exec jest src/components/ui/page-heading.test.tsx src/components/Dialog.test.tsx src/lib/theme src/app/theme.test.ts
pnpm --dir apps/web exec jest src/components/ui/page-heading.test.tsx src/app/theme.test.ts src/lib/shell.test.tsx src/lib/theme
# Passo 6: moldura e entrada
pnpm --dir apps/admin exec jest src/features/layout src/features/auth src/app/layout.test.tsx src/components/SiteFooter.test.tsx src/app/route-titles.test.tsx src/app/routes.test.tsx
# Passo 8: Estado do sistema
pnpm --dir apps/admin exec jest src/features/status
# Passo 10: Convites
pnpm --dir apps/admin exec jest src/features/invites
# Passo 12: Feedback
pnpm --dir apps/admin exec jest src/features/feedback
# Passo 14: Metas do beta
pnpm --dir apps/admin exec jest src/features/beta-goals
# Passo 16: Pedidos LGPD (inclui lgpd-controls, BackLink e AnonymizeAccount)
pnpm --dir apps/admin exec jest src/features/data-requests src/components/Dialog.test.tsx
# Passo 18: Filtro padrão
pnpm --dir apps/admin exec jest src/features/default-filter
# Passo 20: Kill switch
pnpm --dir apps/admin exec jest src/features/killswitch src/features/layout/AdminFrame.test.tsx
# Passos 22, 24 e 26: REAL (real-admin, money e real-lint)
pnpm --dir apps/admin exec jest src/features/real
# Passo 28: Termos públicos
pnpm --dir apps/admin exec jest src/features/legal src/components/SiteFooter.test.tsx
```

Specs autorizados (passo 29): não rodam localmente; o sinal automático é o `tsc`, o ESLint e o Prettier do `apps/web`, que incluem `e2e/**`:

```bash
pnpm --dir apps/web typecheck
pnpm --dir apps/web lint
pnpm --dir apps/web format:check
```

Guardas e listas fechadas antes do push (passo 30), sem mudança nos próprios arquivos de guarda:

```bash
pnpm --dir apps/admin exec jest src/lib/i18n src/features/real/real-lint.test.ts src/app/styles.test.ts src/features/layout/h1-guard.test.ts src/lib/theme src/app/font-guard.test.ts src/middleware.test.ts src/app/theme.test.ts
pnpm --dir apps/admin check:api
pnpm --dir apps/web exec jest src/components/ui/page-heading.test.tsx src/app/theme.test.ts src/lib/shell.test.tsx src/lib/theme
```

O piso de 80% é conferido com a suíte inteira de cada app, que é o comando da CI; ela também roda localmente antes do push (passo 30):

```bash
pnpm --dir apps/admin exec jest --coverage
pnpm --dir apps/admin lint
pnpm --dir apps/admin format:check
pnpm --dir apps/admin typecheck
pnpm --dir apps/web exec jest --coverage
pnpm --dir apps/web lint
pnpm --dir apps/web format:check
pnpm --dir apps/web typecheck
```

Não há `next build` local obrigatório: a imagem do `admin` é construída no job `smoke`. Se alguém rodar `pnpm --dir apps/admin build` e ele não couber na memória da máquina, o passo é dispensado e registrado no resumo da Unit.

## Volume e cobertura

- Estratégia `Standard`: de 5 a 8 testes por componente. Componentes da U5: `PageHeading` (dois apps), `Dialog` do admin, os pares de contraste (`theme.test.ts` dos dois apps e `parity.test.ts`), `screenCalls` (`test-support.test.tsx`), `AdminLayout` (`AdminFrame.test.tsx`), `AdminSignIn` (`auth.test.tsx`), `SystemStatusPage` com `StatusCard` e `StatusGroup`, `InvitesPage`, `FeedbackListPage` com `FeedbackCard`, `BetaGoalsPage`, `AdminDataRequestList`, `RegisterEmailRequestForm`, `AdminDataRequestDetail`, `BackLink` (novo, com teste próprio), `AnonymizeAccountDialog`, `DefaultFilterPage`, `KillSwitchPage` e `KillSwitchDialog`, `RealSection`/`RealLabel`, `RealUsersScreen`, `RealUserDetailScreen`, `AdminActionDialog` com `reasonText` e `RealKillSwitchScreen` (casos (1) a (10) do NFR15.4), `RealTokensScreen`, `RealDivergencesScreen`, `RealRestoreScreen`, `LegalTabs` (novo, com teste próprio) e `LegalPageView`. `InvitesPage.test.tsx`, `LegalDocument.test.tsx`, `TableScroll.test.tsx`, `badge-alert.test.tsx`, `route-titles.test.tsx`, `h1-guard.test.ts`, `money.test.ts` e os guardas só continuam verdes nos casos de hoje.
- Caracterização dos controles de LGPD (`lgpd-controls.test.tsx`): uma tabela `it.each` com as 40 combinações de tipo, situação e origem com conta, mais as variações de `userId` nulo, `accountAnonymized`, `identityVerified` e da prévia; cada linha com a lista literal dos `data-testid` de controle montados e dos desabilitados; verde no commit de partida e sem mudança de expectativa depois.
- Testes obrigatórios por risco que a U5 alcança: separação entre REAL e PAPER (metas e diálogo do filtro sem total; telas do REAL só em SOL; o selo "REAL" em texto); dado ausente como "desconhecido", "sem dado" ou "Sem dados", nunca zero nem selo, e o `data-state` fora do Radix nas sete partes; a mudança do filtro padrão auditada e só do ADMIN (a chamada e o diálogo de afrouxamento sem mudança, com o aviso do próximo ciclo dentro dele); saque sempre disponível (o texto "saques liberados" e o servidor sem mudança); o motivo do kill switch REAL validado na tela e no diálogo e enviado exatamente aparado, com a mesma chave numa nova tentativa; nada no armazenamento do navegador; os controles dirigidos por testes nativos; o contraste do par novo nas duas paletas dos dois apps; os testes de segurança que leem o código (`real-lint.test.ts`, `prohibited-terms.test.ts`, `prohibited-terms-scan.test.ts`, `styles.test.ts`, `h1-guard.test.ts`, `theme-script-guard.test.ts`, `font-guard.test.ts`, `middleware.test.ts`) verdes e sem mudança.
- Contagem de chamadas (`screenCalls`): a moldura sozinha `['getKillSwitch']`; Estado do sistema `['getSystemStatus']` (duas vezes depois de "Atualizar"); Convites `['listInvites']`; Feedback `['listFeedback']`; Metas `['getBetaGoals']`; Filtro padrão `['listDefaultFilterVersions']` e `getAffectedBots` só ao afrouxar; detalhe do pedido `['getDataRequest']`; Usuários do REAL `['listRealUsers']` (com `inShell`), `listRealDivergences` nunca; detalhe `['getRealUser']`; Kill switch REAL `['getRealKillSwitch']` ao abrir e depois de digitar; Tokens `['listRealTokenBlocks']`; Divergências `['listRealDivergences']`; Restauração nada; páginas legais só o documento; entrada sem carteira `[]`.
- Nenhum caso existente é apagado; os ajustes seguem a tabela "Casos afetados (BR12.1)" e entram na lista do resumo da Unit. Dentro do `verify.sh`, só o caso 5 do `real-ui` muda, e os casos ficam em 111 ou mais.
- Piso de 80% de linhas no `apps/admin` e no `apps/web` (Jest), sem reduzir o piso nem acrescentar exclusão.

## Simulações e dados de teste

- `apps/admin`: o cliente da API é simulado pela `fakeAdminApi()` com as respostas de hoje (`SESSION`, `KILL_SWITCH_OFF`, `STATUS` e as fixtures de cada teste), acrescidas só dos campos que o caso pede (por exemplo, `openDivergences` com um item ou vazio, `release.effectiveAt` fixo, `side: 'XYZ'` e `state: 'NEW_STATE'`, um `getDataRequest` por linha da tabela de LGPD); as carteiras da entrada por `fakeWallet()` e `walletsOf()` (nenhuma, só a Phantom, as duas); `activateRealKillSwitch` e `deactivateRealKillSwitch` simulados com sucesso, erro do servidor e nova tentativa, conferindo o corpo `{ reason, activate }` e a `Idempotency-Key`; `next/navigation` e `next/link` como nos testes de hoje; fuso e relógio fixos onde a data aparece; `localStorage`, `sessionStorage` e `document.cookie` do jsdom conferidos vazios.
- O `AdminActionDialog` com `reasonText` também é renderizado direto, com `onSubmit` em `jest.fn`, para os casos (6) e (10).
- `LegalTabs.test.tsx` e `BackLink.test.tsx` usam rótulos de teste nas propriedades, para provar que os componentes não têm texto próprio.
- Valores do REAL nas fixtures em lamports como string, formatados só pelo `money.ts` do admin; nenhum ponto flutuante; endereços, mints, ids e e-mails sintéticos (os de `test-support.tsx` e `real-admin.test.tsx` de hoje).
- Nenhum teste usa rede real, devnet, mainnet, KMS real, chave real, carteira real nem dado pessoal real.

## Assumptions & Open Questions

None.
