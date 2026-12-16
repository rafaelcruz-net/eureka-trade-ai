# Configuração da CI — intent `261213-canvas-fidelity`

Esta etapa não muda nenhum workflow. O AI-DLC nunca edita `.github/workflows/` nem as linhas de spec do `scripts/verify.sh`: os dois são do fundador (`team.md`, Way of Working). O documento registra o que a CI de hoje roda para este intent, job por job. Depois traz o texto pronto das três mudanças que fecham as pendências de CI deste intent, para o fundador colar.

## Sources

- [desc] Initial description: "Deixar os apps apps/web e apps/admin exatamente iguais ao protótipo do canvas da reestilização v2 (docs/design/reestilizacao-v2/canvas/*.dc.html): fontes, textos, links, layouts e a tela de login (painel de apresentação), inclusive os textos que os specs e os testes Jest leem, que mudam junto com os testes. Ponto de partida: a comparação em docs/design/reestilizacao-v2/comparacao-app-canvas-2026-12-13.md. O que o protótipo mostra e o produto não tem (busca de token, Criar bot PAPER com este token, intervalo de 5 min, a frase Ao entrar você aceita os Termos) vira pergunta do plano."
- [scope] Workflow-selected scope: `mvp`.
- `construction/build-and-test/build-and-test-summary.md`, `test-results.md`, `security-test-instructions.md` e `cross-unit-traceability.md`. Evidência: `ci` 49656009821 e `security` 49656010002, verdes no SHA final `181d1de` (commit da U5). Os registros estão no `9ab45bf`.
- Os `code-summary.md` das Units `u1-base-comum`, `u2-scanner-painel`, `u3-resto-paper`, `u4-real-web` e `u5-admin`.
- O `u2-scanner-painel/infrastructure-design/cicd-pipeline.md`, seções 1 e 2, com o texto pronto que esta etapa reconferiu.
- Os arquivos atuais de `.github/workflows/`: `ci.yml` (231 linhas), `load-test.yml` (86), `captures.yml` (84) e `security.yml` (127). Também foram lidos `scripts/load-test.sh`, `apps/web/package.json`, `apps/web/scripts/guest-bundle-test.mjs`, `apps/web/next.config.ts`, `apps/web/Dockerfile` e `apps/api/src/test/java/com/memetrade/infra/WorkflowsTest.java`.
- O log do `ci` 49656009821, só leitura, por `gh run view`: a duração dos jobs e o tempo do `next build` do web dentro do `smoke`.
- `team.md`: Way of Working, Testing Posture e Deployment. `project.md`: Walking Skeleton, com a regra de 2026-12-14 das capturas no fim do intent, e Mandated.

## Ferramenta e gatilhos

| Item | Valor |
|---|---|
| Ferramenta | GitHub Actions, no repositório privado `rafaelcruz-net/eureka-trade-ai` |
| Tronco | `main`, com commits direto. Uma CI vermelha se corrige no commit seguinte |
| `ci` | todo PR, todo push para `main` e `workflow_dispatch`; `concurrency` por ref, com cancelamento |
| `security` | todo PR e todo push para `main` |
| `load-test` | só manual (`workflow_dispatch`, com escolha do cenário) |
| `captures` | só manual (`workflow_dispatch`); `timeout-minutes: 180` desde o `9c55737` |
| Permissões | `contents: read` no topo de todos. O job `sast` acrescenta só `actions: read`. Nenhum `write` |
| Ações de terceiros | fixadas pelo SHA do commit; o `WorkflowsTest` confere |
| Palavra `loadtest` e variáveis `LOADTEST_*` | só no `load-test.yml`; o `WorkflowsTest` (testes `u3` e `u7`) falha se aparecerem em outro workflow |

## Workflow `ci`: o que roda para este intent

Duração no `ci` 49656009821:
- `backend`: 35 min;
- `smoke`: 27 min;
- `e2e`: 26 min, depois dos seis jobs;
- `frontend`: 1 min 30 s;
- `admin`: 1 min;
- `contract`: 1 min;
- `txsigner`: 1 min.

