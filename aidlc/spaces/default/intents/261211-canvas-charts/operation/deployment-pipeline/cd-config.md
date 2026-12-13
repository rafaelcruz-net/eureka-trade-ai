# Configuração da entrega — intent `261211-canvas-charts`

Base: `construction/ci-pipeline/ci-config.md` e `quality-gates.md`, `verification/phase-check-construction.md`, os `infrastructure-design/infrastructure-specification.md` e `cicd-pipeline.md` e os `code-generation/code-summary.md` das Units `u1-pnl-chart`, `u2-scanner-trend` e `u3-token-price-chart`, o texto pronto do `deploy.yml` (`261113-trading-real-bot/operation/deployment-pipeline/cd-config.md`, seção 4.4) com as mudanças do `261201-mainnet-beta-launch` (`construction/u1-launch-hardening/infrastructure-design/cicd-pipeline.md`, seção 3), `.github/workflows/load-test.yml`, `apps/api/src/test/java/com/memetrade/infra/WorkflowsTest.java`, `infra/terraform/` (`main.tf`, `modules/services/`), team.md (Deployment, Way of Working), project.md (Mandated) e `deployment-pipeline-questions.md` (Q1 A, Q2 A, Q3 A e o resumo confirmado de novo em 2026-12-13).

Este intent não implanta nada e não cria recurso AWS (team.md, "Gráficos do canvas e publicação"). Este documento deixa pronta a publicação, que segue o fluxo do team.md quando o fundador decidir publicar.

## Fluxo

1. Commit de `main` com `ci` e `security` verdes. O código das três Units está no `b08d6de` (`ci` 49163904407 e `security` 49163904496 verdes); qualquer commit posterior verde também serve.
2. Run verde do `load-test` com o cenário `charts` no mesmo SHA, com o título `load-test charts <SHA>` (Q2 A). As rotas de série, a lista do scanner com `change24h` e a tendência são leituras pesadas do servidor (team.md, "Portão de carga das rotas novas"; project.md, Mandated).
3. Passo do fundador com MFA (TxSigner). Este intent não muda o TxSigner (nenhum commit em `apps/txsigner/` desde o `c4b3d80`). O passo só põe a etiqueta do SHA novo no digest que já está em serviço (seção "Passo do fundador sem mudança no TxSigner").
4. `deploy.yml` (`workflow_dispatch`) com `sha=<SHA>`, `mode=deploy` e `load_scenarios=charts`, no Environment `mainnet`, com a aprovação do fundador e credencial AWS por OIDC.
5. `db-migrate` antes da troca das tarefas: changesets `0035` e `0036`, só de expansão.
6. Rolling no ECS do `api-worker`, depois do `web` e do `admin`, com circuit breaker e volta automática.
7. Smoke da implantação e 10 minutos de observação.

O `deploy.yml` ainda não existe, e o trecho do `load-test.yml` ainda não foi colado. Os dois são pendências do responsável antes da primeira implantação (team.md, Pendências da CI; `ci-config.md`, ação 1).

## Matriz de promoção entre ambientes

Não existe devnet nem staging (team.md, Deployment; project.md, Mandated). Cada etapa só começa com a anterior cumprida, e o fundador é o único que aprova.

| # | Ambiente | Portões | Quem aprova | Evidência |
|---|---|---|---|---|
| 0 | `local` (Windows, Docker Compose, mercado simulado) | o código sobe e os specs passam. Desde 2026-12-12 a prova não roda na máquina local: a CI repete o `verify.sh` inteiro (project.md, Walking Skeleton) | o fundador, ao pedir o commit | o próprio commit em `main` |
| 1 | `ci` (GitHub Actions) | todos os portões de `quality-gates.md` no `ci` (7 jobs, 110 casos de ponta a ponta no `smoke` e no `e2e`) e no `security`; mais o `load-test` `charts` verde no SHA | automático: o job `verify` do `deploy.yml` confere os três | IDs dos runs `ci`, `security` e `load-test charts <SHA>` |
| 2 | `mainnet` (conta AWS `mainnet`, `us-east-1`) | guarda de configuração (rede `MAINNET`, saídas do REAL desligadas, sem perfil de teste, dois RPC, `MEMETRADE_REAL_FOUNDER_USER_ID`); TxSigner do SHA em serviço; `db-migrate` com saída 0; rolling `COMPLETED`; smoke verde; 10 minutos sem alarme e com 5xx dos alvos até 1% | o fundador, revisor obrigatório do Environment `mainnet` | run `deploy mainnet <SHA> (deploy)` verde, com a aprovação registrada pelo GitHub e o resumo |
| 3 | convites (até 20 pessoas, só PAPER) | não é uma implantação. Exige o critério deste intent (7 dias completos de retratos, Q3 A) e as condições já afirmadas (`deployment-strategy.md`, "Critério dos convites") | o fundador | gráfico 7D da conta do fundador sem "histórico desde" e sem lacuna de mais de 6 horas, mais o registro das demais condições |

## Portão de implantação

| Condição | Como é conferida | Situação |
|---|---|---|
| `ci` verde no SHA, em `main` | job `verify`: um run `ci.yml` com `conclusion=success` para `head_sha=<SHA>` e `branch=main` | cumprida no `b08d6de` |
| `security` verde no SHA, em `main` | o mesmo, com `security.yml` | cumprida no `b08d6de` |
| `load-test` `charts` verde no SHA | job `verify`: para cada nome de `load_scenarios`, um run do `load-test.yml` com `conclusion=success`, `head_sha=<SHA>` e título exatamente `load-test <cenário> <SHA>`. Um run de outro cenário não serve, e um run antigo sem `run-name` também não (Q2 A) | ainda não executado (Performance Validation) |
| Aprovação do fundador | revisor obrigatório do Environment `mainnet`; o resumo do job `verify` traz a lista de conferência | na implantação |

O `load-test` roda no SHA da ref disparada (`IMAGE_TAG: ${{ github.sha }}`). Para o título trazer o SHA a implantar, o run é disparado numa ref cuja ponta é esse SHA. Pode ser `main`, enquanto ela não andou, ou uma tag anotada `vAAAA.MM.DD-N` nesse commit (team.md, Versões e releases):

```bash
git tag -a v2026.12.14-1 -m "canvas-charts release candidate" <SHA> && git push origin v2026.12.14-1
gh workflow run load-test.yml --ref v2026.12.14-1 -f scenario=charts
```

O job `verify` filtra o `load-test` por `head_sha`, sem filtrar a branch, e por isso aceita o run de uma tag. O `ci` e o `security` continuam exigidos em `main`.

## Migrações deste intent

Todas só acrescentam (expand) e rodam no `db-migrate`, com o login dono do esquema (`memetrade_owner`), antes da troca das tarefas. Nenhuma remove ou altera coluna existente, e nenhuma é revertida em produção.

