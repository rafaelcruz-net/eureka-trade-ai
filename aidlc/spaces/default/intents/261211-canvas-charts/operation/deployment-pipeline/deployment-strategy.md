# Estratégia de implantação — intent `261211-canvas-charts`

Base: `construction/ci-pipeline/quality-gates.md` e `ci-config.md`, `verification/phase-check-construction.md`, os `infrastructure-design/infrastructure-specification.md`, `cicd-pipeline.md` e `monitoring-design.md` e os `code-generation/code-summary.md` das Units `u1-pnl-chart`, `u2-scanner-trend` e `u3-token-price-chart`, os changesets `0035-pnl-snapshot.sql` e `0036-hourly-token-price.sql`, team.md (Deployment, Testing Posture), project.md (Mandated, Forbidden), `cd-config.md` deste estágio e `deployment-pipeline-questions.md` (Q1 A, Q2 A, Q3 A e o resumo confirmado de novo em 2026-12-13).

## Estratégia

Rolling no ECS, a mesma de todas as implantações (team.md): uma tarefa nova saudável antes de a antiga sair (`minimumHealthyPercent` 100, `maximumPercent` 200), circuit breaker com volta automática, TxSigner primeiro, smoke e 10 minutos de observação. Só existe o ambiente `mainnet`. A pré-produção é o ambiente local, a CI e o `load-test`.

Não há blue/green nem canary: com uma tarefa por serviço no piloto, o circuit breaker é o critério de troca. Se a tarefa nova não fica saudável, a antiga nunca sai do ar.

## O que este intent põe em serviço

| Parte | Onde roda | Efeito para os usuários |
|---|---|---|
| U1: passada dos retratos do P&L PAPER e `GET /api/v1/pnl/paper/history` | `worker` (passada) e API (rota) | o gráfico do P&L PAPER no painel começa em "Ainda não há histórico" (C-07); o primeiro ponto aparece depois da primeira hora inteira gravada |
| U2: `change24h` na lista do scanner e `GET /api/v1/scanner/trends` | API | colunas "24h" e "Tendência"; a variação usa as amostras de 5 min que a mainnet já guarda, com `unknown` quando falta referência |
| U3: passada do preço horário e a série de preço do detalhe | `worker` (passada) e API (rota) | o gráfico de preço do detalhe; a primeira passada recupera até 23 horas a partir das amostras de 5 min guardadas |
| Migrações `0035` e `0036` | `db-migrate`, antes da troca | nenhum; duas tabelas novas, só de expansão |

As duas passadas rodam no `ChartSeriesScheduler` do `worker` a cada 5 minutos, alinhado ao relógio UTC, e não têm flag: valem desde a primeira implantação. Nada muda no TxSigner, no REAL nem na AWS.

## Sequência

| Passo | O que acontece | Portão | Se falhar |
|---|---|---|---|
| 0. Preparação | o fundador cola o `load-test.yml` e o `deploy.yml` (`cd-config.md`) e cria o Environment `mainnet` | o `ci` do commit dos workflows fica verde (`WorkflowsTest`) | corrige no commit seguinte (team.md) |
| 1. Carga | `load-test charts <SHA>` | p95 até 1 s por rota e janela, só respostas 200, tendência com os 100 itens, API e `worker` abaixo de 900 MB, passada do P&L sobre 1 000 contas abaixo de 5 min, sem "medida inválida" (`quality-gates.md`) | o SHA não é implantado; Performance Validation decide a correção |
| 2. Passo do fundador com MFA | etiqueta do SHA no digest do TxSigner em serviço, ou o passo completo na primeira publicação (`cd-config.md`) | o job confere o TxSigner `HEALTHY` com a imagem do SHA | o job para antes de qualquer troca |
| 3. `deploy.yml`, job `verify` | SHA em `main`; `ci` e `security` verdes; `load-test charts <SHA>` verde; resumo com a lista de conferência | automático | o job para; nada foi tocado na AWS |
| 4. Aprovação | o fundador aprova o Environment `mainnet` | revisor obrigatório | sem aprovação, nada acontece |
| 5. Guarda e migração | guarda de configuração; `db-migrate` com `0035` e `0036` | saída 0 do `db-migrate` | o job para antes da troca; a imagem antiga segue em serviço com as tabelas novas sem uso |
| 6. Troca | `api-worker`, depois `web` e `admin`, cada um até `COMPLETED` | circuit breaker | o circuit breaker devolve a revisão anterior; o job falha |
| 7. Smoke | digests em todas as tarefas, alvos saudáveis, `GET /api/v1/legal/current`, `/api/health` do web e do admin, `/privacidade`, TxSigner ainda saudável | tudo verde | rollback pelo `rollback-runbook.md` |
| 8. Observação | 10 minutos: alarmes `<NAME_PREFIX>-*` e 5xx dos alvos | nenhum alarme em ALARM; 5xx até 1% (mínimo de 5 erros para reprovar) | rollback pelo `rollback-runbook.md` |
| 9. Conferência das passadas | o fundador confere as métricas e as telas (seção abaixo) | primeiras passadas `ok` | rollback pelo `rollback-runbook.md`, decisão do fundador |

## Conferência das passadas depois da janela

