# Pipeline de CI — U4 `u4-real-web`

Base: `construction/u4-real-web/nfr-requirements/performance-requirements.md` (NFR1.1, NFR1.3, NFR1.4, NFR2.1, NFR3.1, NFR3.2, NFR4.3, NFR7.1 a NFR7.3, NFR9.1, NFR10.4, NFR10.5, NFR11.1, NFR13.1 a NFR13.3) e `security-requirements.md` (NFR12.1 a NFR12.4, NFR13.4, NFR14.1, NFR14.2, NFR15.1 a NFR15.10), `nfr-design/performance-design.md`, `security-design.md` e `logical-components.md`, `functional-design/rules.md` (BR7.5, BR8.1 a BR8.7 e a tabela "Casos afetados (BR8.1)"), as decisões do fundador de 2026-12-15 (Q1 a Q14 do desenho funcional), `team.md` (Way of Working: cobertura da CI e pendências da CI do intent; Testing Posture; Deployment: "Fidelidade ao canvas e publicação"), `project.md` (Walking Skeleton: prova pelo `ci` e capturas no fim do intent; Testing Posture: listas fechadas antes do push) e os arquivos de hoje no commit `9869c6a`: `.github/workflows/ci.yml`, `.github/workflows/load-test.yml`, `.github/workflows/captures.yml`, `scripts/verify.sh` (linhas 11, 161 e 162), `scripts/verify-checkpoint.sh`, `apps/web/package.json`, `apps/web/tsconfig.json`, `apps/web/eslint.config.mjs` e `apps/web/e2e-captures/captures.spec.ts` [desc] [scope].

A U4 não cria workflow nem muda nenhum, não acrescenta linha ao `verify.sh` e não muda `scripts/load/`. O AI-DLC nunca edita `.github/workflows/` nem as linhas de spec do `verify.sh`, que são do fundador (`team.md`, Way of Working). Abaixo, o que prova a U4, o que roda antes do push e o que fica para o fim do intent.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- As decisões citadas como "Q1" a "Q14 do desenho funcional" estão em `construction/u4-real-web/functional-design/functional-design-questions.md`.

## Jobs do `ci` que provam a U4

O workflow `ci` roda em todo push para `main`. A U4 é provada pelos jobs que já existem, sem mudança:

