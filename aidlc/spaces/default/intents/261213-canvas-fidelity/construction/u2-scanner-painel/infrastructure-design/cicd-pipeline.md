# Pipeline de CI — U2 `u2-scanner-painel`

Base: `construction/u2-scanner-painel/nfr-requirements/` (NFR1.1, NFR1.3, NFR1.4, NFR2.1, NFR3.1, NFR3.2, NFR4.3, NFR5.1 a NFR5.6, NFR7.1, NFR7.2, NFR12.3, NFR15.1) e a Q4 (opção recomendada), `nfr-design/performance-design.md` e `security-design.md`, `functional-design/functional-spec.md` (F5), `team.md` (Way of Working: cobertura da CI e pendências da CI do intent; Testing Posture: "Portão de carga da busca de token"; Deployment: "Fidelidade ao canvas e publicação"), `project.md` (Walking Skeleton: prova pelo `ci` e capturas no fim do intent; Testing Posture: listas fechadas antes do push) e os arquivos de hoje `.github/workflows/ci.yml`, `.github/workflows/load-test.yml`, `scripts/load-test.sh`, `scripts/verify.sh` (linha 162) e `apps/api/src/test/java/com/memetrade/infra/WorkflowsTest.java` [desc] [scope].

A U2 não cria workflow nem muda nenhum. O AI-DLC nunca edita `.github/workflows/` nem as linhas de spec do `verify.sh`, que são do fundador (`team.md`, Way of Working). Abaixo, o que prova a U2, o portão de carga da publicação e o texto pronto das duas mudanças do fundador.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.

## Jobs do `ci` que provam a U2

O workflow `ci` roda em todo push para `main`. A U2 é provada pelos jobs que já existem, sem mudança:

| Job | Passos (`ci.yml`) | O que prova na U2 |
|---|---|---|
| `backend` | `mvnw verify` (Spotless, unidade e integração com Testcontainers, JaCoCo 80%, enforcer, ArchUnit) | `TokenSearch`, o parser com `search`, o `build` com `starts_with` e parâmetros ligados, `ScannerSearchIT`, `ScannerCursorTest` (digest com e sem busca), `U7ContractsTest`, `RouteRegistryTest`, contagens de changesets sem mudança (NFR2.1, NFR5.2, NFR5.7, NFR8.1 a NFR8.8); enforcer sem dependência nova (NFR13.2) |
| `frontend` | `pnpm --dir apps/web lint`, `format:check`, `typecheck`, `exec jest --coverage` (piso de 80%) | formulário com a busca, detalhe fixo, cartão "Do scanner", `validateSearch`, `listQuery`, `origin.test.ts` com `/bots/new`, termos proibidos, ESLint sem `style` (NFR2.1, NFR8.14, NFR12.2, NFR14.1, NFR15.2); depois do passo do fundador, também os testes `node:test` de `scripts/load/` (NFR5.1) |
| `admin` | `lint`, `format:check`, `typecheck`, `exec jest --coverage`, `check:api` | testes de paridade entre os apps (`apps/admin/src/lib/theme/parity.test.ts` e os que leem o `apps/web`) e o contrato do admin sem mudança |
| `contract` | `GuestOpenApiContractTest` e `AdminOpenApiContractTest`; `check:api` do `apps/web` | `openapi-guest.yaml` gerado de novo com o parâmetro opcional `search` e os tipos do `apps/web` iguais ao `schema.d.ts` (C1; NFR8.1) |
| `smoke` | `bash scripts/verify.sh` (Playwright no Chromium) | todos os specs do `verify.sh`, inclusive os passos novos do `canvas-fidelity-slice` (busca, sem resultado, `href` do link) e a coleta de CSP (NFR1.4, NFR3.1, NFR12.3) |
| `e2e` | só no push para `main`, depois dos seis jobs; roda o `verify.sh` de novo | a mesma suíte uma segunda vez |
| `txsigner` | `mvnw verify` | que nada do TxSigner mudou |

O workflow `security` (Gitleaks, CodeQL, Dependency-Check, `pnpm audit`) continua valendo (NFR15.1).

## Antes do push

O `verify.sh` não roda na máquina local (`project.md`, Walking Skeleton). Antes do push da U2 rodam, e a saída vai ao resumo da Unit (NFR1.3, NFR5.1; `project.md`, Testing Posture, 2026-12-13):

