# Relatório de desvios — intent `261121-paper-real-unico`

Conversa: português (Brasil). Estágio: Feedback & Optimization. Decisão: Q3, opção A. Data: 2026-12-01. Commit de referência: `533ceb1` (`main`).

> Sem AWS Config: não há conta provisionada. A comparação é entre o desenho das Units (`nfr-requirements/`, `nfr-design/`, `infrastructure-design/`) e os artefatos de operação (`dashboards.md`, `alarms.md` e `slo-config.md` do Observability Setup), de um lado, e o que está em `main`, do outro.

## Sources

- `construction/u1-mode-skeleton/`, `u2-real-bot-pnl/` e `u3-pnl-views/`: `nfr-requirements/`, `nfr-design/` e `infrastructure-design/`.
- `construction/u2-real-bot-pnl/code-generation/code-generation-plan.md`, Etapas 34 a 39.
- `operation/observability-setup/slo-config.md`, `alarms.md` e `dashboards.md`.
- `operation/performance-validation/test-results.md` e `nfr-validation-matrix.md`.
- `gh pr list`: 10 PRs abertos do Dependabot.

## Desvios entre desenho e entrega

Todos os desvios vieram do Loop-back 2 e têm decisão do fundador registrada.

| # | Desenho | Entregue | Motivo e decisão | Registro |
|---|---|---|---|---|
| D1 | U2-NFR1.17: 0 caches novos; ADR-004: nada guardado entre leituras | passada da pessoa guardada na memória da API (32 pessoas, 2 milhões de eventos, 300 s, renovação em segundo plano, 2 threads próprias), conferida pela versão dos dados | refazer a passada em cada leitura não cumpria o p95 com 20 pessoas (decisão F8 e as seguintes) | `scalability-design.md` e `performance-design.md` da U2 |
| D2 | U1-NFR1.9: `block-timeout` de 100 a 900 ms, padrão 800 ms; U2-NFR1.3 e SLO-PNL-2 citavam 800 ms | padrão e teto de 1,2 s (`PnlByModeProperties`, `application.yml`, Terraform) | cauda acima de 800 ms com 20 pessoas (decisão depois do `be19e3b`); o p95 de 1 s continua como portão | `performance-design.md` da U2; `slo-config.md` corrigido nesta etapa |
| D3 | JVM da imagem: `-Xmx512m`, coletor escolhido pela JVM (serial num contêiner de 1 GB) | G1 com `MaxGCPauseMillis=100` por `JAVA_TOOL_OPTIONS`, no `docker-compose.yml` e no `api_environment` do Terraform; o Dockerfile não mudou | pausas do GC serial derrubavam todas as leituras (decisão depois do `be19e3b`) | Etapa 38 do plano da U2 |
| D4 | R-04: qualquer `UNAVAILABLE` numa leitura nova da U3 reprova | as leituras C4 RANGE têm a tolerância de `TIMEOUT` da U2 (0,5% das leituras do C4) | o mesmo bloco REAL tinha regras diferentes nos dois grupos (decisão depois do `71bbdfd`) | `cicd-pipeline.md` da U3 |
| D5 | U2-NFR1.3: a atribuição mede a leitura de atribuição inteira | mede o que a leitura espera; as passadas das threads ganharam `pnl_real_pass_build_seconds`, só registrado | as passadas em segundo plano não fazem a leitura esperar (decisão depois do `c5b3a66`) | `performance-design.md` da U2 |
| D6 | U2-NFR1.9: `load-test.yml` sem `pnl-by-mode` no Build and Test | opção aplicada pelo responsável | — (pendência fechada) | `nfr-validation-matrix.md` |

**Na nuvem:** D2 e D3 mudam variáveis de ambiente da tarefa `api-worker` no Terraform. Pelo `team.md`, mudar uma variável é uma implantação auditada própria. Na primeira implantação, as duas já entram com o mesmo SHA, porque estão em `main`.

## Desvios de artefatos de operação

- `slo-config.md` citava o prazo de 800 ms no SLO-PNL-2. Foi corrigido nesta etapa.
- `dashboards.md` e `alarms.md`: sem desvio. As métricas novas (`pnl_real_pass_*` e as do GC) ficam fora do CloudWatch, como os demais medidores do relatório de carga.

## Risco de desvio: dependências

10 PRs do Dependabot estão abertos e nenhum foi juntado nesta etapa. Três trocam a versão principal e afetam o que foi medido:

| PR | Mudança | Risco para este intent |
|---|---|---|
| #26 | Postgres 17 → 19 (Compose) | os planos de consulta (índice da `0023`, `RealOpenSellsPlanIT`) e a carga foram medidos no 17 |
| #25 | Temurin 21 → 25 (imagem da API) | muda a JVM e o GC que o Loop-back 2 ajustou |
| #18 e #24 | Next 15 → 16 (`apps/web` e `apps/admin`) | as telas da U1 e da U3 |

Cada um precisa da CI verde e, no caso do #25 e do #26, de uma nova execução do `pnl-by-mode` antes de entrar.
