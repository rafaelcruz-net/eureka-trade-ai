# Pipeline de CI — U3 `u3-resto-paper`

Base: `construction/u3-resto-paper/nfr-requirements/performance-requirements.md` (NFR1.1, NFR1.3, NFR1.4, NFR2.1, NFR3.1, NFR3.2, NFR4.3, NFR7.1 a NFR7.3) e `security-requirements.md` (NFR12.3, NFR15.1 a NFR15.5), `nfr-design/performance-design.md`, `security-design.md` e `logical-components.md`, `functional-design/rules.md` (BR1.8, BR1.9, BR9.1, BR9.7 e a tabela "Casos afetados"), as decisões do fundador de 2026-12-14 (Q5 e Q19 do desenho funcional), `team.md` (Way of Working: cobertura da CI e pendências da CI do intent; Deployment: "Fidelidade ao canvas e publicação"), `project.md` (Walking Skeleton: prova pelo `ci` e capturas no fim do intent; Testing Posture: listas fechadas antes do push) e os arquivos de hoje `.github/workflows/ci.yml`, `.github/workflows/load-test.yml`, `.github/workflows/captures.yml`, `scripts/verify.sh` (linhas 161 e 162), `scripts/verify-checkpoint.sh` e `apps/web/e2e-captures/captures.spec.ts` [desc] [scope].

A U3 não cria workflow nem muda nenhum, não acrescenta linha ao `verify.sh` e não muda `scripts/load/`. O AI-DLC nunca edita `.github/workflows/` nem as linhas de spec do `verify.sh`, que são do fundador (`team.md`, Way of Working). Abaixo, o que prova a U3, o que roda antes do push e o que fica para o fim do intent.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- As decisões citadas como "Q5" e "Q19 do desenho funcional" estão em `construction/u3-resto-paper/functional-design/functional-design-questions.md`.

## Jobs do `ci` que provam a U3

O workflow `ci` roda em todo push para `main`. A U3 é provada pelos jobs que já existem, sem mudança:

| Job | Passos (`ci.yml`) | O que prova na U3 |
|---|---|---|
| `backend` | `mvnw verify` (Spotless, unidade e integração com Testcontainers, JaCoCo 80%, enforcer, ArchUnit) e `promtool check rules` | `BotSummaryModeTest` com os três tipos, o rascunho novo (`DISCOVERY`) e o `allowableValues` igual ao enum; `GuestOpenApiContractTest` com o caso novo ao lado do de `deletionKind`; `U5OpenApiContractTest` e `U9OpenApiContractTest` verdes sem caso novo; `BotRoutesIT` e `RouteRegistryTest` sem mudança (tenant); `NeverSumModesArchitectureTest` e `ModeBoundaryArchitectureTest` sem entrada nova; enforcer sem dependência nova; regras de alerta sem diff (NFR2.1, NFR7.1, NFR13.4, NFR15.2, NFR15.3, NFR15.6) |
| `frontend` | `pnpm --dir apps/web lint`, `format:check`, `typecheck`, `exec jest --coverage` (piso de 80%) | os componentes novos (`WizardStepList`, `SelectionKindField`, `BotSummaryCards`, os cartões do `PnlModeBlock`) e `selection-kind.test.ts`; os testes que contam chamadas (`BotList`, `BotDetail`, `BotWizard`, `PnlScreen`); `envelopes.test.ts` com o caso novo; `prohibited-terms.test.ts` com a lista fechada `CATALOGS` sem catálogo novo; `real-lint.test.ts`, `lint-rules.test.ts` e o guarda do script do tema sem mudança; ESLint sem `style`; o `tsc` reprova um valor novo de `SelectionKind` fora da lista (NFR2.1, NFR12.2, NFR13.2, NFR13.3, NFR14.1, NFR15.1, NFR15.4, NFR15.7, NFR15.8) |
| `admin` | `lint`, `format:check`, `typecheck`, `exec jest --coverage`, `check:api` | que o `apps/admin` não mudou: o `openapi-admin.yaml` não tem `BotSummary`, e a paridade do kit continua verde |
| `contract` | `GuestOpenApiContractTest` e `AdminOpenApiContractTest`; `check:api` do `apps/web` | `openapi-guest.yaml` versionado igual ao gerado, com `selectionKind` opcional e fechado, e `lib/api/schema.d.ts` igual ao gerado dele (NFR15.2) |
| `smoke` | `bash scripts/verify.sh` (Playwright no Chromium) | todos os specs do `verify.sh`, inclusive os ajustados da tabela "Casos afetados" (`u5-bots-decision`, `zz-discovery-paper`, `zz-paper-real-unico`, `zz-u2-screen-width`, `u7-ledger-pnl`, `u3-identity-access`) e o `csp-radix` sem violação (NFR1.4, NFR11.1, NFR12.3) |
| `e2e` | só no push para `main`, depois dos seis jobs; roda o `verify.sh` de novo | a mesma suíte uma segunda vez |
| `txsigner` | `mvnw verify` | que nada do TxSigner mudou |