| Job | Passos (`ci.yml`) | O que prova deste intent |
|---|---|---|
| `backend` (linhas 20 a 68) | `docker compose config` das duas composições; `mvnw verify` da API (Spotless, Surefire, Failsafe com Testcontainers, ArchUnit, enforcer, JaCoCo ≥ 80%); `promtool` nos 7 arquivos de regras | busca da U2: `TokenSearch`, parser com `search`, `starts_with` com parâmetro ligado, `ScannerSearchIT`, `ScannerCursorTest` (termo no `filtersDigest`), `RouteRegistryTest`, `U7ContractsTest`; `selectionKind` da U3 (`BotRoutesIT`); enforcer sem dependência nova. Resultado: 3 006 testes de unidade e 2 075 de integração, 0 falhas |
| `frontend` (linhas 70 a 87) | `install --frozen-lockfile`, `lint`, `format:check`, `typecheck`, `jest --coverage` (piso de 80%) | `apps/web`: a moldura, a entrada, "desconhecido", o scanner com a busca, o painel, o resto do PAPER, as telas do REAL, `prohibited-terms`, `font-guard`, `theme`, `real-lint`, `lint-rules`, `styles-guard` e `h1-guard`. Resultado: 1 960 testes, 95,09% de linhas. **Não roda** `node --test` de `scripts/load/` nem `check:bundle` (pendências b e c abaixo) |
| `admin` (linhas 158 a 177) | `install`, `lint`, `format:check`, `typecheck`, `jest --coverage` (piso de 80%), `check:api` | U5: telas `Admin*`, kill switch com o motivo na tela, 52 combinações de LGPD, `prohibited-terms` do admin e paridade com o web. Resultado: 835 testes, 92,98% de linhas |
| `contract` (linhas 89 a 117) | `GuestOpenApiContractTest` e `AdminOpenApiContractTest`; `check:api` do web | `openapi-guest.yaml` com o parâmetro opcional `search` (U2) e o `selectionKind` só de leitura (U3); `schema.d.ts` gerado igual |
| `smoke` (linhas 119 a 157) | Playwright Chromium; `bash scripts/verify.sh` com `IMAGE_TAG` e `BUILD_SHA` iguais ao SHA | 111 casos ("Running 111 tests", "111 passed (21.8m)"): os 110 da base `0367a99` mais o `e2e/canvas-fidelity-slice`, linha 162 do `verify.sh`. A imagem do web é montada aqui (`pnpm build` no Docker, 66 s) |
| `txsigner` (linhas 178 a 197) | `mvnw verify` do TxSigner | nada do TxSigner mudou; 261 testes |
| `e2e` (linhas 199 a 231) | só no push para `main`, depois dos seis jobs: `verify.sh` de novo | os mesmos 111 casos, verdes |

## Workflow `security` (4 jobs)

| Job | Comandos | Bloqueia |
|---|---|---|
| `secrets` | Gitleaks na versão de `.gitleaks-version`, com o checksum conferido: histórico (`git`) e árvore (`dir`) | qualquer achado |
| `sast` (`java-kotlin`, `javascript-typescript`) | CodeQL v3.29.5, com `upload: never` | achado de nível `error` (Crítico/Alto); `warning` só avisa |
| `dependencies` | `SecurityExceptionsTest`; supressões geradas de `security/exceptions.yml`; OWASP Dependency-Check com `-DfailBuildOnCVSS=7`; `pnpm audit --audit-level high` nos dois apps | CVSS ≥ 7, achado Alto ou Crítico, exceção vencida |

Este intent não acrescentou pacote nem exceção: a lista fechada do `real-lint.test.ts` dos dois apps não mudou. O `security` 49656010002 ficou verde no `181d1de`. Em `9c55737` e `08753ae`, um job de CodeQL ou do Dependency-Check falhou, sem causa apurada. Isso está registrado no Build and Test e foi superado pelo SHA final.

## Workflows manuais

| Workflow | Situação neste intent |
|---|---|
| `load-test` | O `scripts/load-test.sh` já tem o ramo `charts` (linhas 150 a 159), e o código do cenário com a busca está em `scripts/load/charts.mjs`. **O `load-test.yml` ainda não oferece `charts`**: o único jeito de rodar o portão de carga da busca é colar o texto (a). Último run do workflow: 46555212466, em 2026-12-01 |
| `captures` | O `timeout-minutes: 180` já está aplicado (linha 23). A suíte fotografa os dois apps nos dois temas, mais a entrada do admin e o detalhe do token. Ela grava as imagens nas pastas do registro `261206-frontend-redesign`, que o passo "Collect the screenshots" recolhe no artefato `screens`. Não houve nenhum run neste intent; o último foi o 48359093598 (`04b582f`, 2026-12-09). Pela regra do `project.md` de 2026-12-14, o run e a revisão visual acontecem uma vez só, agora, no fim do intent. O workflow não precisa de mudança |

## Texto pronto para o fundador

Os três textos foram aplicados numa cópia de `ci.yml` e `load-test.yml` fora do repositório, no scratchpad da sessão, e conferidos por script:
- os dois arquivos continuam YAML válido;
- `permissions` do topo continua `{contents: read}`, sem nenhum `write`;
- nenhuma ação nova; toda ação continua fixada por SHA de 40 caracteres;
- o `ci.yml` continua sem `loadtest`, `LOADTEST_` e `INVITE_LOOKUP`;
- o `load-test.yml` passa a oferecer `charts`, com o limite de 180 minutos.

