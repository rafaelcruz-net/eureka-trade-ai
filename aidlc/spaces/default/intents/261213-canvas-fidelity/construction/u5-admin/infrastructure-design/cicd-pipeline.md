# Pipeline de CI — U5 `u5-admin`

Base: `construction/u5-admin/nfr-requirements/performance-requirements.md` (NFR13.1 a NFR13.3, NFR7.1 a NFR7.3, NFR1.1, NFR1.3 a NFR1.5, NFR3.1, NFR3.2, NFR4.3, NFR2.1, NFR9.1, NFR10.4, NFR10.5, NFR11.1) e `security-requirements.md` (NFR15.1 a NFR15.11, NFR14.1, NFR14.2, NFR12.1 a NFR12.4, NFR13.4), `nfr-design/performance-design.md`, `security-design.md` e `logical-components.md` (com a revisão 1, R-01 a R-06), `functional-design/rules.md` (BR12.1, BR12.7, BR12.8 e a tabela "Casos afetados (BR12.1)"), as decisões do fundador de 2026-12-15 (Q1 a Q12 do desenho funcional), `team.md` (Way of Working: cobertura da CI e pendências da CI do intent; Testing Posture; Deployment: "Fidelidade ao canvas e publicação"), `project.md` (Walking Skeleton: prova pelo `ci` e capturas no fim do intent; Testing Posture: listas fechadas antes do push e specs `zz-`) e os arquivos de hoje no commit `e0d6245`: `.github/workflows/ci.yml`, `.github/workflows/security.yml`, `.github/workflows/load-test.yml`, `.github/workflows/captures.yml`, `scripts/verify.sh` (linhas 11, 161 e 162), `scripts/verify-checkpoint.sh`, `apps/admin/package.json`, `apps/admin/jest.config.ts`, `apps/admin/src/lib/theme/parity.test.ts`, `apps/web/tsconfig.json`, `apps/web/e2e-captures/captures.spec.ts`, `apps/web/e2e-captures/run-captures.sh`, `apps/web/e2e/real-ui/real-ui.spec.ts` e `apps/web/e2e/zz-admin-default-filter/admin-default-filter.spec.ts` [desc] [scope].

A U5 não cria workflow nem muda nenhum, não acrescenta linha ao `verify.sh`, não muda `scripts/load/` nem o `captures.spec.ts`. O AI-DLC nunca edita `.github/workflows/` nem as linhas de spec do `verify.sh`, que são do fundador (`team.md`, Way of Working). Abaixo, o que prova a U5, o que roda antes do push e o que fica para o fim do intent.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- As decisões citadas como "Q1" a "Q12 do desenho funcional" estão em `construction/u5-admin/functional-design/functional-design-questions.md`; a "Q1 do desenho de infraestrutura" está em `infrastructure-design-questions.md` desta pasta.

## Jobs do `ci` que provam a U5

O workflow `ci` roda em todo push para `main`. A U5 é provada pelos jobs que já existem, sem mudança:

| Job | Passos (`ci.yml`) | O que prova na U5 |
|---|---|---|
| `admin` | `pnpm --dir apps/admin lint` (`eslint .`), `format:check`, `typecheck` (`tsc --noEmit`), `exec jest --coverage` (piso de 80% do `jest.config.ts`), `check:api` | as 17 telas, a entrada e a moldura com os testes ajustados da tabela "Casos afetados (BR12.1)"; os componentes novos com teste próprio (`LegalTabs`, `StatusCard`, `StatusGroup`, `FeedbackCard`, `BackLink`); `lgpd-controls.test.tsx` novo; os casos de contagem com `screenCalls`; o fluxo do motivo do kill switch REAL no `real-admin.test.tsx`; `Dialog.test.tsx` com `describedBy`; os guardas `prohibited-terms.test.ts`, `prohibited-terms-scan.test.ts`, `real-lint.test.ts`, `styles.test.ts`, `h1-guard.test.ts`, `theme-script-guard.test.ts`, `font-guard.test.ts`, `middleware.test.ts` (CSP inteira, com o `'unsafe-inline'` do `style-src` de hoje), `app/theme.test.ts` e `lib/theme/parity.test.ts` (kit, `page-heading.tsx` e `contrast.ts` iguais aos do web); ESLint `REAL_FILES` e sem `style`; `schema.d.ts` igual ao gerado do `openapi-admin.yaml` (NFR1.4, NFR1.5, NFR2.1, NFR7.1, NFR9.1, NFR12.1 a NFR12.3, NFR13.1 a NFR13.4, NFR14.1, NFR15.1 a NFR15.10) |
| `frontend` | `pnpm --dir apps/web lint`, `format:check`, `typecheck` (o `tsconfig.json` inclui `**/*.ts`, então `e2e/**` e `e2e-captures/**`), `exec jest --coverage` | `page-heading.test.tsx` do web com `describedBy`; o par `text-secondary` sobre `muted` nas duas paletas pelo `app/theme.test.ts` e pelo `lib/shell.test.tsx` (que também percorre o `TEXT_PAIRS`); o `tsc`, o ESLint e o Prettier sobre os dois specs mudados, `real-ui.spec.ts` e `admin-default-filter.spec.ts` (NFR2.1, NFR9.1) |
| `contract` | `GuestOpenApiContractTest`, `AdminOpenApiContractTest`; `check:api` do `apps/web` | contratos e tipos gerados sem mudança (NFR7.1) |
| `backend` | `mvnw verify` e `promtool check rules` | que nada do servidor mudou: `AdminAuthorizationTest`, `RouteRegistryTest`, `DefaultFilterCreationIT`, `ReleaseAndGatesIT`, `RealAdminRoutesIT`, `WithdrawalLimitIT`, `NeverSumModesArchitectureTest` sem mudança; regras de alerta sem diff (NFR15.2 a NFR15.6, NFR15.8) |
| `smoke` | `bash scripts/verify.sh` (Playwright no Chromium, com a camada `infra/docker-compose.real.yml`; sobe a imagem do `admin` construída do commit) | os specs do admin: `u8-admin-feedback` (entrada por `admin-sign-in-connect-phantom` e feedback), `u4-admin-width` (A1 a A17 e o menu em 360 px, `feedback-list` agora a lista de cartões), `data-requests` e `anonymization` (LGPD), `real-ui` (caso 5 ajustado); mais todos os demais specs, inclusive `canvas-fidelity-slice` e `u3-real-csp`; e que a imagem do `admin` ainda constrói (NFR1.1, NFR11.1, NFR15.2, NFR15.4, NFR15.5, NFR15.7) |
| `e2e` | só no push para `main`, depois dos seis jobs; roda o `verify.sh` de novo | a mesma suíte uma segunda vez |
| `txsigner` | `mvnw verify` | que nada do TxSigner mudou |

O workflow `security` (Gitleaks, CodeQL Java e TypeScript, Dependency-Check, `pnpm audit` dos dois apps, inclusive `pnpm --dir apps/admin audit --audit-level high`) continua valendo e roda sobre o diff da U5 sem achado Crítico ou Alto novo (NFR15.11).

## `verify.sh` sem mudança

Conferido no `scripts/verify.sh` do commit `e0d6245`: as linhas 161 e 162 rodam 30 pastas de `apps/web/e2e/` (11 na 161 e 19 na 162). Entre elas estão os cinco specs que leem o admin: `u8-admin-feedback`, `u4-admin-width`, `data-requests`, `anonymization` e `real-ui`. A pasta `zz-admin-default-filter` **não** está em nenhuma das duas linhas: ela continua fora do `verify.sh`, com o fundador (`team.md`, Testing Posture), e não entra na contagem.

Pelo desenho funcional, dentro do `verify.sh` só muda o caso 5 do `real-ui`: `admin-real-user-<id>` passa a esperar "Vigente" no lugar de "Ativa" (Q12), e as duas trocas do kill switch REAL passam a preencher `admin-real-kill-switch-reason` na tela, com `fill()`, antes de `admin-real-kill-switch-toggle`, no lugar de preencher `admin-real-kill-switch-dialog-reason` dentro do diálogo (Q10); a confirmação (`admin-real-kill-switch-dialog-submit`) e as leituras de `admin-real-kill-switch-state` ficam. Nenhum caso entra nem sai, então a U5 não precisa de linha nova nem muda a ordem dos `zz-` (NFR3.1). As conferências que entram no resumo da Unit:

```bash
git diff --quiet <commit-de-partida> HEAD -- scripts/verify.sh && echo 'verify.sh sem mudança'
git diff --name-only <commit-de-partida> HEAD -- apps/web/e2e   # só real-ui.spec.ts e admin-default-filter.spec.ts
```

A contagem de casos com `playwright test --list` sobre as pastas do `verify.sh`, no commit de partida e no fim, fica em 111 ou mais (a referência do fim da U2, mantida na U3 e na U4), sem caso apagado (NFR1.1). O piso de 111 é a medida do fim da U2 e não contradiz o `team.md`: a referência do intent lá registrada é de 110 casos no commit de partida `0367a99`, e o caso a mais entrou nas Units depois desse commit (medido no fim da U2); os 111 ficam acima dos 110, e a causa da diferença para os 125 do `6dab7e7` continua com o fundador, como o `team.md` diz.

## Como se prova a mudança do `zz-admin-default-filter`

O spec muda pela Q8 (C): sai a conferência do cartão (`default-filter-current-LIQUIDITY` com "50000") e do aviso fixo (`default-filter-next-cycle`); entram `toHaveCount(0)` para os dois, o texto do próximo ciclo dentro de `default-filter-dialog`, o "Versão vigente: N" em `default-filter-current` e a linha vigente `default-filter-history-row-<versão>` com "vigente" e "→ 50000", sem apagar passo. Como ele está fora do `verify.sh`, nenhum job o executa, e o `captures` também não (ele roda uma cópia do `verify.sh` mais a suíte `e2e-captures`). Pela decisão do fundador em 2026-12-15 (Q1 do desenho de infraestrutura), o spec fica "não executado, registrado": a prova da U5 são as duas primeiras partes abaixo, e o run de verdade é pendência do fundador antes da publicação.

| Parte | Onde | O que cobre |
|---|---|---|
| Jest | `DefaultFilterPage.test.tsx` no job `admin` | o mesmo comportamento na tela: ausência do cartão e do aviso fixo, "Versão vigente: N", campos preenchidos com a versão vigente, selo "vigente" no histórico, texto do próximo ciclo no diálogo de afrouxamento, contagens PAPER e REAL em linhas separadas e sem total, nova chave depois de `AFFECTED_COUNT_CHANGED` (NFR1.5, NFR15.6) |
| Compilação do spec | `tsc`, ESLint e Prettier do job `frontend` | que o spec mudado compila e segue o lint; não prova que ele passa |
| Run do fundador | à mão, fora da CI, antes da publicação | o spec passando de verdade contra o app, inclusive a auditoria `DEFAULT_FILTER_VERSION_CREATED`; não faz parte da prova da U5 (pendência do fundador, Q1) |

Pelo `build-and-test-summary.md` do intent `261201-bot-delete-discovery` (linhas 20 e 85), esse spec nunca foi executado, e a máquina local não aguenta o `verify.sh` (`project.md`, Walking Skeleton). O resumo da Unit registra o spec como "não executado" e a pendência do fundador de rodá-lo antes da publicação.

## Antes do push

O `verify.sh` não roda na máquina local (`project.md`, Walking Skeleton). Antes do push da U5 rodam os testes de lista fechada, de guarda e de paridade que a Unit alcança, e a saída vai ao resumo da Unit (NFR1.3; `project.md`, Testing Posture, 2026-12-13):

