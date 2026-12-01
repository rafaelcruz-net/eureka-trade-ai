# Plano de carga — intent `261121-paper-real-unico`

Conversa: português (Brasil). Estágio: Performance Validation, passos 3 e 4. Decisões: `performance-validation-questions.md`, Q1 a Q5, todas na opção A, com o resumo confirmado. Data: 2026-12-01. Commit de referência: `533ceb1` (`main`).

> **Ambiente de CI, não produção** [Q1]. A carga roda no GitHub Actions com Docker Compose e dados sintéticos. Nada fala com devnet, mainnet, KMS real ou carteira real.

## Sources

- Requisitos: `performance-requirements.md` e `scalability-requirements.md` das Units U1, U2, U3 e U4, em `construction/u*/nfr-requirements/`.
- Desenho: `performance-design.md` e `scalability-design.md` das mesmas Units, em `construction/u*/nfr-design/`.
- Observabilidade: `dashboards.md`, `slo-config.md` e `alarms.md`, em `operation/observability-setup/`.
- `construction/build-and-test/test-results.md`, seção 6: os alvos cujo dono é esta etapa.
- `construction/u3-pnl-views/infrastructure-design/cicd-pipeline.md`: a regra de leitura do relatório (R-04).
- Código do cenário: `.github/workflows/load-test.yml` (opção `pnl-by-mode`), `scripts/load-test.sh`, `scripts/load/pnl-by-mode.mjs`, `scripts/load/load-test.mjs`, `scripts/load/pnl-plans.mjs` e a semente `com.memetrade.pnl.loadtest.LoadtestPnlSeed` (perfil `loadtest`).

## 1. Ambiente

| Item | Valor |
|---|---|
| Onde | GitHub Actions, `ubuntu-latest`, workflow manual `load-test` (`workflow_dispatch`, `scenario=pnl-by-mode`). Registrado como **ambiente de CI, não produção** [Q1]. |
| Composição | `docker-compose.yml` mais `infra/docker-compose.test.yml`, com os perfis `test,loadtest`: Postgres 17 (`mem_limit` de 1 GB), `db-bootstrap`, `db-migrate` e a API (`mem_limit` de 1 GB, `-Xmx512m`, G1 com `MaxGCPauseMillis=100` desde o `71bbdfd`). |
| Configuração do P&L | `block-timeout` de 1,2 s, pool `pnl-mode-block` de 8 threads e fila de 16, `pnl-timeout` de 500 ms, passada guardada (`max-people` 32, `max-events` 2.000.000, `ttl` 300 s) e 2 threads próprias para refazer as passadas. |
| Condição para valer | Commit em `main` com a CI verde (`team.md`). A execução oficial foi a do `533ceb1`, com a CI `46549726315`. |
| Nuvem | Não há ambiente provisionado. A repetição de C4 na devnet (U2-NFR1.24) fica para depois do primeiro apply, com o mesmo cenário apontado para o ambiente. |

## 2. Semente e tráfego

O tráfego é o do NFR1.6 da U2, ampliado pelo NFR1.6 da U3, sem mudança [Q2].

- **Semente:** 20 pessoas, cada uma com 5 bots PAPER e 5 REAL, 730 dias de ordens e 4 ordens por bot por dia. São cerca de 14.600 ordens REAL por pessoa, o volume de referência do NFR1.14 da U2. Cada pessoa tem pelo menos um par PAPER e REAL com o mesmo `templateId`, para o C6.
- **Usuários:** 20, uma leitura a cada 2 s por usuário, num ciclo fixo de 9 leituras:

| # | Rótulo | Rota | Grupo (R-04) |
|---|---|---|---|
| 1 | `byModeAll` | `GET /api/v1/pnl/by-mode` com `ALL` | U2 |
| 2 | `realPnl` | `GET /api/v1/real/pnl` | U2 (só registro) |
| 3 | `byModeRange30` | C4 com `RANGE` de 30 dias | U3 |
| 4 | `byModeRange366` | C4 com `RANGE` de 366 dias | U3 |
| 5 | `linesFirst` | C5, primeira página (`limit=50`) | U3 |
| 6 | `linesNext` | C5, página seguinte pelo `nextCursor` | U3 |
| 7 | `compareAll` | C6 com `ALL` | U3 |
| 8 | `compareRange30` | C6 com `RANGE` de 30 dias | U3 |
| 9 | `compareRange366` | C6 com `RANGE` de 366 dias | U3 |