Nenhum teste do `WorkflowsTest` muda.

Os números de linha abaixo são os dos arquivos de hoje. Aplique cada arquivo **de baixo para cima**, para que uma inserção não desloque a âncora seguinte, ou localize a âncora pelo texto citado.

### (a) `.github/workflows/load-test.yml`: opção `charts` com 180 minutos

O texto é o da seção 1 do `u2-scanner-painel/infrastructure-design/cicd-pipeline.md`, igual ao copiado no `code-summary.md` da U2. Conferido contra o `load-test.yml` de hoje, ele **continua valendo sem mudança**:
- as quatro âncoras estão nas mesmas linhas: 26, 32, 47 e 59 a 60;
- o arquivo não muda desde o `9c55737`;
- o ramo `charts` do `load-test.sh` aceita o valor;
- os 149 testes `node:test` de `scripts/load/` passam no Node 24.22.1 do `.nvmrc`.

Ele substitui os trechos do `load-test.yml` do intent `261211-canvas-charts`, que tinham 150 minutos.

**a.4, linhas 59 e 60.** Troque:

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

**a.3, depois da linha 47** (`          - pnl-by-mode`), acrescente:

```yaml
          - charts
```

**a.2, linha 32.** Troque:

```yaml
        description: Load scenario (u1, u4, u3, growth, u7, u7-jobs, u6, u5, legal, reacceptance, data-requests, real or pnl-by-mode)
```

por:

```yaml
        description: Load scenario (u1, u4, u3, growth, u7, u7-jobs, u6, u5, legal, reacceptance, data-requests, real, pnl-by-mode or charts)
```

**a.1, logo antes da linha 26** (`name: load-test`), acrescente:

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

Depois de colar, com o `main` no SHA final do intent, rode:

```bash
gh workflow run load-test.yml --ref main -f scenario=charts
gh run view <run> --json headSha,conclusion
```

O `headSha` tem de ser igual ao SHA a publicar e o `conclusion`, `success`. Pelo `team.md` (Deployment), o mesmo run serve ao intent `261211-canvas-charts`. Os minutos do Actions do `load-test` ficam por conta do fundador.

### (b) e (c) `.github/workflows/ci.yml`: dois passos no fim do job `frontend`

Os dois passos entram juntos, logo depois da linha 87 (`        run: pnpm --dir apps/web exec jest --coverage`), antes da linha em branco que separa o job `contract`. A indentação é a dos outros passos do job (6 espaços antes do `-`).

```yaml
      # 261213-canvas-fidelity U2 (NFR5.1): the pure node:test cases of scripts/load (no server, no network, under 1 s).
      # The quoted glob is expanded by Node itself; a bare directory argument fails on Node 24.
      - name: Load scenario tests (node:test)
        run: node --test 'scripts/load/*.test.mjs'
      # 261213-canvas-fidelity (NFR15, AC1.6.13; ADR-009): the guest build must not carry any administrative route nor
      # the administrative specification. check:bundle reads apps/web/.next, so next build runs first (about 1 minute,
      # no secret, no network besides the pnpm store already installed).
      - name: Guest build without administrative code
        env:
          NEXT_TELEMETRY_DISABLED: '1'
        run: |
          pnpm --dir apps/web build
          pnpm --dir apps/web check:bundle
```

Os dois passos são independentes. O fundador pode colar só um bloco: o (b) são as 4 primeiras linhas, e o (c), as 9 últimas.

**Sobre o (b).** O comando é o da U2, já corrigido: com uma pasta como argumento (`node --test scripts/load/`), o Node 24 trata a pasta como arquivo de teste e falha. Com o glob entre aspas simples, o próprio Node expande o padrão. Conferido nesta etapa, no Windows, no Node 24.22.1: 149 testes, 149 verdes, em 0,41 s. A prova no Linux do runner é o primeiro run do `ci` com o passo. O texto não contém `loadtest` (o caminho é `scripts/load/`), então o `WorkflowsTest` continua verde. Esse passo fecha o alvo LOAD-NODETEST-CI e a parte "na CI" do NFR5.1.

