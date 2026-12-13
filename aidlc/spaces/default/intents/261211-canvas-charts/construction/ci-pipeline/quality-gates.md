# Portões de qualidade — intent `261211-canvas-charts`

Base: `construction/build-and-test/build-and-test-summary.md` (Target Verification Matrix), `test-results.md` e `build-instructions.md`, os `code-summary.md` das três Units, `team.md` (Way of Working, Testing Posture, Deployment), `project.md` (Walking Skeleton, Mandated), `ci-pipeline-questions.md` (Q1 A, Q2 A) e os workflows de `.github/workflows/`.

## Portões antes de o commit valer (merge, ponto de controle ou implantação)

Os commits entram direto em `main`, então o `ci` roda depois do push. Um vermelho é corrigido no commit seguinte, antes de qualquer outra mudança, e só um commit com o `ci` verde vale para ponto de controle ou implantação (`project.md`, Mandated).

| Portão | O que reprova | Workflow / job | Situação no `b08d6de` |
|---|---|---|---|
| Composições | `docker compose config` inválido na base ou na base com a sobreposição de teste | `ci` / `backend` | verde |
| Formatação e lint | Spotless (palantir-java-format) no backend e no TxSigner; ESLint e Prettier (`lint`, `format:check`) nos dois apps | `ci` / `backend`, `txsigner`, `frontend`, `admin` | verde |
| Tipos | `typecheck` (`tsc`, modo `strict`) nos dois apps | `ci` / `frontend`, `admin` | verde |
| Unitários e integração | qualquer falha, erro ou teste instável | `ci` / `backend`, `frontend`, `admin`, `txsigner` | backend 2 976 + 2 068; web 1 665; admin 609; TxSigner 261; 0 falhas |
| Cobertura | menos de 80% de linhas em qualquer parte; o piso nunca é reduzido e não há exclusão nova | JaCoCo (`check-line-coverage`) e Jest (`coverageThreshold.global.lines = 80`) | backend 92,70%; web 94,92%; admin 91,28%; TxSigner "All coverage checks have been met." |
| Arquitetura e listas fechadas | regra ArchUnit violada (fronteiras, pureza do domínio, nunca somar modos, fronteira PAPER/REAL); enforcer (SDK Solana fora do escopo de teste); listas fechadas de rotas, retenções, changesets e métricas | `ci` / `backend` | verde |
| Regras de alerta | `promtool check rules` reprova qualquer um dos 7 arquivos de `infra/observability/` | `ci` / `backend` | 7 de 7 `SUCCESS` |
| Contrato | OpenAPI gerado diferente de `openapi-guest.yaml` ou `openapi-admin.yaml`; `schema.d.ts` gerado diferente (`check:api`) | `ci` / `contract`, `admin` | verde (33 testes) |
| Ponta a ponta | qualquer falha no `bash scripts/verify.sh`: serviço que não fica saudável, spec vermelho ou endereço de carteira nos logs | `ci` / `smoke` (todo PR e push) e `e2e` (push para `main`, depois dos seis jobs) | 110 de 110 nos dois jobs |
| Segredos | qualquer achado do Gitleaks | `.githooks/pre-commit` e `security` / `secrets` | verde |
| SAST | achado CodeQL de nível `error` (Crítico/Alto); `warning` (Médio) só avisa | `security` / `sast` (Java e TypeScript) | verde |
| Dependências | CVSS ≥ 7 no Dependency-Check; Alto ou Crítico no `pnpm audit` dos dois apps; exceção vencida em `security/exceptions.yml` | `security` / `dependencies` | verde |

**Os comandos que o Build and Test registrou são exatamente os que o `ci` roda.** O `build-instructions.md` lista `mvnw -B -ntp -f apps/api/pom.xml verify`, o laço do `promtool`, `lint`, `format:check`, `typecheck`, `jest --coverage` e `check:api` dos dois apps, os testes de contrato, o `mvnw verify` do TxSigner e `bash scripts/verify.sh`; são os passos dos jobs `backend`, `frontend`, `admin`, `contract`, `txsigner`, `smoke` e `e2e`, e os números do `test-results.md` saem dos logs desses jobs no `ci` 49163904407. A única execução do Build and Test fora da CI é `node --test scripts/load/load-test-charts.test.mjs` (12 de 12), que continua fora por decisão (Q1 A).