| Changeset | O que faz | Unit |
|---|---|---|
| `0035-pnl-snapshot` | cria `pnl_snapshot` (chave `tenant_id`, `user_id`, `hour_start`; `mode` só `PAPER`; `status` `KNOWN` com `amount` ou `UNKNOWN` com `unknown_reason = 'PRICE_UNKNOWN'`) e o índice `pnl_snapshot_hour_idx` | U1 |
| `0035-pnl-snapshot-privileges` | tira `UPDATE`, `TRUNCATE`, `REFERENCES` e `TRIGGER` de todo login que não é o dono; o login da aplicação fica com `SELECT`, `INSERT` e `DELETE` (a limpeza de 31 dias) | U1 |
| `0036-hourly-token-price` | cria `hourly_token_price` (chave `chain`, `mint`, `hour_start`; `KNOWN` com `price` ou `UNKNOWN` sem preço) e o índice `hourly_token_price_hour_idx` | U3 |
| `0036-hourly-token-price-privileges` | o mesmo corte de privilégios; o login da aplicação fica com `SELECT`, `INSERT` e `DELETE` (a limpeza de 7 dias) | U3 |

As tabelas não têm chave estrangeira. A gravação nunca trava o ledger, os bots, as contas nem o registro de tokens, e uma imagem anterior roda com as duas tabelas presentes e sem uso. Se o `db-migrate` falhar no meio (por exemplo, o `0035` aplicado e o `0036` não), o job para antes de qualquer troca, a imagem em serviço continua rodando, e a implantação seguinte aplica o que faltou.

## Flags

Este intent não tem flag nova. As duas passadas (retratos do P&L PAPER e preço horário) valem desde a primeira implantação, sem flag.

| Flag | Valor | Mudança neste intent |
|---|---|---|
| `memetrade.real.enabled` e `txsigner.real.enabled` | como estão na mainnet: desligadas até o rollout do REAL | nenhuma |
| `memetrade.real.close-requests.enabled` (`261201-bot-delete-discovery`) | desligada até a implantação só da flag daquele intent | nenhuma |
| `MEMETRADE_REAL_EXITS_ENABLED` | `false`; a guarda do `deploy.yml` recusa `true` | nenhuma |

As flags continuam como variáveis de ambiente das definições de tarefa, versionadas no Terraform. Mudar uma flag é uma implantação auditada separada, nunca junto com código (team.md, Flags).

## Configuração do `worker`

Os pools do `worker` (`SCHEDULER_POOL_SIZE = "32"` e `DB_POOL_MAX_SIZE = "40"`) já estão no `infra/terraform/main.tf` de `main`, com o comentário da U1 (NFR7.8). A imagem nova exige esses valores na `RuntimeSettingsGuard`, e a imagem anterior aceita de 31 a 33 e de 39 a 48. Por isso, o `apply` com esses números vem antes da implantação do SHA e não depende da ordem. A API e o TxSigner não mudam, e nenhuma variável nova entra.

## Artefatos

Imagens da API (a mesma do `worker` e do `db-migrate`), do web e do admin, marcadas com o SHA do commit e postas na definição de tarefa pelo digest. Não há repositório de artefatos novo. O TxSigner não muda.

## Passo do fundador sem mudança no TxSigner

O `deploy.yml` confere, só por leitura, que o serviço `txsigner` roda a imagem com a etiqueta do SHA implantado. Como `apps/txsigner/` não mudou, o fundador não precisa construir nem trocar a revisão. Ele só acrescenta a etiqueta do SHA novo ao digest que já está em serviço. As etiquetas do ECR são imutáveis, mas acrescentar uma etiqueta nova a uma imagem existente é permitido. Da máquina dele, com o perfil de administração e MFA:

```bash
export AWS_PROFILE=<perfil de administração com MFA>   # a definir
NAME=$(terraform -chdir=infra/terraform output -json github_environment_variables | jq -r .NAME_PREFIX)
SHA_EM_SERVICO=<SHA da etiqueta do TxSigner em serviço>
SHA=<SHA a implantar>
# 1. O TxSigner não mudou entre os dois commits; se a saída não for vazia, use o passo completo (4.6 do 261113).
git diff --stat "${SHA_EM_SERVICO}" "${SHA}" -- apps/txsigner
# 2. Mesma imagem, etiqueta nova.
MANIFEST_TYPE=$(aws ecr batch-get-image --repository-name "${NAME}/txsigner" \
  --image-ids imageTag="${SHA_EM_SERVICO}" --query 'images[0].imageManifestMediaType' --output text)
aws ecr batch-get-image --repository-name "${NAME}/txsigner" --image-ids imageTag="${SHA_EM_SERVICO}" \
  --query 'images[0].imageManifest' --output text > /tmp/txsigner-manifest.json
aws ecr put-image --repository-name "${NAME}/txsigner" --image-tag "${SHA}" \
  --image-manifest file:///tmp/txsigner-manifest.json --image-manifest-media-type "${MANIFEST_TYPE}"
# 3. Conferir: os dois digests são iguais.
aws ecr describe-images --repository-name "${NAME}/txsigner" \
  --image-ids imageTag="${SHA_EM_SERVICO}" imageTag="${SHA}" --query 'imageDetails[].imageDigest'
```

Na **primeira publicação**, quando nenhum TxSigner está em serviço, vale o passo completo do `261113-trading-real-bot/operation/deployment-pipeline/cd-config.md`, seção 4.6, para o SHA a implantar.

## `load-test.yml`: texto completo para colar

Este é o arquivo inteiro, pronto para substituir `.github/workflows/load-test.yml`. Ele junta o trecho da U3 (`construction/u3-token-price-chart/code-generation/code-summary.md`, "Ações do fundador"; o mesmo da ação 1 do `ci-config.md`) e a linha `run-name` de Q2 A. Em relação ao arquivo de hoje, só muda isto:

- o bloco de comentário do cenário `charts` e a nota do `run-name` no cabeçalho;
- `run-name: load-test ${{ inputs.scenario }} ${{ github.sha }}`;
- `charts` na descrição e nas opções do `scenario`;
- `inputs.scenario == 'charts' && 150` no `timeout-minutes`, com o comentário.

As ações continuam fixadas pelos mesmos SHAs, e as permissões continuam `contents: read`. O texto passou no `rhysd/actionlint:1.7.7` (com `shellcheck`) sem aviso, e não tem nenhum `: write`.