| Job | Passos (`ci.yml`) | O que prova na U4 |
|---|---|---|
| `frontend` | `pnpm --dir apps/web lint` (`eslint .`), `format:check`, `typecheck` (`tsc --noEmit`, que inclui `e2e-captures/**`), `exec jest --coverage` (piso de 80%) | os testes das cinco telas (`OverviewScreen`, `ActivationScreen`, `DepositWithdrawScreen`, `ModeScreen`, `OrdersScreen`) com as mesmas expectativas de comportamento e os casos novos de contagem de chamadas; `ActivationSteps.test.tsx` novo; `real-look.test.tsx` (setas por `signOfLamports`, caso acima de 2^53, cartões sem `border-l-real`); `base.test.tsx`, `OrderStateBadge.test.tsx`, `AppShell.test.tsx`; `money.test.ts` sem mudança; os guardas `real-lint.test.ts`, `lint-rules.test.ts`, `styles-guard.test.ts`, `prohibited-terms.test.ts`, `theme-script-guard.test.ts`, `font-guard.test.ts`, `middleware.test.ts`; `theme.test.ts` com os pares `gain`/`loss` sobre `muted` nas duas paletas; ESLint `REAL_FILES` (sem ponto flutuante, `console`, armazenamento do navegador nem biblioteca de transação) e sem `style`; o `tsc` e o ESLint também sobre `captures.spec.ts` (NFR2.1, NFR9.1, NFR10.4, NFR12.2, NFR13.1, NFR13.4, NFR14.1, NFR14.2, NFR15.1 a NFR15.9) |
| `admin` | `lint`, `format:check`, `typecheck`, `exec jest --coverage`, `check:api` | `lib/theme/parity.test.ts` com a cópia de `contrast.ts` igual à do web; `theme.test.ts` do admin com os dois pares novos nas duas paletas; o código de produção do admin sem mudança (NFR1.3, NFR9.1) |
| `contract` | `GuestOpenApiContractTest`, `AdminOpenApiContractTest`; `check:api` do `apps/web` | contrato e `schema.d.ts` sem mudança (NFR7.1) |
| `backend` | `mvnw verify` e `promtool check rules` | que nada do servidor mudou: `NeverSumModesArchitectureTest` e `ModeBoundaryArchitectureTest` sem entrada nova, regras de alerta sem diff (NFR15.7) |
| `smoke` | `bash scripts/verify.sh` (Playwright no Chromium, com a camada `infra/docker-compose.real.yml`: validador Solana local e KMS simulado) | os specs do REAL sem mudança: `real-bot-wallet` (ativação pelo teclado, saque e recusa de outro destino), `real-swap`, `real-ops`, `real-ui` (casos 2, 4, 6 e 320 px), `real-v1-exports`, `real-v2-exits`, `u3-real-csp` (nenhuma violação de CSP), `zz-paper-real-unico` (modos nunca somados), `zz-real-discovery`, `zz-real-close-delete` (NFR1.1, NFR10.5, NFR11.1, NFR12.3, NFR15.3, NFR15.4, NFR15.7, NFR15.9) |
| `e2e` | só no push para `main`, depois dos seis jobs; roda o `verify.sh` de novo | a mesma suíte uma segunda vez |
| `txsigner` | `mvnw verify` | que nada do TxSigner mudou |

O workflow `security` (Gitleaks, CodeQL Java e TypeScript, Dependency-Check, `pnpm audit`) continua valendo e roda sobre o diff da U4 sem achado Crítico ou Alto novo (NFR15.10).

## `verify.sh` sem mudança

As linhas 161 e 162 do `scripts/verify.sh` rodam 30 pastas de `apps/web/e2e/`; entre elas, todos os specs que leem as telas do REAL: `real-bot-wallet`, `real-swap`, `real-ops`, `real-ui`, `real-v1-exports`, `real-v2-exits`, `u3-real-csp`, `zz-paper-real-unico`, `zz-real-discovery` e `zz-real-close-delete`. O desenho funcional não muda nenhum desses specs (BR8.1, BR8.2), então a U4 não precisa de linha nova nem muda a ordem dos `zz-` (NFR3.1), e o diff de `apps/web/e2e/` fica vazio. A conferência que entra no resumo da Unit:

```bash
git diff --quiet <commit-de-partida> HEAD -- scripts/verify.sh apps/web/e2e && echo 'verify.sh e e2e sem mudança'
```

A contagem de casos com `playwright test --list` sobre as pastas do `verify.sh`, no commit de partida e no fim, fica em 111 ou mais (a referência do fim da U2, mantida na U3), sem caso apagado (NFR1.1).

## Antes do push

O `verify.sh` não roda na máquina local (`project.md`, Walking Skeleton). Antes do push da U4 rodam os testes de lista fechada, de guarda e de paridade que a Unit alcança, e a saída vai ao resumo da Unit (NFR1.3; `project.md`, Testing Posture, 2026-12-13):