**Sobre o (c).** Fatos conferidos:
- **Comando.** O `apps/web/package.json` define `"check:bundle": "node scripts/guest-bundle-test.mjs"` e `"build": "next build"`.
- **O `next build` antes é obrigatório.** O `guest-bundle-test.mjs` lê `apps/web/.next`. Sem a pasta, sai com o código 1 e a mensagem `apps/web/.next is missing; run "pnpm --dir apps/web build" first.`; sem nenhum arquivo lido, também falha. Por isso o passo roda o build e o `check:bundle` no mesmo `run`.
- **O build não pede segredo nem variável.** O `Dockerfile` do web roda `pnpm build` sem nenhum `ARG` nem `ENV`, além de `NEXT_TELEMETRY_DISABLED=1`, que o passo repete. As fontes são locais (`next/font/local`), então o build não busca nada na rede. O `next.config.ts` usa `output: 'standalone'`. A pasta `.next/` está no `.gitignore` e não suja a árvore.
- **Custo estimado.** No `ci` 49656009821, o `pnpm build` do web dentro do Docker do `smoke` levou 66 s ("DONE 65.6s"; 66,6 s no `e2e`). Esse tempo inclui o lint e a checagem de tipos que o Next 15.5 roda no build, em paralelo com o build do admin. No runner, fora do Docker e com as dependências já instaladas pelo passo `install`, a estimativa é de 1 a 1,5 min, mais menos de 1 s do `check:bundle`, que lê cerca de 926 arquivos ("926 files of the guest build", medida local na U4).
- **Efeito no job e no run.** O job `frontend` passa de cerca de 1 min 30 s para cerca de 2 min 30 s a 3 min. O tempo total do `ci` **não muda**: o `frontend` roda em paralelo com o `backend` (35 min) e com o `smoke` (27 min), e o `e2e` já espera o `backend`. O custo real é de cerca de 1 a 1,5 minuto de Actions a mais por run do `ci`, em todo PR e push para `main`.
- **Alternativa mais barata.** `pnpm --dir apps/web build --no-lint` economizaria uns 10 s, porque o lint já roda no passo `lint`. O texto usa o build sem o `--no-lint` para ser o mesmo build que vai na imagem.

Esse passo fecha o alvo GUARD-BUNDLE e a parte "quando a CI roda" do AC1.6.13.

**Correção de leitura.** O `team.md` não diz, ao pé da letra, que o `guest-bundle-test.mjs` roda no job `frontend`. Ele o lista entre os testes de segurança que "continuam verdes" (Testing Posture, "o que não muda", linha 469), e a "Cobertura da CI" do `frontend` cita só lint, formatação, tipos e Jest. Quem pede a prova na CI é o AC1.6.13 do intent ("When a CI roda"). Se o fundador não colar o (c), quem precisa de ajuste é o AC1.6.13, ou a prova passa a ser o comando local registrado no resumo, e não o `team.md`. Essa é a Q2 de `ci-pipeline-questions.md`.

## O que não muda

- Nenhum job novo, nenhuma ação nova, nenhuma permissão nova, nenhum segredo.
- O `captures.yml` e o `security.yml` não mudam.
- O `scripts/verify.sh` não muda: a linha `e2e/canvas-fidelity-slice` está nele desde o `9c55737`, com 111 casos.
- Implantação: nenhuma. Este intent `mvp` não tem fase de operação, e a publicação segue o `deploy.yml` futuro (`team.md`, Deployment).

## Pendências de sempre da CI (`team.md`), sem mudança neste intent

- Ações em Node 24 e CodeQL v4 (texto pronto no `ci-config.md` do intent `261113-trading-real-bot`).
- Proteção do download do Maven: o 429 do Maven Central voltou a derrubar jobs neste intent, e cada um passou ao repetir só o job.
- `terraform fmt`, `validate` e `test` e o Checkov na CI.
- O `deploy.yml`, antes da primeira implantação, só com o Environment `mainnet`. Antes dele, o `WorkflowsTest` passa a aceitar `id-token: write` só nesse arquivo; esse teste já existe.

## Artefatos

Não há repositório de artefatos novo. As imagens continuam marcadas com o SHA do commit (`IMAGE_TAG`), e a publicação delas no ECR fica com o `deploy.yml` e com o passo do fundador com MFA. Os relatórios ficam anexados ao run: `backend-coverage`, `smoke-report`, `codeql-*`, `dependency-check`, `load-test-report`, `screens` e `captures-report`.

## Assumptions & Open Questions

- [assumption] O `next build` fora do Docker passa no runner como passa dentro dele. A árvore completa, com `e2e/` e os testes, já passa no `lint` e no `typecheck` do mesmo job, que são as checagens que o build repete. A prova é o primeiro run do `ci` com o passo (c). Se ele falhar, a correção vem no commit seguinte, pela regra do tronco.
- [assumption] O custo de 1 a 1,5 min do passo (c) é uma estimativa, feita com o build dentro do Docker do `smoke` (66 s). O tempo medido no primeiro run substitui a estimativa.
- A decisão de colar (b) e (c) está em `ci-pipeline-questions.md` (Q1 e Q2). A Q2 fica sem resposta por ser decisão de segurança.