```yaml
# Manual load test (cicd-pipeline.md Q4): profiles test,loadtest raise the login limit and, since U3, the invitation
# lookup limit ONLY here; 20 simulated users, one action every 2 s. Scenario u1 fails when p95 of challenge, verify or
# list exceeds 300 ms; u4 adds the filtered list and the assessment; u3 adds the verification with an invitation
# (500 ms) and the invitation lookup and Account screen (300 ms); growth only records. U7: u7 runs the load cycle
# driver of the loadtest profile (p95 execute 250 ms, C5 routes 1 s, query plans) and u7-jobs the 30-minute rounds of
# the marking and the pending close (10 s each). U6: u6 runs the load risk driver (p95 evaluate 250 ms in each window,
# C21 1 s, purge batches 100 ms, query plans). U5: u5 runs the worker cycles with the stopwatch of the loadtest profile
# (p95 cycle 2 s, barrier plus execution 500 ms, C4 routes 1 s, S5 screen 2 s, live channel 4 s, no stale-data
# decision, worker pool at most 14 connections).
# 261113-trading-real-bot (operation/performance-validation): real runs the REAL stack of the e2e (TxSigner, kms-sim,
# local Solana validator, recorded Jupiter) with the pilot times 2: 21 bot wallets with 3 REAL bots each, 20 people on
# the screen and an administrator for 15 minutes, "vender tudo e sacar" in 5 wallets for 5 minutes and a burst of 21
# withdrawals in 10 s every minute for 5 minutes. It fails on any missed target of the requirements, any error, any
# duplicate transaction, any growing queue or more than 60 signatures per wallet and minute. CI environment, never
# devnet, mainnet nor a real KMS; every secret is ephemeral (scripts/load-test.sh).
# 261121-paper-real-unico U2 (nfr-requirements NFR1.1 to NFR1.9): pnl-by-mode seeds 20 people with 5 PAPER and 5 REAL
# bots and 2 years of orders each (4 per bot per day, synthetic, test,loadtest profiles only) and runs 20 users reading
# the P&L by mode and the REAL P&L every 2 s for 10 minutes. It fails when p95 of GET /api/v1/pnl/by-mode exceeds 1 s,
# when p95 of the REAL attribution read on the P&L path exceeds 500 ms, on any error, any
# reconciliation mismatch, REAL blocks UNAVAILABLE by timeout above 0.5% of the reads, any other REAL block UNAVAILABLE,
# a pending pool, more than 900 MB in a container or the main REAL ledger read without its index.
# Since 261121-paper-real-unico U3 (NFR1.6): it also reads C4 with RANGE of 30 and 366 days, the first and the next
# page of C5 and C6 with ALL, RANGE of 30 days and RANGE of 366 days, and fails when the p95 of any of these 7 reads,
# timed by the client, exceeds 1 s. The report keeps the gates of the U2 and of the U3 in two groups, each with its
# own result (docs/perf/u2-real-bot-pnl-<date>.md and docs/perf/u3-pnl-views-<date>.md).
# 261211-canvas-charts U1, U2 and U3 (US4.3; U1 NFR1.1 to NFR1.3, NFR7.5; U2 BR5.2, NFR1.1 to NFR1.5; U3 BR6.3, NFR1.1
# to NFR1.4): charts reuses the pnl seed of 20 people and seeds by SQL 1 000 more synthetic accounts, 24 h of 5-minute
# samples of 100 synthetic tokens for the trend and 5 000 synthetic tokens in the list of the scanner (24 h of samples in
# the two simulated sources, about 2.9 million samples, and 20 000 hourly points older than 7 days). At the end of the
# 60 s warm-up it deletes the recent hourly points, so the price pass of the worker recovers 23 hours, and for 10 minutes
# the people read the series of the P&L PAPER (1D, 7D, 30D), the scanner list every 15 s, the trend of 100 tokens once a
# minute and the price series of one token (1h, 4h, 1D) every 10 s. Gates: p95 at most 1 s per route and per window,
# only 200 answers, every trend answer with its 100 items, api and worker below 900 MB, the P&L pass over the 1 000
# accounts below 5 minutes, and an INVALID MEASURE when no price pass that wrote more than one hour ended in the window.
# The GC, the heap, the duration of the price pass, the slowest hour and purge batch and the size of the hourly table are
# recorded without a gate (docs/perf/u1-pnl-chart-<date>.md).
# 261211-canvas-charts (operation/deployment-pipeline, Q2 A): the run-name "load-test <scenario> <commit SHA>" is the
# proof that deploy.yml reads (input load_scenarios): one green run of each requested scenario for the commit deployed.
name: load-test
run-name: load-test ${{ inputs.scenario }} ${{ github.sha }}

on:
  workflow_dispatch:
    inputs:
      scenario:
        description: Load scenario (u1, u4, u3, growth, u7, u7-jobs, u6, u5, legal, reacceptance, data-requests, real, pnl-by-mode or charts)
        type: choice
        options:
          - u1
          - u4
          - u3
          - growth
          - u7
          - u7-jobs
          - u6
          - u5
          - legal
          - reacceptance
          - data-requests
          - real
          - pnl-by-mode
          - charts
        default: u1

permissions:
  contents: read

jobs:
  load:
    runs-on: ubuntu-24.04
    # real: about 25 minutes of load plus the image builds, the validator, the TxSigner and the setup of the 21 wallets
    # (45 to 55 minutes expected). pnl-by-mode: the seed of 20 people with 2 years of orders plus 11 minutes of load
    # with the 9 reads of the U2 and the U3 (45 to 70 minutes expected). The other scenarios keep the GitHub default
    # of 360 minutes, as before.
    # charts: the seeds of the U1, the U2 and the U3 (the 2.9 million samples of the price take the longest), 11 minutes
    # of load and up to 65 minutes waiting for a writing pass of the P&L (100 to 140 minutes expected).
    timeout-minutes: ${{ inputs.scenario == 'real' && 75 || inputs.scenario == 'pnl-by-mode' && 90 || inputs.scenario == 'charts' && 150 || 360 }}
    steps:
      - uses: actions/checkout@11bd71901bbe5b1630ceea73d27597364c9af683 # v4.2.2
      - uses: actions/setup-java@c5195efecf7bdfc987ee8bae7a71cb8b11521c00 # v4.7.1
        with:
          distribution: temurin
          java-version: '21'
          cache: maven
      - uses: actions/setup-node@49933ea5288caeca8642d1e84afbd3f7d6820020 # v4.4.0
        with:
          node-version-file: .nvmrc
      - name: Start the environment with test,loadtest and run the load
        env:
          SPRING_PROFILES_ACTIVE: test,loadtest
          LOGIN_RATE_LIMIT_PER_MINUTE: '100000'
          INVITE_LOOKUP_RATE_LIMIT_PER_MINUTE: '100000'
          LOAD_SCENARIO: ${{ inputs.scenario }}
          IMAGE_TAG: ${{ github.sha }}
        run: bash scripts/load-test.sh
      - uses: actions/upload-artifact@ea165f8d65b6e75b540449e92b4886f43607fa02 # v4.6.2
        if: always()
        with:
          name: load-test-report
          path: |
            load-test-report.json
            docs/perf/*.md
          retention-days: 30
```

Depois de colar e com o commit em `main`, o run é o da seção "Portão de implantação". O run dura de 100 a 140 minutos, com limite de 150, e os minutos do Actions ficam por conta do responsável (D-20).

## `deploy.yml`: texto completo para colar

### Mudanças em relação ao texto do `261113-trading-real-bot` (seção 4.4)