| Comando | Por quê |
|---|---|
| `pnpm --dir apps/web lint`, `pnpm --dir apps/web typecheck` e `pnpm --dir apps/web format:check` | ESLint `REAL_FILES` (sem ponto flutuante, `console`, `localStorage`, `sessionStorage` nem bibliotecas de transação), sem `style`, e `tsc` e ESLint também sobre `e2e-captures/captures.spec.ts` |
| `pnpm --dir apps/web exec jest src/features/real src/app/real` | as cinco telas, `ActivationSteps.test.tsx`, `real-look.test.tsx`, `base.test.tsx`, `OrderStateBadge.test.tsx`, `ConditionalsTab.test.tsx`, `FiscalExportPanel.test.tsx`, `ExitsScreens.test.tsx`, `money.test.ts` (sem mudança) e `real-lint.test.ts` (lista fechada das dependências e proibição de `style`) |
| `pnpm --dir apps/web exec jest src/content/prohibited-terms.test.ts src/features/dashboard/lint-rules.test.ts src/app/styles-guard.test.ts src/app/theme.test.ts src/lib/theme src/app/font-guard.test.ts src/middleware.test.ts` | guardas de segurança e de estilo sem mudança: catálogo `features/real/messages.ts` na lista `CATALOGS` sem catálogo novo, regras de lint, avisos com borda, contraste nas duas paletas com `gain`/`loss` sobre `muted`, script do tema como único `dangerouslySetInnerHTML`, fontes e CSP |
| `pnpm --dir apps/web exec jest src/components/shell src/components/ui/badge-alert.test.tsx src/features/bots src/features/pnl` | os lugares do `RealBadge` fora do REAL (`AppShell.test.tsx`, `ModeStep.test.tsx`, `RealConfirmDialog.test.tsx`, `BotDetail`, `BotScreens`, `PnlModeBlock.test.tsx`, `PnlModeBlockVariants.test.tsx`) e a variante `real` do `Alert` com a borda (BR6.3) |
| `pnpm --dir apps/admin exec jest src/lib/theme src/app/theme.test.ts src/lib/i18n/prohibited-terms.test.ts` | `parity.test.ts` com a cópia de `contrast.ts` igual à do web, os dois pares novos no contraste do admin e a varredura de termos do admin sem mudança |
| `pnpm --dir apps/web build` e depois `pnpm --dir apps/web check:bundle` | `guest-bundle-test.mjs`: o pacote do convidado sem rota administrativa. Hoje nenhum workflow roda esse teste (pendência antiga do intent `261026-memetrade-saas-mvp`, U8); como precisa de `next build`, ele roda aqui, à mão, e a saída vai ao resumo da Unit |

O Jest inteiro de cada app também é permitido antes do push. Não há passo do Maven: a U4 não muda o servidor.

## Prova do ponto de controle

A prova é o run verde do `ci` do commit da U4, com os jobs `smoke` e `e2e`, mais `frontend` e `admin` (NFR3.2). O `bash scripts/verify-checkpoint.sh` confere a árvore limpa fora dos registros do AI-DLC, o commit no remoto e o run do `ci` desse SHA verde (ele espera o run quando ainda está rodando), e não roda o `verify.sh` local. Uma falha 429 do Maven Central se resolve repetindo só o job que falhou. O SHA, o número do run, as duas contagens de casos, a conferência do `verify.sh` e de `apps/web/e2e/`, o `git diff --stat` (para mostrar que fora do `apps/web` só mudou `apps/admin/src/lib/theme/contrast.ts`), a saída do `check:bundle` e a lista de ajustes de testes (NFR1.4) ficam no resumo da Unit, com a aprovação do fundador.

## Capturas (fim do intent)

O run do `captures` nos dois temas e a comparação lado a lado das pranchetas `WebReal`, `WebRealAtivacao`, `WebRealSaque`, `WebRealModo` e `WebRealOrdens` acontecem uma vez só, no fim do intent, depois da U5 (`project.md`, 2026-12-14; NFR4.3). O `captures.yml` não muda (`timeout-minutes: 180` já está aplicado).