O workflow `security` (Gitleaks, CodeQL Java e TypeScript, Dependency-Check, `pnpm audit`) continua valendo e roda sobre o diff da U3 sem achado Crítico ou Alto novo (NFR15.5).

## `verify.sh` sem mudança

As linhas 161 e 162 do `scripts/verify.sh` rodam 30 pastas de `apps/web/e2e/`. Os seis specs que a U3 ajusta já estão nelas, e o `canvas-fidelity-slice` não muda; então a U3 não precisa de linha nova nem muda a ordem dos `zz-` (NFR3.1). Nenhum ajuste acrescenta outra entrada da conta do smoke a um spec (limite de 10 entradas por minuto por IP). A conferência que entra no resumo da Unit:

```bash
git diff --quiet <commit-de-partida> HEAD -- scripts/verify.sh && echo 'verify.sh sem mudança'
```

A contagem de casos com `playwright test --list` sobre as pastas do `verify.sh` fica em 111 ou mais (a referência do fim da U2); os casos de `account-real-mode` e `bot-shortcuts` passam a conferir a ausência com `toHaveCount(0)`, sem sair (NFR1.1).

## Antes do push

O `verify.sh` não roda na máquina local (`project.md`, Walking Skeleton). Antes do push da U3 rodam os testes de lista fechada que o `selectionKind` alcança, e a saída vai ao resumo da Unit (NFR1.3; `project.md`, Testing Posture, 2026-12-13):

| Comando | Por quê |
|---|---|
| `sh apps/api/mvnw -B -ntp -f apps/api/pom.xml -Dtest=GuestOpenApiContractTest -Dopenapi.write=true -Dsurefire.failIfNoSpecifiedTests=false test` | grava o `apps/api/openapi/openapi-guest.yaml` gerado com o campo novo, para entrar no mesmo commit |
| `sh apps/api/mvnw -B -ntp -f apps/api/pom.xml -Dtest='GuestOpenApiContractTest,U5OpenApiContractTest,U9OpenApiContractTest,BotSummaryModeTest,BotRoutesIT,RouteRegistryTest' -Dsurefire.failIfNoSpecifiedTests=false test` | contrato gerado igual ao versionado, as listas fechadas dos contratos U5 e U9, o resumo com os três tipos e o enum, e o tenant da rota (o `BotRoutesIT` usa Testcontainers; sem Docker local, ele fica para o job `backend`, e o resumo da Unit registra isso) |
| `pnpm --dir apps/web gen:api` e depois `pnpm --dir apps/web check:api` | `lib/api/schema.d.ts` gerado do `openapi-guest.yaml` novo, no mesmo commit |
| `pnpm --dir apps/admin check:api` | confirma que o contrato do admin não mudou |
| `pnpm --dir apps/web exec jest src/features/dashboard/envelopes.test.ts src/content/prohibited-terms.test.ts src/features/bots src/features/pnl src/features/account src/features/auth src/features/reacceptance src/features/legal src/features/data-requests` | o caso novo do canal ao vivo, a lista fechada de catálogos e os testes das telas da U3 |
| `pnpm --dir apps/admin exec jest src/lib/theme/parity.test.ts` e `pnpm --dir apps/web exec jest src/app/theme.test.ts src/components/ui` | só se algum arquivo de `src/components/ui` mudar; os componentes novos ficam em `src/features/`, então em princípio não roda (NFR1.3) |

O Jest inteiro de cada app também é permitido antes do push.

## Prova do ponto de controle