| Parte | Texto antigo | Texto deste intent | Origem |
|---|---|---|---|
| Input `environment` | `options: [devnet, mainnet]` | sai; o alvo é sempre `mainnet` | `261201-mainnet-beta-launch`, `cicd-pipeline.md` seção 3 |
| `run-name` e `concurrency` | `deploy <env> <sha> (<mode>)`, grupo por ambiente | `deploy mainnet <sha> (<mode>)`, grupo `deploy-mainnet` | idem |
| Conferência `deploy devnet <sha>` | exigida antes da mainnet | sai; não existe devnet | idem; project.md, Mandated |
| Input `load_scenarios` | — | lista de cenários separados por espaço ou vírgula; cada nome é validado (`^[a-z0-9-]{1,32}$`) e lido só por variável de ambiente, nunca por expressão dentro do `run` | Q2 A |
| Conferência do `load-test` | — | só em `mode=deploy`: para cada cenário, um run verde com título `load-test <cenário> <SHA>` e `head_sha` igual ao SHA. Com a lista vazia, o job só avisa (`::warning::`), e o resumo pede ao aprovador a confirmação de que o SHA não toca o REAL, o TxSigner nem uma leitura pesada | Q2 A; team.md, Deployment |
| Lista de conferência do aprovador | itens do piloto REAL do `261113` e "rollback ensaiado na devnet" | itens gerais: cenários de carga do SHA (neste intent, `charts`), passo do fundador, runbook do intent e rollback ensaiado na janela da mainnet, saídas do REAL desligadas, disponibilidade do fundador para a janela e os 30 minutos seguintes | team.md, Deployment e "Quando implantar" |
| Environment do job `deploy` | `${{ inputs.environment }}` | `mainnet` fixo; `NETWORK=MAINNET` fixo na guarda; `MEMETRADE_REAL_FOUNDER_USER_ID` sempre exigido | `261201`, `cicd-pipeline.md` seção 3 |
| Guarda de perfis | recusa `test`, `local`, `kms-sim` | recusa também `loadtest`, o perfil que só o `load-test` usa para afrouxar limites | endurecimento deste estágio |
| Demais passos | — | iguais: imagens pelo digest, revisões anteriores no resumo, TxSigner só conferido, `db-migrate`, rolling com circuit breaker, rollback sem migração, smoke, janela de 10 minutos e resumo | `261113`, seções 4.4 e 4.5 |

### Permissões e o `WorkflowsTest`

- Topo: exatamente `contents: read`. Job `verify`: `contents: read` e `actions: read`, só de leitura, para ler os runs do `ci`, do `security` e do `load-test`. Job `deploy`: `contents: read` e `id-token: write`, que é a única escrita do arquivo e roda no Environment `mainnet`.
- O `WorkflowsTest` **já aceita** `id-token: write` só no job `deploy` do `deploy.yml`. A mudança entrou no `261201-mainnet-beta-launch`, U1 (FR4.1): `idTokenWriteIsAcceptedOnlyInTheDeployJobOfDeployYml` e `permissionViolations(arquivo, texto)`. Portanto a condição do team.md ("antes que esse workflow entre") já está cumprida em `main`.
- O teste também conta toda ocorrência textual de `: write` no arquivo, inclusive em comentários. O texto abaixo tem uma só, a do job `deploy`, e não pode ganhar outra num comentário.
- As três ações são as do `261113` e foram conferidas de novo nesta execução com `gh api repos/<dono>/<ação>/commits/<tag>`: `actions/checkout` v7.0.1 → `3d3c42e5aac5ba805825da76410c181273ba90b1`; `aws-actions/configure-aws-credentials` v6.3.0 → `e1253824e5c10ff9df46874f81ed3ec929e19cfd`; `aws-actions/amazon-ecr-login` v2.1.7 → `03f1aad4c6c7ffd436567f42f9384779290529bd`. Os três SHAs batem com o texto antigo.
- O texto passou no `rhysd/actionlint:1.7.7` (com `shellcheck`) sem aviso.

### Como aplicar

1. Criar `.github/workflows/deploy.yml` com o conteúdo abaixo, num commit em `main` (`ci: add the mainnet deploy workflow`). O `WorkflowsTest` roda no `ci` desse commit.
2. Em **Settings → Environments**, criar só o `mainnet` (hoje o repositório não tem nenhum Environment). Marcar "Required reviewers" com `rafaelcruz-net` e **desmarcar "Prevent self-review"**, porque o fundador dispara e aprova. Restringir "Deployment branches and tags" a `main`.
3. Cadastrar as variáveis do Environment com a saída `github_environment_variables` do Terraform: `AWS_REGION`, `AWS_ACCOUNT_ID`, `AWS_DEPLOY_ROLE_ARN`, `NAME_PREFIX`, `API_BASE_URL`, `API_TARGET_GROUP_ARN`, `SUBNET_PRIVATE_B`, `APP_SECURITY_GROUP`, `WEB_ADMIN_ON_ECS`, `WEB_BASE_URL` e `ADMIN_BASE_URL`. Nenhuma delas é segredo.
4. Colar o `load-test.yml` acima e rodar o cenário `charts` no SHA.
5. Disparar:

```bash
gh workflow run deploy.yml --ref main -f sha=<SHA> -f mode=deploy -f load_scenarios=charts
```

### Conteúdo do arquivo