| Comando | Por quê |
|---|---|
| `pnpm --dir apps/admin lint`, `pnpm --dir apps/admin format:check` e `pnpm --dir apps/admin typecheck` | ESLint `REAL_FILES` (sem ponto flutuante, `console`, `localStorage`, `sessionStorage`, `document.cookie` nem bibliotecas de transação), `react/no-danger`, sem `style` em todo `src/**`; Prettier; `tsc` |
| `pnpm --dir apps/admin exec jest --coverage` | o Jest inteiro do admin com o piso de 80%, inclusive: `lib/i18n/prohibited-terms.test.ts` e `prohibited-terms-scan.test.ts` (lista fechada `CATALOGS`, nenhum `*messages.ts` novo), `features/real/real-lint.test.ts` (dependências e `style`), `app/styles.test.ts`, `features/layout/h1-guard.test.ts`, `lib/theme/theme-script-guard.test.ts`, `app/font-guard.test.ts`, `middleware.test.ts` (CSP inteira, sem mudança), `app/theme.test.ts` (contraste nas duas paletas, com o par `text-secondary` sobre `muted`), `lib/theme/parity.test.ts` (kit e `contrast.ts` iguais aos do web) e `features/data-requests/lgpd-controls.test.tsx` |
| `pnpm --dir apps/admin check:api` | `schema.d.ts` igual ao gerado do `openapi-admin.yaml`, sem mudança |
| `pnpm --dir apps/web exec jest src/components/ui/page-heading.test.tsx src/app/theme.test.ts src/lib/shell.test.tsx src/lib/theme` | `describedBy` no kit do web; o par novo nas duas paletas e no `shell.test.tsx`, que também percorre o `TEXT_PAIRS` |
| `pnpm --dir apps/web lint`, `pnpm --dir apps/web format:check` e `pnpm --dir apps/web typecheck` | o `page-heading.tsx`, o `contrast.ts` e os dois specs mudados (`real-ui.spec.ts`, `admin-default-filter.spec.ts`) passam pelo ESLint, pelo Prettier e pelo `tsc` |
| conferência dos `data-testid` que saem | o conjunto dos valores literais de `data-testid` (e dos prefixos de template) nos arquivos de produção de `apps/admin/src` no commit de partida, menos o da árvore de trabalho, é exatamente {`feedback-scroll`, `default-filter-next-cycle`, `default-filter-current-`, `anonymize-dialog-removed`, `admin-area`}; qualquer outro nome volta ao fundador antes do push (NFR1.5) |

**Ordem do `lgpd-controls.test.tsx`.** Ele é escrito e rodado verde no commit de partida, antes de qualquer mudança na marcação do `AdminDataRequestDetail`, e fica sem mudança de expectativa depois; a saída do primeiro run (verde no commit de partida) também vai ao resumo da Unit (`security-design.md`, NFR15.7).

O Jest inteiro do `apps/web` também é permitido antes do push. Não há passo do Maven: a U5 não muda o servidor. Não há `next build` local obrigatório: a imagem do `admin` é construída no job `smoke`. Se alguém rodar `pnpm --dir apps/admin build` à mão e ele não couber na memória da máquina, o passo é dispensado e registrado no resumo da Unit, e o sinal passa a ser o `smoke` da CI.

## Prova do ponto de controle

A prova é o run verde do `ci` do commit da U5, com os jobs `smoke` e `e2e`, mais `admin` e `frontend` (NFR3.2; BR12.7). O `bash scripts/verify-checkpoint.sh` confere a árvore limpa fora dos registros do AI-DLC, o commit no remoto e o run do `ci` desse SHA verde (ele espera o run quando ainda está rodando), e não roda o `verify.sh` local. Uma falha 429 do Maven Central se resolve repetindo só o job que falhou. O SHA, o número do run, as duas contagens de casos, as conferências do `verify.sh` e de `apps/web/e2e/`, o `git diff --stat` (para mostrar que fora do `apps/admin` só mudaram os seis arquivos autorizados do `apps/web`), o resultado da conferência dos `data-testid`, a situação do `zz-admin-default-filter` e a lista de ajustes de testes (NFR1.4) ficam no resumo da Unit, com a aprovação do fundador.

## Capturas (fim do intent)

A U5 é a última Unit. O run do `captures` nos dois temas e a comparação lado a lado das 20 pranchetas `Admin*` e das pranchetas do web das U1 a U4 acontecem uma vez só, depois do commit da U5 (`project.md`, 2026-12-14; NFR4.3). É o run final do fundador. O `captures.yml` não muda (`timeout-minutes: 180` já está aplicado); o tempo do run fica registrado, e se passar de 180 minutos a forma de dividir volta ao fundador com o tempo medido.