| Comando | Por quê |
|---|---|
| `sh apps/api/mvnw -B -ntp -f apps/api/pom.xml -Dtest='U7ContractsTest,RouteRegistryTest,GuestOpenApiContractTest,ScannerQueryParserTest,ScannerCursorTest' -Dsurefire.failIfNoSpecifiedTests=false test` | listas fechadas que o parâmetro `search` alcança e o contrato gerado |
| `pnpm --dir apps/web check:api` | tipos do `apps/web` gerados do `openapi-guest.yaml` novo |
| `pnpm --dir apps/web exec jest src/features/auth/origin.test.ts src/app/theme.test.ts src/app/font-guard.test.ts src/components/ui` | lista de retorno com `/bots/new` (NFR15.2) e paridade do lado do web |
| `pnpm --dir apps/admin exec jest src/lib/theme/parity.test.ts src/app src/components src/features/layout` | paridade do lado do admin (o `parity.test.ts` fica em `apps/admin`, não em `apps/web`, como o texto do NFR1.3 deixava supor) |
| `node --test scripts/load/load-test-charts.test.mjs` | os casos puros do `charts` com a busca (NFR5.1) |

O Jest inteiro de cada app também é permitido antes do push.

## Prova do ponto de controle

A prova é o run verde do `ci` do commit da U2, com os jobs `smoke` e `e2e` (NFR3.2). O `bash scripts/verify-checkpoint.sh` confere a árvore limpa fora dos registros do AI-DLC, o commit no remoto e o run do `ci` desse SHA verde (ele espera o run quando ainda está rodando). Uma falha 429 do Maven Central se resolve repetindo só o job que falhou.

A linha `e2e/canvas-fidelity-slice` já está no `scripts/verify.sh` (linha 162, desde o commit `9c55737` do fundador), então a U2 não precisa de linha nova: os passos novos entram no spec que já roda. Antes do `verify-checkpoint.sh`, a conferência da U1 continua no passo do ponto de controle:

```bash
git grep -q 'e2e/canvas-fidelity-slice' HEAD -- scripts/verify.sh && echo 'linha da fatia presente'
```

O SHA, a saída da conferência, o número do run do `ci`, a contagem de casos com `playwright test --list` (111 ou mais, NFR1.1) e a lista de ajustes de testes (NFR1.4) ficam no resumo da Unit. O run do `captures` não faz parte do ponto de controle da U2: ele acontece uma vez só, no fim do intent, depois da U5 (`project.md`, 2026-12-14; NFR4.3); a U2 só acrescenta a captura do detalhe do token à suíte.

## Portão de carga da busca (publicação)

| Etapa | O quê | Quando |
|---|---|---|
| 1 | o fundador cola o texto pronto 1 no `load-test.yml` | depois do commit de código da U2 ou antes dele (o cenário `charts` já existe no `load-test.sh`); sempre antes do run do portão |
| 2 | run manual do `load-test` com `scenario: charts`: `gh workflow run load-test.yml --ref main -f scenario=charts` | com o `main` no SHA final do intent (depois da U5), antes da publicação |
| 3 | conferir que o run é do SHA certo: `gh run view <run> --json headSha,conclusion` | `headSha` igual ao SHA final e `conclusion` igual a `success` |
| 4 | o relatório (artefato `load-test-report`) vai ao resumo da publicação: p95 dos cinco caminhos, memória, universo do run e da sonda, menor `matched` de `CH` e de `PR`, GC e heap | junto com o run |

Uma medida inválida (sonda abaixo dos pisos) ou um p95 acima de 1 s deixa o run vermelho e segura a publicação; nenhum índice nem cache entra sem decisão do fundador com os números (BR1.10, NFR5.2). Esse mesmo run serve ao intent `261211-canvas-charts`, que retoma sobre o SHA final deste (`team.md`, Deployment). Os minutos do Actions do `load-test` ficam por conta do fundador.

## Texto pronto para o fundador

Os dois textos foram aplicados numa cópia fora do repositório e conferidos: os dois arquivos continuam YAML válido, a opção `charts` e o limite de 150 minutos aparecem no `load-test.yml`, e o passo novo fica no fim do job `frontend`. As regras do `WorkflowsTest` continuam valendo: nenhuma ação nova (todas fixadas pelo SHA), nenhuma permissão nova, e a palavra `loadtest` não aparece no `ci.yml` (o teste exige que ela só exista no `load-test.yml`).

### 1. `.github/workflows/load-test.yml` — opção `charts` com a busca

Três trocas. Primeiro, logo antes da linha 26 (`name: load-test`), acrescente o comentário:

```yaml
# 261211-canvas-charts U1 to U3 and 261213-canvas-fidelity U2 (NFR5.1 to NFR5.6, NFR7.1): charts reuses the pnl seed
# of 20 people and seeds by SQL 1 000 more synthetic accounts, 100 synthetic tokens CHRT (24 h of 5-minute samples and,
# since U2, a current price observation that puts them in the scanner list) and 5 000 synthetic tokens PRCE in the list.
# After 60 s of warm-up, for 10 minutes (never less than 270 s), the people read the series of the P&L PAPER, the trend,
# the price series, the scanner list every 15 s (one read in four with a symbol prefix and one in four with a mint, half
# of them with minLiquidity; the fixed prefixes CH and PR are read first) and the dashboard card (limit=4) every minute.
# Gates: p95 at most 1 s for the list without search, with search, with CH, with PR and for the dashboard card, only 200
# answers, api and worker below 900 MB, and an INVALID MEASURE when the probe finds fewer than 5 100 tokens, 100 for CH
# or 5 000 for PR, or when no price pass that wrote more than one hour ended in the window. GC and heap are recorded
# without a gate. Publication with the token search needs a green charts run on the same SHA.
```