```yaml
# Deploy of ONE commit of main to the mainnet (operation/deployment-pipeline of 261113-trading-real-bot, adjusted by
# 261201-mainnet-beta-launch and 261211-canvas-charts: cd-config.md, deployment-strategy.md, rollback-runbook.md).
# Manual only. There is no devnet: the only target is the GitHub Environment mainnet, which requires the founder's
# approval. The AWS credential is a short-lived OIDC session of a role that trusts only that Environment.
# Third-party actions are pinned by commit SHA; no repository secret is used. The workflow never applies Terraform,
# never touches the KMS and never turns the REAL on: flags live in the task definitions (Terraform) and the kill switch
# lives in the database (administration).
# Gate of a deploy (team.md, Deployment): ci and security green for the SHA on main, the founder's approval and, when the
# change touches the REAL, the TxSigner or a heavy read, one green run "load-test <scenario> <SHA>" of each scenario
# listed in load_scenarios (load-test.yml sets that run-name).
# The TxSigner is NOT deployed here (security review SP-01): the founder pushes its image, runs txsigner-migrate, rolls
# the txsigner service and checks its readiness with MFA BEFORE this run (cd-config.md 4.6 of 261113-trading-real-bot).
# This role cannot pass the TxSigner roles, run its families nor update its service; it only checks that the TxSigner
# in service runs the image of this SHA and is healthy.
name: deploy
run-name: deploy mainnet ${{ inputs.sha }} (${{ inputs.mode }})

on:
  workflow_dispatch:
    inputs:
      sha:
        description: Commit of main to deploy (40 lowercase hex characters), green in ci and security
        required: true
        type: string
      mode:
        description: deploy (migrations, api-worker, web/admin; the TxSigner is the founder's) or rollback (images of an earlier SHA, reverse order, no migration)
        required: true
        type: choice
        default: deploy
        options: [deploy, rollback]
      load_scenarios:
        description: Deploy only - load-test scenarios that must have a green run for this SHA, separated by spaces or commas (for example charts); empty only when the change touches no REAL, TxSigner nor heavy read
        required: false
        type: string
        default: ''
      real_off_confirmed:
        description: Rollback only - the REAL kill switch is ON (or the REAL flags are off) and the sent orders were awaited (rollback-runbook.md)
        required: false
        type: boolean
        default: false

permissions:
  contents: read

concurrency:
  group: deploy-mainnet
  cancel-in-progress: false

jobs:
  # No AWS credential here: everything the approver must see before approving the Environment.
  verify:
    runs-on: ubuntu-24.04
    timeout-minutes: 10
    permissions:
      contents: read
      actions: read
    env:
      GH_TOKEN: ${{ github.token }}
      REPO: ${{ github.repository }}
      SHA: ${{ inputs.sha }}
      MODE: ${{ inputs.mode }}
      LOAD_SCENARIOS: ${{ inputs.load_scenarios }}
      REAL_OFF: ${{ inputs.real_off_confirmed }}
    steps:
      - name: Inputs
        run: |
          if ! [[ "${SHA}" =~ ^[0-9a-f]{40}$ ]]; then
            echo "::error::sha must be the full 40-character lowercase commit SHA"
            exit 1
          fi
          if [ "${GITHUB_REF}" != "refs/heads/main" ]; then
            echo "::error::start the deploy from main (got ${GITHUB_REF})"
            exit 1
          fi
          if [ "${MODE}" = rollback ] && [ "${REAL_OFF}" != true ]; then
            echo "::error::a rollback needs real_off_confirmed: kill switch ON or REAL flags off first (rollback-runbook.md, step 1)"
            exit 1
          fi
          scenarios=$(echo "${LOAD_SCENARIOS}" | tr ',' ' ' | xargs)
          for s in ${scenarios}; do
            if ! [[ "${s}" =~ ^[a-z0-9-]{1,32}$ ]]; then
              echo "::error::load_scenarios: '${s}' is not a scenario name of load-test.yml"
              exit 1
            fi
          done
          echo "SCENARIOS=${scenarios}" >> "${GITHUB_ENV}"

      - name: The commit is on main
        run: |
          status=$(gh api "repos/${REPO}/compare/${SHA}...main" --jq .status)
          case "${status}" in
            identical | ahead) echo "${SHA} is on main (${status})" ;;
            *)
              echo "::error::${SHA} is not an ancestor of main (compare: ${status})"
              exit 1
              ;;
          esac

      - name: ci and security are green for this commit on main
        run: |
          for wf in ci.yml security.yml; do
            green=$(gh api "repos/${REPO}/actions/workflows/${wf}/runs?head_sha=${SHA}&branch=main&status=completed&per_page=100" \
              | jq '[.workflow_runs[] | select(.conclusion == "success")] | length')
            if [ "${green}" -lt 1 ]; then
              echo "::error::no green run of ${wf} for ${SHA} on main (quality-gates.md)"
              exit 1
            fi
            echo "${wf}: ${green} green run(s) for ${SHA}"
          done

      - name: load-test is green for this commit in every requested scenario
        if: inputs.mode == 'deploy'
        run: |
          if [ -z "${SCENARIOS}" ]; then
            echo "::warning::no load-test scenario requested; the approver confirms that this SHA touches no REAL, TxSigner nor heavy read (team.md, Deployment)"
            exit 0
          fi
          runs=$(gh api "repos/${REPO}/actions/workflows/load-test.yml/runs?head_sha=${SHA}&status=success&per_page=100")
          for s in ${SCENARIOS}; do
            title="load-test ${s} ${SHA}"
            found=$(echo "${runs}" | jq --arg t "${title}" --arg sha "${SHA}" \
              '[.workflow_runs[] | select(.display_title == $t and .head_sha == $sha and .conclusion == "success")] | length')
            if [ "${found}" -lt 1 ]; then
              echo "::error::no green run \"${title}\"; run gh workflow run load-test.yml -f scenario=${s} on a ref whose head is ${SHA} (cd-config.md)"
              exit 1
            fi
            echo "load-test ${s}: ${found} green run(s) for ${SHA}"
          done

      - name: Summary for the approver
        run: |
          {
            echo "## deploy mainnet (${MODE})"
            echo
            echo "- Commit: \`${SHA}\` (on main; \`ci\` and \`security\` green)"
            echo "- Started by: ${GITHUB_ACTOR}"
            if [ "${MODE}" = deploy ]; then
              echo "- load-test: ${SCENARIOS:-none requested} (green for this SHA)"
              echo
              echo "### Before approving the mainnet Environment, confirm (deployment-strategy.md of each intent in this SHA)"
              echo "- [ ] load_scenarios lists every scenario this SHA needs (REAL, TxSigner or a heavy read; 261211-canvas-charts: charts)"
              echo "- [ ] the founder step with MFA is done for this SHA (the job checks the TxSigner in service)"
              echo "- [ ] the rollback runbook of each intent in this SHA is at hand; the rollback was rehearsed in the mainnet window before the invitations"
              echo "- [ ] memetrade.real.exits.enabled stays false; the job checks it too"
              echo "- [ ] you can follow the 10-minute observation window and the 30 minutes after it"
            fi
            if [ "${MODE}" = rollback ]; then
              echo "- Rollback: kill switch ON or REAL flags off confirmed by the person who started the run"
            fi
          } >> "${GITHUB_STEP_SUMMARY}"

  deploy:
    needs: verify
    runs-on: ubuntu-24.04
    timeout-minutes: 90
    environment:
      name: mainnet
      url: ${{ vars.API_BASE_URL }}
    permissions:
      contents: read
      id-token: write
    env:
      SHA: ${{ inputs.sha }}
      MODE: ${{ inputs.mode }}
      NAME: ${{ vars.NAME_PREFIX }}
      CLUSTER: ${{ vars.NAME_PREFIX }}
      API_BASE_URL: ${{ vars.API_BASE_URL }}
      WEB_BASE_URL: ${{ vars.WEB_BASE_URL }}
      ADMIN_BASE_URL: ${{ vars.ADMIN_BASE_URL }}
      WEB_ADMIN_ON_ECS: ${{ vars.WEB_ADMIN_ON_ECS }}
      TARGET_GROUP_ARN: ${{ vars.API_TARGET_GROUP_ARN }}
      SUBNET_B: ${{ vars.SUBNET_PRIVATE_B }}
      APP_SG: ${{ vars.APP_SECURITY_GROUP }}
    steps:
      - uses: actions/checkout@3d3c42e5aac5ba805825da76410c181273ba90b1 # v7.0.1
        with:
          ref: ${{ inputs.sha }}
          persist-credentials: false

      - uses: aws-actions/configure-aws-credentials@e1253824e5c10ff9df46874f81ed3ec929e19cfd # v6.3.0
        with:
          role-to-assume: ${{ vars.AWS_DEPLOY_ROLE_ARN }}
          aws-region: ${{ vars.AWS_REGION }}
          allowed-account-ids: ${{ vars.AWS_ACCOUNT_ID }}
          role-session-name: deploy-mainnet-${{ github.run_id }}
          role-duration-seconds: 3600
          mask-aws-account-id: true

      - id: ecr
        uses: aws-actions/amazon-ecr-login@03f1aad4c6c7ffd436567f42f9384779290529bd # v2.1.7

      - name: Deploy helpers
        env:
          REGISTRY: ${{ steps.ecr.outputs.registry }}
        run: |
          echo "REGISTRY=${REGISTRY}" >> "${GITHUB_ENV}"
          cat > "${RUNNER_TEMP}/deploy-lib.sh" <<'LIB'
          set -euo pipefail

          # Latest ACTIVE revision of a family (Terraform registers flag changes there).
          td_latest() { aws ecs describe-task-definition --task-definition "$1" --query taskDefinition --output json; }

          # New revision of FAMILY: the latest one with every container of REPO switched to IMAGE (repo@digest).
          register_with_image() {
            local family="$1" repo="$2" image="$3" out="${RUNNER_TEMP}/td-$1.json"
            td_latest "${family}" | jq --arg repo "${repo}" --arg img "${image}" '
              (.containerDefinitions | map(select(.image | startswith($repo))) | length) as $n
              | if $n == 0 then error("no container of " + $repo + " in this family") else . end
              | .containerDefinitions |= map(if (.image | startswith($repo)) then .image = $img else . end)
              | {family, taskRoleArn, executionRoleArn, networkMode, containerDefinitions, volumes, placementConstraints,
                 requiresCompatibilities, cpu, memory, runtimePlatform, ephemeralStorage, proxyConfiguration}
              | with_entries(select(.value != null))' > "${out}"
            aws ecs register-task-definition --cli-input-json "file://${out}" \
              --query taskDefinition.taskDefinitionArn --output text
          }

          service_td() {
            aws ecs describe-services --cluster "${CLUSTER}" --services "$1" --query 'services[0].taskDefinition' --output text
          }

          # minimumHealthyPercent 100, maximumPercent 200 and the circuit breaker with rollback, set by Terraform.
          assert_rolling_config() {
            aws ecs describe-services --cluster "${CLUSTER}" --services "$1" --query 'services[0].deploymentConfiguration' \
              | jq -e '.minimumHealthyPercent == 100 and .maximumPercent == 200
                       and .deploymentCircuitBreaker.enable == true and .deploymentCircuitBreaker.rollback == true' > /dev/null \
              || { echo "::error::$1 is not rolling 100/200 with the circuit breaker (cd-config.md, ECS settings)"; return 1; }
          }

          # Update SERVICE to TD and wait (at most 20 min) for that revision to be COMPLETED. A circuit-breaker rollback
          # also ends "stable", but on the old revision: that is a failure here.
          roll() {
            local service="$1" td="$2" primary state running desired
            assert_rolling_config "${service}"
            aws ecs update-service --cluster "${CLUSTER}" --service "${service}" --task-definition "${td}" > /dev/null
            for _ in $(seq 1 80); do
              read -r primary state running desired <<< "$(aws ecs describe-services --cluster "${CLUSTER}" --services "${service}" \
                --query 'services[0].deployments[?status==`PRIMARY`] | [0].[taskDefinition,rolloutState,runningCount,desiredCount]' \
                --output text)"
              if [ "${primary}" != "${td}" ]; then
                echo "::error::${service}: the circuit breaker rolled back to ${primary}"
                return 1
              fi
              case "${state}" in
                COMPLETED)
                  if [ "${running}" = "${desired}" ]; then echo "${service}: ${td} COMPLETED (${running}/${desired})"; return 0; fi ;;
                FAILED) echo "::error::${service}: rollout FAILED"; return 1 ;;
              esac
              sleep 15
            done
            echo "::error::${service}: ${td} not COMPLETED after 20 min"
            return 1
          }

          # Run a one-off task (db-migrate only; no container override) and require exit code 0 of its essential
          # container (at most 15 min).
          run_one_off() {
            local td="$1" subnet="$2" sg="$3" task code reason
            task=$(aws ecs run-task --cluster "${CLUSTER}" --task-definition "${td}" --launch-type FARGATE --count 1 \
              --network-configuration "awsvpcConfiguration={subnets=[${subnet}],securityGroups=[${sg}],assignPublicIp=DISABLED}" \
              --started-by "deploy-${GITHUB_RUN_ID}" --query 'tasks[0].taskArn' --output text)
            if [ -z "${task}" ] || [ "${task}" = None ]; then echo "::error::run-task of ${td} returned no task"; return 1; fi
            for _ in $(seq 1 90); do
              [ "$(aws ecs describe-tasks --cluster "${CLUSTER}" --tasks "${task}" --query 'tasks[0].lastStatus' --output text)" = STOPPED ] && break
              sleep 10
            done
            read -r code reason <<< "$(aws ecs describe-tasks --cluster "${CLUSTER}" --tasks "${task}" \
              --query 'tasks[0].[containers[?essential!=`false`] | [0].exitCode, stoppedReason]' --output text)"
            if [ "${code}" != 0 ]; then
              aws ecs stop-task --cluster "${CLUSTER}" --task "${task}" --reason "deploy timeout" > /dev/null 2>&1 || true
              echo "::error::${td} ended with exit code ${code} (${reason})"
              return 1
            fi
            echo "${td}: exit 0"
          }

          # The TxSigner is deployed by the founder with MFA (cd-config.md 4.6); this role can neither update its
          # service nor run its families. Read-only check: the PRIMARY deployment of txsigner is COMPLETED with every
          # desired task running, every task is HEALTHY (container liveness) and, when IMAGE (repo@digest) is given,
          # runs only that image. The readiness (database and ListKeys) was checked by the founder's probe.
          txsigner_in_service() {
            local image="${1:-}" state running desired tasks
            read -r state running desired <<< "$(aws ecs describe-services --cluster "${CLUSTER}" --services txsigner \
              --query 'services[0].deployments[?status==`PRIMARY`] | [0].[rolloutState,runningCount,desiredCount]' --output text)"
            if [ "${state}" != COMPLETED ] || [ "${running}" != "${desired}" ] || [ "${running}" = 0 ]; then
              echo "::error::txsigner is ${state} ${running}/${desired}; the founder step comes first (cd-config.md 4.6)"
              return 1
            fi
            mapfile -t tasks < <(aws ecs list-tasks --cluster "${CLUSTER}" --service-name txsigner --desired-status RUNNING \
              --query 'taskArns[]' --output json | jq -r '.[]')
            [ "${#tasks[@]}" -gt 0 ] || { echo "::error::no RUNNING TxSigner task"; return 1; }
            aws ecs describe-tasks --cluster "${CLUSTER}" --tasks "${tasks[@]}" --output json \
              | jq -e --arg repo "${image%%@*}" --arg want "${image##*@}" --arg img "${image}" '
                  (.tasks | length > 0) and all(.tasks[]; .healthStatus == "HEALTHY")
                  and ($img == "" or ([.tasks[].containers[] | select(.image | startswith($repo)) | .imageDigest]
                                      | length > 0 and all(. == $want)))' > /dev/null \
              || { echo "::error::the TxSigner in service is not HEALTHY on ${image:-its current image}; run the founder step (cd-config.md 4.6) for this SHA"; return 1; }
            echo "TxSigner in service and HEALTHY${image:+ on ${image}}"
          }
          LIB

      - name: Configuration guard (flags and network of the mainnet)
        run: |
          source "${RUNNER_TEMP}/deploy-lib.sh"
          NETWORK=MAINNET
          td_latest "${NAME}-txsigner" | jq -e --arg net "${NETWORK}" '
            [.containerDefinitions[].environment[]? | select(.name == "TXSIGNER_NETWORK") | .value] == [$net]' > /dev/null \
            || { echo "::error::TXSIGNER_NETWORK of ${NAME}-txsigner is not ${NETWORK}"; exit 1; }
          td_latest "${NAME}-api-worker" > "${RUNNER_TEMP}/api-worker.json"
          jq -e --arg net "${NETWORK}" '
            def envmap(c): [c.environment[]? | {(.name): .value}] | add // {};
            def names(c): [c.environment[]?.name] + [c.secrets[]?.name];
            [.containerDefinitions[] | envmap(.)] as $envs
            | [.containerDefinitions[] | names(.)] | add as $all
            | (all($envs[]; (.MEMETRADE_REAL_NETWORK // "") == $net))
              and (all($envs[]; (.MEMETRADE_REAL_EXITS_ENABLED // "false") != "true"))
              and (all($envs[]; (.MEMETRADE_REAL_SEED_TEST_RELEASE // "false") != "true"))
              and (all($envs[]; (.SPRING_PROFILES_ACTIVE // "") | split(",") | map(ltrimstr(" ") | rtrimstr(" "))
                                | any(. == "test" or . == "local" or . == "kms-sim" or . == "loadtest") | not))
              and (all($envs[]; has("MEMETRADE_REAL_OPS_CI") | not))
              and (($all | index("MEMETRADE_RPC_PRIMARY_URL")) != null)
              and (($all | index("MEMETRADE_RPC_SECONDARY_URL")) != null)
              and (($all | index("MEMETRADE_REAL_FOUNDER_USER_ID")) != null)' \
            "${RUNNER_TEMP}/api-worker.json" > /dev/null \
            || { echo "::error::${NAME}-api-worker breaks a deploy rule: network ${NETWORK}, exits off, no test seed/profile, no fixed CI, two RPC providers, founder id (cd-config.md, Flags)"; exit 1; }
          echo "Configuration of the mainnet accepted"

      - name: Images tagged with the commit SHA (build only when missing; txsigner is read only)
        run: |
          source "${RUNNER_TEMP}/deploy-lib.sh"
          apps="api"
          if [ "${WEB_ADMIN_ON_ECS}" = true ]; then apps="${apps} web admin"; fi
          for app in ${apps}; do
            repo="${REGISTRY}/${NAME}/${app}"
            if ! aws ecr describe-images --repository-name "${NAME}/${app}" --image-ids "imageTag=${SHA}" > /dev/null 2>&1; then
              if [ "${MODE}" = rollback ]; then
                echo "::error::${repo}:${SHA} does not exist; a rollback only uses images already in ECR"
                exit 1
              fi
              docker build --build-arg BUILD_SHA="${SHA}" -t "${repo}:${SHA}" "apps/${app}"
              docker push "${repo}:${SHA}"
            fi
            digest=$(aws ecr describe-images --repository-name "${NAME}/${app}" --image-ids "imageTag=${SHA}" \
              --query 'imageDetails[0].imageDigest' --output text)
            upper=$(echo "${app}" | tr '[:lower:]' '[:upper:]')
            echo "REPO_${upper}=${repo}" >> "${GITHUB_ENV}"
            echo "IMG_${upper}=${repo}@${digest}" >> "${GITHUB_ENV}"
            echo "${app}: ${repo}@${digest}"
          done
          # txsigner: built and pushed by the founder with MFA (cd-config.md 4.6); this role only reads the digest.
          if ! digest=$(aws ecr describe-images --repository-name "${NAME}/txsigner" --image-ids "imageTag=${SHA}" \
              --query 'imageDetails[0].imageDigest' --output text 2> /dev/null); then
            echo "::error::${REGISTRY}/${NAME}/txsigner:${SHA} does not exist; the founder step (cd-config.md 4.6) pushes it first"
            exit 1
          fi
          echo "REPO_TXSIGNER=${REGISTRY}/${NAME}/txsigner" >> "${GITHUB_ENV}"
          echo "IMG_TXSIGNER=${REGISTRY}/${NAME}/txsigner@${digest}" >> "${GITHUB_ENV}"
          echo "txsigner: ${REGISTRY}/${NAME}/txsigner@${digest} (pushed by the founder)"

      - name: Revisions in service before this run (rollback targets)
        run: |
          source "${RUNNER_TEMP}/deploy-lib.sh"
          services="txsigner api-worker"
          if [ "${WEB_ADMIN_ON_ECS}" = true ]; then services="${services} web admin"; fi
          {
            echo "## Revisions before this run"
            for s in ${services}; do echo "- ${s}: \`$(service_td "${s}")\`"; done
          } | tee -a "${GITHUB_STEP_SUMMARY}"

      - name: Founder step done - the TxSigner of this SHA is in service (txsigner-migrate ran with it)
        if: inputs.mode == 'deploy'
        run: |
          source "${RUNNER_TEMP}/deploy-lib.sh"
          txsigner_in_service "${IMG_TXSIGNER}"

      - name: Migration of the application (db-migrate; expand-contract only)
        if: inputs.mode == 'deploy'
        run: |
          source "${RUNNER_TEMP}/deploy-lib.sh"
          td=$(register_with_image "${NAME}-db-migrate" "${REPO_API}" "${IMG_API}")
          run_one_off "${td}" "${SUBNET_B}" "${APP_SG}"

      - name: Deploy - api-worker, then web and admin (the TxSigner is already in service)
        if: inputs.mode == 'deploy'
        run: |
          source "${RUNNER_TEMP}/deploy-lib.sh"
          txsigner_in_service "${IMG_TXSIGNER}"
          roll api-worker "$(register_with_image "${NAME}-api-worker" "${REPO_API}" "${IMG_API}")"
          if [ "${WEB_ADMIN_ON_ECS}" = true ]; then
            roll web "$(register_with_image "${NAME}-web" "${REPO_WEB}" "${IMG_WEB}")"
            roll admin "$(register_with_image "${NAME}-admin" "${REPO_ADMIN}" "${IMG_ADMIN}")"
          fi

      - name: Rollback - web and admin, then api-worker (current flags, earlier images); the TxSigner is the founder's
        if: inputs.mode == 'rollback'
        run: |
          source "${RUNNER_TEMP}/deploy-lib.sh"
          if [ "${WEB_ADMIN_ON_ECS}" = true ]; then
            roll admin "$(register_with_image "${NAME}-admin" "${REPO_ADMIN}" "${IMG_ADMIN}")"
            roll web "$(register_with_image "${NAME}-web" "${REPO_WEB}" "${IMG_WEB}")"
          fi
          roll api-worker "$(register_with_image "${NAME}-api-worker" "${REPO_API}" "${IMG_API}")"
          {
            echo "## TxSigner"
            echo "- Not rolled back by this run: the deploy role cannot (security review SP-01)."
            echo "- If the TxSigner in service is not \`${IMG_TXSIGNER}\`, the founder rolls it back now with MFA (rollback-runbook.md of 261113-trading-real-bot, step 4, A2)."
          } >> "${GITHUB_STEP_SUMMARY}"

      - name: Smoke (the deploy is only done when this is green)
        run: |
          source "${RUNNER_TEMP}/deploy-lib.sh"
          # 1. Every task of every service runs the image of this SHA.
          check_digest() {
            local service="$1" image="$2" want tasks
            want="${image##*@}"
            mapfile -t tasks < <(aws ecs list-tasks --cluster "${CLUSTER}" --service-name "${service}" --desired-status RUNNING \
              --query 'taskArns[]' --output json | jq -r '.[]')
            [ "${#tasks[@]}" -gt 0 ] || { echo "::error::${service} has no RUNNING task"; return 1; }
            # Service Connect adds its own proxy container: only the containers of this image's repository count.
            aws ecs describe-tasks --cluster "${CLUSTER}" --tasks "${tasks[@]}" --output json \
              | jq -e --arg repo "${image%%@*}" --arg want "${want}" \
                '[.tasks[].containers[] | select(.image | startswith($repo)) | .imageDigest] | length > 0 and all(. == $want)' > /dev/null \
              || { echo "::error::${service} does not run only ${want}"; return 1; }
          }
          # The TxSigner: the image of this SHA after a deploy; after a rollback, healthy on whatever image the
          # founder keeps in service until step 4 A2 of the rollback runbook.
          if [ "${MODE}" = deploy ]; then txsigner_in_service "${IMG_TXSIGNER}"; else txsigner_in_service; fi
          check_digest api-worker "${IMG_API}"
          # 2. The load balancer sees every API target healthy.
          aws elbv2 describe-target-health --target-group-arn "${TARGET_GROUP_ARN}" \
            --query 'TargetHealthDescriptions[].TargetHealth.State' --output json \
            | jq -e 'length > 0 and all(. == "healthy")' > /dev/null \
            || { echo "::error::API targets not all healthy"; exit 1; }
          # 3. Public read through load balancer, api and database: the legal catalog in force.
          curl -fsS --max-time 10 --retry 5 --retry-all-errors --retry-delay 5 "${API_BASE_URL}/api/v1/legal/current" \
            | jq -e '(.version | length) > 0 and .publishable == true' > /dev/null \
            || { echo "::error::GET /api/v1/legal/current failed or the version in force is not publishable"; exit 1; }
          # 4. web and admin, when they run on ECS.
          if [ "${WEB_ADMIN_ON_ECS}" = true ]; then
            check_digest web "${IMG_WEB}"
            check_digest admin "${IMG_ADMIN}"
            for url in "${WEB_BASE_URL}/api/health" "${ADMIN_BASE_URL}/api/health" "${WEB_BASE_URL}/privacidade"; do
              curl -fsS --max-time 10 --retry 5 --retry-all-errors --retry-delay 5 -o /dev/null "${url}" \
                || { echo "::error::${url} failed"; exit 1; }
            done
          fi
          # 5. The TxSigner in service is still healthy after the API swap (its readiness was checked by the founder).
          txsigner_in_service
          echo "SMOKE=green" >> "${GITHUB_ENV}"

      - name: Observation window (10 min) - 5xx rate and alarms
        run: |
          sleep 600
          end=$(date -u +%Y-%m-%dT%H:%M:%SZ)
          start=$(date -u -d '-10 min' +%Y-%m-%dT%H:%M:%SZ)
          tg=$(aws elbv2 describe-target-groups --target-group-arns "${TARGET_GROUP_ARN}" --query 'TargetGroups[0]' --output json)
          tg_dim=$(echo "${tg}" | jq -r '.TargetGroupArn | sub("^.*:"; "")')
          lb_dim=$(echo "${tg}" | jq -r '.LoadBalancerArns[0] | sub("^.*:loadbalancer/"; "")')
          queries=$(jq -nc --arg tg "${tg_dim}" --arg lb "${lb_dim}" '[
            {Id: "req", MetricStat: {Metric: {Namespace: "AWS/ApplicationELB", MetricName: "RequestCount",
              Dimensions: [{Name: "TargetGroup", Value: $tg}, {Name: "LoadBalancer", Value: $lb}]}, Period: 600, Stat: "Sum"}},
            {Id: "err", MetricStat: {Metric: {Namespace: "AWS/ApplicationELB", MetricName: "HTTPCode_Target_5XX_Count",
              Dimensions: [{Name: "TargetGroup", Value: $tg}, {Name: "LoadBalancer", Value: $lb}]}, Period: 600, Stat: "Sum"}}]')
          read -r req err <<< "$(aws cloudwatch get-metric-data --start-time "${start}" --end-time "${end}" \
            --metric-data-queries "${queries}" --output json \
            | jq -r '[(.MetricDataResults[] | select(.Id == "req") | .Values | add // 0),
                      (.MetricDataResults[] | select(.Id == "err") | .Values | add // 0)] | @tsv')"
          echo "requests=${req} target_5xx=${err}"
          alarms=$(aws cloudwatch describe-alarms --alarm-name-prefix "${NAME}-" --state-value ALARM \
            --query 'MetricAlarms[].AlarmName' --output text)
          {
            echo "## Observation window (10 min after the last swap)"
            echo "- Requests: ${req}; target 5xx: ${err}"
            echo "- Alarms in ALARM: ${alarms:-none}"
          } >> "${GITHUB_STEP_SUMMARY}"
          if [ -n "${alarms}" ]; then
            echo "::error::alarms in ALARM after the deploy: ${alarms} (deployment-strategy.md, abort conditions)"
            exit 1
          fi
          if jq -en --argjson r "${req}" --argjson e "${err}" '$e >= 5 and ($e / ([$r, 1] | max)) > 0.01' > /dev/null; then
            echo "::error::target 5xx above 1% of the requests (${err}/${req}) (deployment-strategy.md, abort conditions)"
            exit 1
          fi

      - name: Job summary
        if: always()
        run: |
          {
            echo "## Result"
            echo "- Environment: mainnet; mode: ${MODE}; commit: \`${SHA}\`"
            echo "- Images: \`${IMG_API:-?}\` (api, worker), \`${IMG_TXSIGNER:-?}\` (txsigner)"
            if [ "${WEB_ADMIN_ON_ECS}" = true ]; then echo "- Images: \`${IMG_WEB:-?}\` (web), \`${IMG_ADMIN:-?}\` (admin)"; fi
            echo "- Smoke: ${SMOKE:-not green}"
            echo "- Job status: ${{ job.status }}"
            echo
            echo "If this run failed after a swap, follow the rollback runbook of the intent: kill switch first when the REAL is involved, then deploy.yml mode=rollback with the SHA of the revisions listed above, then the founder's TxSigner step (A2) when the TxSigner changed."
          } >> "${GITHUB_STEP_SUMMARY}"
```