## Portão do ponto de controle

| Portão | Critério | Fonte |
|---|---|---|
| Prova do ponto de controle | só o run verde do `ci` do commit (jobs `smoke` e `e2e`), com a árvore limpa fora dos registros do AI-DLC e o commit no remoto; `bash scripts/verify-checkpoint.sh` confere tudo isso e exige o `smoke` com `success` | `project.md`, Walking Skeleton (desde 2026-12-12) |
| 429 do Maven Central | não reprova o código: repete-se só o job que falhou e registra-se o defeito | `project.md`, Corrections |

As três Units passaram por esse portão: U1 no `08bda54` (depois de duas correções de listas fechadas), U2 no `9e166fc` e U3 no `b08d6de`.

## Portões antes da implantação na mainnet

O intent não implanta nada e não cria recurso AWS novo; a publicação espera o fim do intent e segue o fluxo de `team.md` (Deployment). Como as rotas novas são leituras pesadas do servidor, o portão de carga vale (`project.md`, Mandated).

| Portão | Critério | Situação |
|---|---|---|
| CI | `ci` e `security` verdes no SHA a implantar | cumprido no `b08d6de` (`ci` 49163904407, `security` 49163904496) |
| Aprovação | o fundador aprova o Environment `mainnet` como revisor obrigatório | na implantação |
| Carga, cenário `charts` | um run verde do `load-test` com `scenario=charts` no mesmo SHA. Reprova: p95 acima de 1 s em qualquer rota e em qualquer janela (série do P&L 1D, 7D e 30D; lista do scanner; tendências; série de preço 1h, 4h e 1D); qualquer resposta diferente de 200; resposta de tendência sem os 100 itens; API ou worker com 900 MB ou mais; passada do P&L sobre as 1 000 contas com 5 min ou mais; **medida inválida** (nenhuma passada do preço que gravou mais de uma hora terminou na janela), que reprova como falha | não executado; depende da ação 1 do responsável no `load-test.yml` (opção `charts`, `timeout-minutes: 150`); dono: Performance Validation |
| Registro sem portão | pausas do GC, heap usado, duração da passada do preço, hora e lote de purga mais lentos e tamanho da tabela horária ficam no relatório (`docs/perf/u1-pnl-chart-<date>.md`), sem reprovar | no run do cenário (`project.md`, Testing Posture) |
| `deploy.yml` | existe e só implanta pelo Environment `mainnet`, com o portão acima | pendência do responsável; dono: Deployment Pipeline |
| Observabilidade | alarmes e SLOs das passadas e das leituras novas em `infra/observability/` e no CloudWatch (`NFR8`), com o arquivo novo no laço do `promtool` | dono: Observability Setup (Q2 A) |

## Revisão visual

| Portão | Critério | Situação |
|---|---|---|
| `captures` | run manual nos três motores, em 1280 px e 360 px e nos dois temas; reprova quando uma tela não fica pronta, a página rola para o lado em 360 px ou um botão focado não mostra contorno; é a prova da revisão visual do fundador, um run por parte e um antes da publicação | não executado; depende da ação 2 do responsável (`timeout-minutes` de 90 para 180 no `captures.yml`); fica na lista do fundador antes da publicação |

## Metas que seguem com as etapas donas

Os 33 alvos `Unverified` do Build and Test, aceitos pelo fundador como falha registrada ("Accept failure", 2026-12-13), seguem com as etapas donas listadas em `test-results.md`, seção 6: carga (22, Performance Validation), observabilidade (6, Observability Setup), IaC (1, Environment Provisioning), `deploy.yml` (1, Deployment Pipeline), rollback (1, Deployment Execution) e capturas (2, ação manual do fundador). Nenhum alvo foi relaxado.

## Assumptions & Open Questions

None.