Depois, na linha 32, troque:

```yaml
        description: Load scenario (u1, u4, u3, growth, u7, u7-jobs, u6, u5, legal, reacceptance, data-requests, real or pnl-by-mode)
```

por:

```yaml
        description: Load scenario (u1, u4, u3, growth, u7, u7-jobs, u6, u5, legal, reacceptance, data-requests, real, pnl-by-mode or charts)
```

e, logo depois da linha 47 (`          - pnl-by-mode`), acrescente:

```yaml
          - charts
```

Por fim, nas linhas 59 e 60, troque:

```yaml
    # of 360 minutes, as before.
    timeout-minutes: ${{ inputs.scenario == 'real' && 75 || inputs.scenario == 'pnl-by-mode' && 90 || 360 }}
```

por:

```yaml
    # of 360 minutes, as before. charts: the seeds of 261211-canvas-charts (the 2.9 million price samples take the
    # longest), 11 minutes of load and up to 65 minutes waiting for a writing pass of the P&L (100 to 140 minutes expected);
    # 180 leaves room for the search seeds and the universe probe of 261213-canvas-fidelity U2.
    timeout-minutes: ${{ inputs.scenario == 'real' && 75 || inputs.scenario == 'pnl-by-mode' && 90 || inputs.scenario == 'charts' && 180 || 360 }}
```

O limite do `charts` sobe de 150 (texto do intent `261211-canvas-charts`) para 180 minutos: a U2 acrescenta as sementes da busca e a sonda do universo, e com 150 a folga sobre o pior caso esperado (140 minutos) seria de só 10 minutos; um run cancelado por tempo no SHA final seguraria a publicação.

**Pré-requisito do portão.** Sem este texto colado no `load-test.yml`, o `charts` não existe nas opções do workflow e `gh workflow run load-test.yml -f scenario=charts` é recusado; a colagem é pré-requisito da etapa 2 do portão e fica listada no resumo da Unit.

Este texto substitui os trechos do `load-test.yml` dos `code-summary.md` das U1, U2 e U3 do intent `261211-canvas-charts` (o da U3 já trazia a opção inteira e os 150 minutos); basta colar este. O `scripts/load-test.sh` não muda: o ramo `charts` já existe.

### 2. `.github/workflows/ci.yml` — testes `node:test` do cenário de carga (proposta do NFR5.1)

No job `frontend`, logo depois da linha 87 (`        run: pnpm --dir apps/web exec jest --coverage`), acrescente:

```yaml
      # 261213-canvas-fidelity U2 (NFR5.1): the pure node:test cases of scripts/load (no server, no network, under 1 s).
      # The quoted glob is expanded by Node itself; a bare directory argument fails on Node 24.
      - name: Load scenario tests (node:test)
        run: node --test 'scripts/load/*.test.mjs'
```

**Correção do comando do NFR5.1.** O texto do NFR5.1 e do `performance-design.md` falava em `node --test scripts/load/`. Conferido no Node 24.22.1 (a versão do `.nvmrc`): com uma pasta como argumento, o executor trata a pasta como um arquivo de teste e falha (1 teste, 1 falha). Com o glob entre aspas simples, o próprio Node expande o padrão (no Linux do runner o shell não expande): 141 testes de todos os cenários de `scripts/load/`, todos verdes, em cerca de 0,4 s, no commit de partida `5b2ca59`. Essa prova é local (Windows); o job `frontend` roda em `ubuntu-24.04`, e a prova no Linux é o primeiro run do `ci` com o passo. O passo roda todos os cenários, não só o `charts`, porque todos são funções puras sem servidor nem rede.

**Ordem.** O passo pode entrar antes ou depois do commit de código da U2: hoje os 141 testes passam, e a U2 só acrescenta casos ao `load-test-charts.test.mjs`. Se um caso ficar vermelho, o job `frontend` deixa o `main` vermelho e a correção vem no commit seguinte (`team.md`, Way of Working). Enquanto o passo não entra, a prova do teste é a saída local no resumo da Unit (desvio registrado do "verde na CI", NFR5.1).

## O que não muda

- Nenhum job novo, nenhuma ação nova, nenhuma permissão nova, nenhum segredo.
- Nenhuma linha nova no `verify.sh`; o `captures.yml` não muda (o limite de 180 minutos já foi aplicado pelo fundador no commit `9c55737`).
- Implantação: nenhuma; este intent `mvp` não tem fase de operação. A publicação segue o `deploy.yml` futuro com `ci` e `security` verdes no SHA, a aprovação do fundador e o run verde do `charts` acima (NFR7.1).

## Assumptions & Open Questions

None.