**Esperas do álbum `u4-admin`.** Conferido no `captures.spec.ts` (linhas 715 a 860): a entrada e as 17 telas esperam `admin-sign-in`, `admin-sign-in-connect-phantom`, `admin-navigation`, `status-guests`, `admin-menu-button` e `admin-menu-sheet`, `invites-table` ou `invites-empty`, `feedback-list` ou `feedback-empty`, `default-filter-form`, `beta-goals-indicators`, `kill-switch-state`, `data-requests-table` ou `data-requests-empty`, `register-form`, `data-requests-row-open`, `data-request-detail`, `admin-real-users-table` ou `admin-real-users-empty`, `admin-real-user-detail-*`, `admin-real-detail-data`, `admin-real-divergences-list` ou `admin-real-divergences-empty`, `admin-real-kill-switch-state`, `admin-real-restore-confirm`, `admin-real-tokens-list` ou `admin-real-tokens-empty`, `legal-title` ou `legal-error`, e o teste do anel de foco usa `system-status-refresh`. Nenhuma dessas esperas está na lista dos `data-testid` que saem: `admin-area` (topo), `feedback-scroll`, `default-filter-next-cycle`, `default-filter-current-<campo>` e `anonymize-dialog-removed` não são esperados por nenhuma captura. Duas mudam de elemento e continuam esperadas: `feedback-list` passa da tabela à lista de cartões (A03) e `status-guests` passa a ficar no `StatusCard` (A01). Por isso nenhuma espera muda e o `captures.spec.ts` não muda (diff vazio). Se a geração de código mudar o elemento de uma dessas esperas de um jeito que a deixe invisível, a troca da espera vai ao fundador antes do push.

Como a suíte `e2e-captures` não roda na CI, o `tsc` e o ESLint do job `frontend` são o único sinal automático sobre o `captures.spec.ts` antes do run do fim do intent; como ele não muda na U5, esse sinal só confirma que continua compilando.

## Portão de carga e publicação

A U5 não aciona o portão de carga (NFR7.2): é uma mudança só de visual e texto num app web, mesmo nas telas do REAL do admin, o caso que o `team.md` ("Desempenho"; Q6 do intent `261210-restyle-v2`) exclui. Nenhum cenário novo, nenhuma mudança em `scripts/load/`, `scripts/load-test.sh` nem `load-test.yml`. Gatilho de volta ao fundador: se a geração de código precisar tocar um arquivo fora de `apps/admin/src/**` e dos seis arquivos autorizados do `apps/web` (ver `infrastructure-specification.md`), a mudança vai a ele antes do push (NFR7.1).

O portão da publicação continua o da U2 (NFR7.3): `ci` e `security` verdes no SHA final, a aprovação do fundador e um run verde do cenário `charts` com a busca no mesmo SHA. Como esse run é feito no SHA final do intent, ele já inclui o código da U5.

## Pendências do fundador (continuam abertas, vindas da U2)

A U5 não acrescenta pendência de workflow. As duas da U2 continuam abertas (conferido no commit `e0d6245`: as opções do `load-test.yml` vão de `u1` a `pnl-by-mode`, sem `charts`, e nenhum workflow roda `node --test`); o texto pronto delas está em `construction/u2-scanner-painel/infrastructure-design/cicd-pipeline.md`:

1. `.github/workflows/load-test.yml`: a opção `charts` com a busca e o limite de 180 minutos. Pré-requisito do portão da publicação.
2. `.github/workflows/ci.yml`: o passo `node --test 'scripts/load/*.test.mjs'` no fim do job `frontend` (proposta do NFR5.1 da U2).

## O que não muda

- Nenhum job novo, nenhuma ação nova, nenhuma permissão nova, nenhum segredo, nenhuma variável de ambiente, nenhuma flag.
- Nenhuma linha nova no `verify.sh`; o `captures.yml`, o `captures.spec.ts`, o `load-test.yml` e o `scripts/load/` não mudam pela U5.
- Implantação: nenhuma; este intent `mvp` não tem fase de operação. A publicação segue o `deploy.yml` futuro com o portão acima.

## Assumptions & Open Questions

None.