## Itens para o responsável

1. Colar o `load-test.yml` desta página (substitui a ação 1 do `ci-config.md`).
2. Criar o `deploy.yml` e o Environment `mainnet` (seção "Como aplicar").
3. Antes da publicação: um run verde de `load-test charts <SHA>` e o passo do fundador com MFA para o SHA.
4. Subir o `timeout-minutes` do `captures.yml` de 90 para 180 e rodar o `captures` antes da publicação (ação 2 do `ci-config.md`). Não é portão do `deploy.yml`.

## Assumptions & Open Questions

- [assumption] O team.md (Way of Working, "Pendências da CI") ainda diz que o `WorkflowsTest` "precisa aceitar `id-token: write` só no `deploy.yml`". O teste em `main` já faz isso desde o `261201-mainnet-beta-launch` U1. A frase pode ser corrigida no ritual de aprendizados; este estágio não edita a memória.
- [assumption] A guarda de configuração passou a recusar também o perfil `loadtest`. A API em produção usa só o perfil `production` (`infra/terraform/main.tf`), então a mudança não recusa nenhuma configuração válida. Se o fundador preferir o texto antigo, basta tirar `or . == "loadtest"` da guarda.
- [assumption] Acrescentar a etiqueta do SHA novo ao digest do TxSigner em serviço vale como "passo do fundador" quando `apps/txsigner/` não muda. O job confere o digest, então nada fica sem conferência. A troca da revisão e a prontidão foram conferidas na implantação que pôs esse digest em serviço.
- O `infra/terraform/` de `main` ainda aceita `environment = "devnet"` na validação da variável e ainda não põe `DB_URL_PARAMS` nem `MEMETRADE_DB_TLS_REQUIRED` nas tarefas, que o `261201-mainnet-beta-launch` previa. Isso é do Environment Provisioning e do primeiro `apply`, e o `deploy.yml` não depende disso. Fica registrado para a etapa dona.