**Respostas simuladas das capturas W15 a W20.** O `captures.spec.ts` é código de teste do app, não workflow, e a geração de código o muda como o `performance-design.md` (NFR4.3) e o `security-design.md` (NFR15.10) descrevem: dentro do teste `U3: W15 to W20 …`, e só nele, `page.route('**/api/v1/real/**', …)` responde quatro `GET` de leitura (liberação `ACTIVE`, carteira do bot `ACTIVE` ou `404` na W16, P&L com ganho, perda e uma posição, e a lista de ordens com três ordens fixas), aborta todo método diferente de `GET` e deixa os demais `GET` seguirem; `page.unroute` num `finally` antes de W02 a W09. Dados sintéticos fixos (`network: 'LOCALNET'`, instantes, endereços e mints declarados no arquivo), sem chave nem carteira real. Nada muda em workflow, composição, semente ou conta.

O servidor local do `captures` sobe com a camada `infra/docker-compose.real.yml` (o `run-captures.sh` roda uma cópia do `verify.sh`), então o REAL está ligado lá, com o validador local e o KMS simulado, como nos specs `real-*`. A rota simulada continua necessária: ela põe cada tela no estado da prancheta (a W16 sem carteira, no consentimento) independentemente do que os specs `zz-real-*` deixaram na conta do smoke, e o aborto dos métodos que gravam impede qualquer desafio, ativação, saque ou venda durante as fotos. As seis esperas deixam de aceitar `real-unavailable` e `real-activation-terms`, então uma foto que caia num estado errado reprova a asserção suave da suíte.

Como a suíte `e2e-captures` não roda na CI, o `tsc` e o ESLint do job `frontend` são o único sinal automático sobre o `captures.spec.ts` antes do run do fim do intent; o handler, o aborto e o `finally` são conferidos na revisão do diff (`security-design.md`, "Controles só de revisão").

## Portão de carga e publicação

A U4 não aciona o portão de carga (NFR7.2): é uma mudança só de visual nos apps web, mesmo nas telas do REAL, o caso que o `team.md` ("Desempenho"; Q6 do intent `261210-restyle-v2`) exclui. Nenhum cenário novo, nenhuma mudança em `scripts/load/`, `scripts/load-test.sh` nem `load-test.yml`. Gatilho de volta ao fundador: se a geração de código precisar tocar um arquivo fora de `apps/web/src/**`, `apps/web/e2e-captures/captures.spec.ts` e `apps/admin/src/lib/theme/contrast.ts`, a mudança vai a ele antes do push (NFR7.1).

O portão da publicação continua o da U2 (NFR7.3): `ci` e `security` verdes no SHA final, a aprovação do fundador e um run verde do cenário `charts` com a busca no mesmo SHA. Como esse run é feito no SHA final do intent, ele já inclui o código da U4.

## Pendências do fundador (continuam abertas, vindas da U2)

A U4 não acrescenta pendência de workflow. As duas da U2 continuam abertas (conferido no commit `9869c6a`: as opções do `load-test.yml` vão de `u1` a `pnl-by-mode`, sem `charts`, e o job `frontend` do `ci.yml` termina no Jest, sem `node --test`); o texto pronto delas está em `construction/u2-scanner-painel/infrastructure-design/cicd-pipeline.md`:

1. `.github/workflows/load-test.yml`: a opção `charts` com a busca e o limite de 180 minutos. Pré-requisito do portão da publicação.
2. `.github/workflows/ci.yml`: o passo `node --test 'scripts/load/*.test.mjs'` no fim do job `frontend` (proposta do NFR5.1 da U2).

Observação, sem pendência nova: o `check:bundle` (`guest-bundle-test.mjs`) não roda em nenhum workflow hoje; a U4 o roda à mão antes do push (ver "Antes do push").

## O que não muda

- Nenhum job novo, nenhuma ação nova, nenhuma permissão nova, nenhum segredo, nenhuma variável de ambiente, nenhuma flag.
- Nenhuma linha nova no `verify.sh`; o `captures.yml`, o `load-test.yml` e o `scripts/load/` não mudam pela U4.
- Implantação: nenhuma; este intent `mvp` não tem fase de operação. A publicação segue o `deploy.yml` futuro com o portão acima.

## Assumptions & Open Questions

None.