A prova é o run verde do `ci` do commit da U3, com os jobs `smoke` e `e2e`, mais `backend` e `contract`, porque a Unit muda a API (NFR3.2). O `bash scripts/verify-checkpoint.sh` confere a árvore limpa fora dos registros do AI-DLC, o commit no remoto e o run do `ci` desse SHA verde (ele espera o run quando ainda está rodando), e não roda o `verify.sh` local. Uma falha 429 do Maven Central se resolve repetindo só o job que falhou. O SHA, o número do run, a contagem de casos, a conferência do `verify.sh` e a lista de ajustes de testes (NFR1.4) ficam no resumo da Unit, com a aprovação do fundador.

## Capturas (fim do intent)

O run do `captures` nos dois temas e a comparação lado a lado das pranchetas `WebBots`, `WebBotNovo`, `WebBot`, `WebPnl`, `WebConta`, `WebConvite`, `WebNovoAceite` e `WebTermos` acontecem uma vez só, no fim do intent, depois da U5 (`project.md`, 2026-12-14; NFR4.3). O `captures.yml` não muda (o limite de 180 minutos já está aplicado, commit `9c55737`).

**Pontos de espera W05 e W06.** O `captures.spec.ts` é código do app, não workflow, e a geração de código pode mudá-lo. A captura espera `bot-create-step` (W05) e `wizard-step` (W06) com `toBeVisible` (função `isReady`). Esses dois elementos passam a ser h2 só para leitores de tela (BR2.2). Conferido no código: o `sr-only` do Tailwind 4.3.5 usa `position: absolute`, `width: 1px`, `height: 1px` e `clip-path: inset(50%)`; o `clip-path` não muda a caixa do elemento, que fica com 1 × 1 px, e o `toBeVisible` do Playwright só exige caixa não vazia e `visibility` diferente de `hidden`. Então a espera continua passando e **não precisa mudar**. A geração de código confere isso no primeiro run do spec `u5-bots-decision` no `smoke` (ele lê `wizard-step` com `toHaveText`); se um dia a espera falhar, a troca é para `toBeAttached` ou para a lista "Etapas" (o `ol` com `aria-label` do catálogo), como já previsto no `performance-design.md`. Os demais pontos de espera de W04 a W14 (`bots-counter`, `bot-state`, `pnl-modes`, `account-details`, `invite-code-form`, `invite-not-found`, `reacceptance-version`, `legal-version`) continuam no DOM e visíveis. O W06 continua dependendo de um rascunho da conta do smoke, como hoje.

## Portão de carga e publicação

O `selectionKind` não aciona o portão de carga (Q19 do desenho funcional; NFR7.2): nenhum cenário novo, nenhuma mudança em `scripts/load/`, `scripts/load-test.sh` nem `load-test.yml`. Gatilho de volta ao fundador: se a geração de código mudar a assinatura de `BotSummaryView.of(Bot, Instant)` ou acrescentar consulta ao caminho da lista de bots, a decisão volta a ele antes do commit.

O portão da publicação continua o da U2 (NFR7.3): `ci` e `security` verdes no SHA final, a aprovação do fundador e um run verde do cenário `charts` com a busca no mesmo SHA. Como esse run é feito no SHA final do intent, ele já inclui o código da U3.

## Pendências do fundador (continuam abertas, vindas da U2)

A U3 não acrescenta pendência de workflow. As duas da U2 continuam abertas (conferido no `main` de hoje: o `load-test.yml` ainda não tem a opção `charts`, e o `ci.yml` ainda não tem o passo `node --test`); o texto pronto delas está em `construction/u2-scanner-painel/infrastructure-design/cicd-pipeline.md`:

1. `.github/workflows/load-test.yml`: a opção `charts` com a busca e o limite de 180 minutos. Pré-requisito do portão da publicação.
2. `.github/workflows/ci.yml`: o passo `node --test 'scripts/load/*.test.mjs'` no fim do job `frontend` (proposta do NFR5.1 da U2).

## O que não muda

- Nenhum job novo, nenhuma ação nova, nenhuma permissão nova, nenhum segredo, nenhuma variável de ambiente.
- Nenhuma linha nova no `verify.sh`; o `captures.yml`, o `load-test.yml` e o `scripts/load/` não mudam pela U3.
- Implantação: nenhuma; este intent `mvp` não tem fase de operação. A publicação segue o `deploy.yml` futuro com o portão acima.

## Assumptions & Open Questions

None.