A janela de 10 minutos pega pelo menos duas rodadas do `ChartSeriesScheduler`. Até a Observability Setup criar os alarmes das passadas (`NFR8`), a conferência é do fundador, nas métricas que o CloudWatch Agent lê a cada 120 s e nas telas:

| O que conferir | Esperado | Quando |
|---|---|---|
| `charts_pass_runs_total{pass="pnl",result="failed"}` e `{pass="price",result="failed"}` | não crescem | na janela e nos 30 minutos seguintes |
| `charts_price_latest_hour_age_seconds` | cai depois da primeira passada do preço, que recupera até 23 horas | até 10 minutos depois da troca |
| Gráfico de preço no detalhe de um token da lista | horas recuperadas, com lacuna `unknown` onde não havia amostra, nunca zero | na janela |
| Gráfico do P&L PAPER no painel do fundador | "Ainda não há histórico" e, depois da primeira hora inteira, o primeiro ponto | na hora seguinte à implantação |
| Colunas "24h" e "Tendência" do scanner | valor ou `unknown`, nunca célula vazia | na janela |

O rótulo das métricas novas é o publicado pelo código (`phase-check-construction.md`): `result` em `charts_pass_runs_total`, `scanner_trend_reads_total` e `charts_price_reads_total`, e `outcome` em `charts_series_reads_total`.

## Critérios para abortar

- O circuit breaker do ECS volta a revisão sozinho quando a tarefa nova não fica saudável. A versão antiga nunca saiu do ar.
- O smoke falha, os 5xx dos alvos passam de 1% na janela ou um alarme `<NAME_PREFIX>-*` fica em ALARM: o job falha e o fundador segue o `rollback-runbook.md`.
- Na janela ou nos 30 minutos seguintes, uma passada falha de novo a cada rodada (`result="failed"` crescendo), ou as rotas novas respondem 5xx ou 503 acima do normal: o fundador decide o rollback pelo runbook. Uma falha isolada da passada não pede rollback: a rodada seguinte, 5 minutos depois, repete a hora.
- O `db-migrate` falha: nada foi trocado e não há o que voltar. O problema é investigado no log `/ecs/<NAME_PREFIX>/migrate`.

O `deploy.yml` não faz rollback de imagem sozinho depois que uma revisão nova ficou saudável. O único rollback automático é o do circuit breaker.

## Rollback

Sem piso (Q1 A): qualquer imagem anterior é alvo, só as imagens voltam e as tabelas ficam. Os efeitos, o prazo de 30 dias e a limpeza por SQL estão no `rollback-runbook.md`.

## Critério dos convites (Q3 A)

Os convites esperam **7 dias completos de retratos** na mainnet, contados desde a primeira implantação com este intent. Com isso, o 7D do P&L e o preço horário ficam cheios, e só o 30D ainda mostra "histórico desde".

- **Como conferir:** no painel do fundador, o gráfico 7D do P&L PAPER não mostra mais "histórico desde" e não tem nenhuma lacuna `NOT_RECORDED` de mais de 6 horas seguidas. O fundador precisa de um bot PAPER desde a implantação, porque a passada só grava retratos das contas com bot PAPER.
- **Recomeço:** a contagem recomeça do zero, a partir da reimplantação do SHA do intent, se um rollback deixar mais de 6 horas seguidas de lacuna `NOT_RECORDED`. O ensaio do rollback na janela (uma ou duas horas) não recomeça a contagem.
- **Lacunas `unknown` de preço** (`PRICE_UNKNOWN`) não contam como lacuna para o recomeço: são horas gravadas sem preço confiável, como manda a regra do `unknown`.

O critério se soma às condições já afirmadas, sem substituir nenhuma:

| Condição | Origem |
|---|---|
| fatia de ponta a ponta verde na mainnet e aprovada pelo fundador | team.md (Walking Skeleton, fatia do `261201-mainnet-beta-launch`); project.md, Forbidden |
| SP-09, SP-10, SP-16, SP-17 e SP-18 fechadas | team.md (Deployment, Lançamento do beta); project.md, Forbidden |
| rollback ensaiado na janela da mainnet antes dos convites, com o REAL desligado e sem dado de convidado | team.md (Deployment, Rollback) |
| amostra da CoinGecko gravada com o teste verde | `261201-bot-delete-discovery`, `deployment-strategy.md` |
| run do `captures` nos dois temas antes da publicação | team.md (Way of Working, Workflow `captures`) |
| no máximo 20 pessoas, só PAPER, sem nenhuma liberação de REAL a convidado | project.md, Mandated e Forbidden |

Os convites saem, portanto, pelo menos uma semana depois da publicação.

## Quando implantar

Só quando o fundador pode acompanhar a janela de observação e os 30 minutos seguintes (team.md). O primeiro ponto do P&L pode cair depois desse período; o fundador o confere na hora seguinte, como diz a tabela da conferência.

## Assumptions & Open Questions

- [assumption] Antes de a Observability Setup criar os alarmes das passadas (`NFR8`), o job do `deploy.yml` não vê uma passada falhando: a janela automática só lê os alarmes que já existem com o prefixo `<NAME_PREFIX>-`. A conferência das passadas fica com o fundador (seção acima). Os alarmes novos entram nessa janela sozinhos quando forem criados com o mesmo prefixo.