- **Duração:** 60 s de aquecimento, que não contam, e 600 s medidos. Uma execução leva cerca de 16 minutos, mais o preparo e a semente.
- **Fora do cenário:** o P&L só lê, então não há pico nem rajada de escrita. Os cenários de escrita do REAL são os do 261113. A leitura da quantidade própria da U4 tem medida própria no Build and Test, e a flag dela continua desligada.

## 3. Portões

As metas são as dos requisitos, com as decisões do fundador do Loop-back 2 [Q3]. Nenhum portão foi afrouxado sem decisão registrada.

**Grupo U2** (`u2Failures`):
- p95 de `GET /api/v1/pnl/by-mode` (histograma `http_server_requests_seconds`) de no máximo 1 s (U2-NFR1.1).
- p95 da atribuição no caminho `PNL` (`pnl_real_attribution_read_seconds{path="PNL"}`) de no máximo 0,5 s (U2-NFR1.3, D-NFR1). Desde o `be19e3b`, mede o que a leitura espera; as passadas das threads próprias são medidas à parte, em `pnl_real_pass_build_seconds`, só registrado.
- Nenhuma resposta diferente de 200, nenhuma divergência na reconciliação e plano da leitura REAL principal pelo índice da `0023`, sem `Seq Scan` no ledger.
- `UNAVAILABLE` por `TIMEOUT` em até 0,5% de todas as leituras do C4 (ALL e RANGE); qualquer outra causa reprova.
- Espera do pool (`hikaricp_connections_pending > 0`) de no máximo 10 s seguidos, e memória da API e do Postgres de até 900 MB.

**Grupo U3** (`u3Failures`, U3-NFR1.6):
- p95 de no máximo 1 s em cada uma das 7 leituras novas, medido no cliente pelo posto mais próximo.
- Nenhuma resposta diferente de 200 e nenhuma página seguinte do C5 sem cursor.
- Nenhum `UNAVAILABLE` nas leituras novas. Exceção: as leituras C4 RANGE têm a mesma tolerância de `TIMEOUT` do grupo U2 (decisão do fundador depois do `71bbdfd`).

**Regra de leitura (R-04):** grupo U2 vermelho deixa a U2 e a U3 pendentes; só o grupo U3 vermelho deixa só a U3 pendente; os dois verdes fecham as duas Units.

**Só registrado:** p50, p95 e p99 de cada leitura, o reuso da passada (HIT, MISS, STALE, EXPIRED, EVICTED, JOINED, LATE e REFRESH), os eventos guardados, o p95 das passadas das threads próprias e, desde o `71bbdfd`, as pausas do GC e o heap.

## 4. Gargalos observados

Os gargalos são lidos pelo `/actuator/prometheus`, pelo `docker stats` e pelo `EXPLAIN`, como nos cenários do 261113 [Q4]:

- o pool `pnl-mode-block` (8 threads e fila de 16) e o pool de conexões da API;
- a passada REAL por pessoa: custo, reuso, fila das threads próprias e versão dos dados;
- a memória e o GC da API, com cerca de 1 milhão de eventos guardados;
- o plano da leitura REAL principal e a memória do Postgres.

## 5. Como rodar

1. Garanta que o commit em `main` tem a CI verde.
2. Dispare `gh workflow run load-test.yml -f scenario=pnl-by-mode --ref main` e acompanhe com `gh run watch <id>`.
3. Baixe o relatório: `gh run download <id> -n load-test-report`. Leia o `load-test-report.json`, o `docs/perf/u2-real-bot-pnl-<data>.md` e o `docs/perf/u3-pnl-views-<data>.md` pela R-04.
4. Um erro 429 do Maven Central no build é falha de infraestrutura, não do cenário: repita só os jobs que falharam (`gh run rerun <id> --failed`). Fica registrado como defeito em `test-results.md`.

## 6. Rollback e efeito colateral

O cenário roda só no runner, com dados sintéticos e sem tocar em devnet, mainnet, KMS ou carteira real. Nada precisa ser revertido. As mudanças de configuração que o Loop-back 2 levou à `main` — G1, `block-timeout` de 1,2 s e passada guardada — voltam pela imagem anterior. No Terraform, o `MEMETRADE_PNL_BYMODE_BLOCKTIMEOUT` e o `JAVA_TOOL_OPTIONS` voltam numa implantação separada, como manda o `team.md`.
